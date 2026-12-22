package com.example.tagaloggo.data.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.tagaloggo.data.local.db.dao.CacheDao
import com.example.tagaloggo.data.local.db.entity.AudioCacheEntity
import com.example.tagaloggo.data.local.preferences.UserPreferences
import com.example.tagaloggo.data.local.preferences.UserPreferencesDataStore
import com.example.tagaloggo.data.remote.TagalogGoApiService
import com.example.tagaloggo.data.remote.TtsRequest
import com.example.tagaloggo.util.AppConfig
import com.example.tagaloggo.util.HashUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class AudioPlaybackUiState(
    val activePlaybackKey: String? = null,
    val loadingPlaybackKey: String? = null,
    val usingOfflineFallback: Boolean = false,
    val missingVoicePackLanguage: String? = null
)

/**
 * Mesin pelafalan suara berlapis sesuai SRS SF-8 & SF-9 (REQ-30..38, REQ-61, REQ-63..64, BR-14..15):
 * 1. Memeriksa berkas MP3 pada cache lokal (SHA-256) dan memutarnya lewat Media3 ExoPlayer.
 * 2. Meminta audio MP3 ke ElevenLabs API melalui Backend Proxy (/tts) bila belum ada di cache,
 *    serta menjaga kapasitas maksimal 50 MB dengan kebijakan penghapusan berkas terlama (LRU).
 * 3. Mengalihkan pembacaan secara otomatis ke mesin Android TextToSpeech (id-ID / fil-PH)
 *    apabila perangkat luring atau permintaan jaringan gagal.
 */
class PronunciationPlayerManager(
    private val context: Context,
    private val cacheDao: CacheDao,
    private val apiService: TagalogGoApiService,
    private val preferencesDataStore: UserPreferencesDataStore
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var currentFetchJob: Job? = null

    private val cacheDir: File by lazy {
        File(appContext.cacheDir, AppConfig.AUDIO_CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private val _uiState = MutableStateFlow(AudioPlaybackUiState())
    val uiState: StateFlow<AudioPlaybackUiState> = _uiState.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var androidTts: TextToSpeech? = null
    private var isAndroidTtsReady: Boolean = false
    private var activeMp3Request: ActiveMp3Playback? = null

    private data class ActiveMp3Playback(
        val text: String,
        val language: String,
        val cacheKey: String,
        val speed: Float,
        val file: File
    )

    init {
        initAndroidTts()
    }

    private fun initAndroidTts() {
        androidTts = TextToSpeech(appContext) { status ->
            isAndroidTtsReady = (status == TextToSpeech.SUCCESS)
            if (isAndroidTtsReady) {
                androidTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        scope.launch {
                            // Cegah race condition jika pengguna cepat berpindah ke teks lain
                            if (utteranceId == null || _uiState.value.activePlaybackKey == utteranceId) {
                                _uiState.value = _uiState.value.copy(
                                    activePlaybackKey = null,
                                    loadingPlaybackKey = null,
                                    usingOfflineFallback = false
                                )
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        scope.launch {
                            if (utteranceId == null || _uiState.value.activePlaybackKey == utteranceId) {
                                _uiState.value = _uiState.value.copy(
                                    activePlaybackKey = null,
                                    loadingPlaybackKey = null,
                                    usingOfflineFallback = false
                                )
                            }
                        }
                    }
                })
            }
        }
    }

    private fun getOrCreateExoPlayer(): ExoPlayer {
        val existing = exoPlayer
        if (existing != null) return existing
        return ExoPlayer.Builder(appContext).build().apply {
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        activeMp3Request = null
                        _uiState.value = _uiState.value.copy(
                            activePlaybackKey = null,
                            loadingPlaybackKey = null,
                            usingOfflineFallback = false
                        )
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    // Jika berkas MP3 cache korup, hapus dari cache lalu alihkan ke Android TTS luring
                    val failed = activeMp3Request
                    activeMp3Request = null
                    if (failed != null) {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                failed.file.delete()
                                cacheDao.deleteAudioCacheByKey(failed.cacheKey)
                            }
                            speakWithAndroidTtsFallback(
                                text = failed.text,
                                language = failed.language,
                                key = failed.cacheKey,
                                speed = failed.speed
                            )
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(
                            activePlaybackKey = null,
                            loadingPlaybackKey = null,
                            usingOfflineFallback = false
                        )
                    }
                }
            })
            exoPlayer = this
        }
    }

    /**
     * Memutar atau menghentikan pelafalan untuk pasangan (language, text).
     * REQ-35: Menekan ulang ikon Suara yang sedang aktif akan langsung menghentikan suara.
     */
    fun toggleSpeak(text: String, language: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        val key = HashUtils.audioCacheKey(language, cleanText)
        val current = _uiState.value
        if (current.activePlaybackKey == key || current.loadingPlaybackKey == key) {
            stopPlayback()
            return
        }

        stopPlayback()

        currentFetchJob = scope.launch {
            val speed = preferencesDataStore.preferencesFlow.first().ttsSpeed
            _uiState.value = AudioPlaybackUiState(loadingPlaybackKey = key)

            // REQ-31: Cek berkas MP3 pada cache lokal terlebih dahulu
            val cachedFile = withContext(Dispatchers.IO) {
                val entry = cacheDao.getAudioCache(key)
                if (entry != null) {
                    val file = File(entry.filePath)
                    if (file.exists() && file.length() > 0L) {
                        cacheDao.touchAudioCache(key, System.currentTimeMillis())
                        file
                    } else {
                        cacheDao.deleteAudioCacheByKey(key)
                        null
                    }
                } else {
                    null
                }
            }

            if (cachedFile != null) {
                playMp3File(cachedFile, cleanText, language, key, speed)
                return@launch
            }

            // REQ-32..34: Unduh dari ElevenLabs via Backend Proxy bila online
            val downloadedFile = if (isNetworkConnected()) {
                fetchAndCacheElevenLabsMp3(cleanText, language, key)
            } else {
                null
            }

            if (downloadedFile != null) {
                playMp3File(downloadedFile, cleanText, language, key, speed)
            } else {
                // REQ-36..38 & BR-15: Pengalihan otomatis ke Android TextToSpeech luring
                speakWithAndroidTtsFallback(cleanText, language, key, speed)
            }
        }
    }

    private suspend fun fetchAndCacheElevenLabsMp3(
        text: String,
        language: String,
        cacheKey: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val response = apiService.synthesizeSpeech(
                TtsRequest(text = text, lang = language)
            )
            if (!response.isSuccessful) return@withContext null
            val body = response.body() ?: return@withContext null
            val bytes = body.bytes()
            if (bytes.isEmpty()) return@withContext null

            // REQ-34 & BR-14: Pastikan ruang cache <= 50 MB dengan menghapus berkas LRU terlama
            evictOldestUntilFits(bytes.size.toLong())

            if (!cacheDir.exists()) cacheDir.mkdirs()
            val targetFile = File(cacheDir, "$cacheKey.mp3")
            val tempFile = File(cacheDir, "$cacheKey.mp3.tmp")
            FileOutputStream(tempFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            val now = System.currentTimeMillis()
            cacheDao.upsertAudioCache(
                AudioCacheEntity(
                    cacheKey = cacheKey,
                    filePath = targetFile.absolutePath,
                    language = language,
                    sizeBytes = targetFile.length(),
                    createdAt = now,
                    lastUsedAt = now
                )
            )
            targetFile
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun evictOldestUntilFits(incomingBytes: Long) {
        var currentTotal = cacheDao.getTotalAudioCacheBytes()
        if (currentTotal + incomingBytes <= AppConfig.MAX_AUDIO_CACHE_BYTES) return

        val entries = cacheDao.getAudioEntriesOldestFirst()
        for (entry in entries) {
            if (currentTotal + incomingBytes <= AppConfig.MAX_AUDIO_CACHE_BYTES) break
            File(entry.filePath).delete()
            cacheDao.deleteAudioCacheByKey(entry.cacheKey)
            currentTotal = (currentTotal - entry.sizeBytes).coerceAtLeast(0L)
        }
    }

    private fun playMp3File(
        file: File,
        text: String,
        language: String,
        key: String,
        speed: Float
    ) {
        activeMp3Request = ActiveMp3Playback(
            text = text,
            language = language,
            cacheKey = key,
            speed = speed,
            file = file
        )
        val player = getOrCreateExoPlayer()
        player.stop()
        player.clearMediaItems()
        player.setPlaybackSpeed(speed.coerceIn(0.5f, 2.0f))
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        player.prepare()
        player.play()
        _uiState.value = AudioPlaybackUiState(
            activePlaybackKey = key,
            loadingPlaybackKey = null,
            usingOfflineFallback = false
        )
    }

    private fun speakWithAndroidTtsFallback(
        text: String,
        language: String,
        key: String,
        speed: Float
    ) {
        val tts = androidTts
        if (!isAndroidTtsReady || tts == null) {
            _uiState.value = AudioPlaybackUiState(
                missingVoicePackLanguage = if (language == AppConfig.LANG_TAGALOG) "Tagalog (fil-PH)" else "Indonesia (id-ID)"
            )
            return
        }

        val targetLocale = if (language == AppConfig.LANG_TAGALOG) {
            Locale.forLanguageTag(AppConfig.TTS_LOCALE_TAGALOG)
        } else {
            Locale.forLanguageTag(AppConfig.TTS_LOCALE_INDONESIAN)
        }

        val availability = tts.setLanguage(targetLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            // Coba kode alternatif Tagalog 'tl-PH' sebelum melaporkan paket suara belum terpasang (REQ-38)
            val fallbackAvailability = if (language == AppConfig.LANG_TAGALOG) {
                tts.setLanguage(Locale.forLanguageTag("tl-PH"))
            } else {
                availability
            }
            if (fallbackAvailability == TextToSpeech.LANG_MISSING_DATA ||
                fallbackAvailability == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                _uiState.value = AudioPlaybackUiState(
                    missingVoicePackLanguage = if (language == AppConfig.LANG_TAGALOG) "Tagalog (fil-PH)" else "Indonesia (id-ID)"
                )
                return
            }
        }

        tts.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
        _uiState.value = AudioPlaybackUiState(
            activePlaybackKey = key,
            loadingPlaybackKey = null,
            usingOfflineFallback = true
        )
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, key)
    }

    fun dismissMissingVoiceAlert() {
        _uiState.value = _uiState.value.copy(missingVoicePackLanguage = null)
    }

    /**
     * REQ-17 & REQ-35: Menghentikan pemutaran audio saat pengguna berpindah layar atau logout.
     */
    fun stopPlayback() {
        currentFetchJob?.cancel()
        currentFetchJob = null
        activeMp3Request = null
        exoPlayer?.stop()
        androidTts?.stop()
        _uiState.value = AudioPlaybackUiState()
    }

    fun observeTotalCacheBytes(): Flow<Long> = cacheDao.observeTotalAudioCacheBytes()

    /**
     * REQ-64: Menghapus seluruh berkas MP3 di direktori cache internal dan mengosongkan audio_cache.
     */
    suspend fun clearAllAudioCache() = withContext(Dispatchers.IO) {
        withContext(Dispatchers.Main) {
            stopPlayback()
        }
        cacheDir.listFiles()?.forEach { it.delete() }
        cacheDao.clearAllAudioCache()
    }

    private fun isNetworkConnected(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
