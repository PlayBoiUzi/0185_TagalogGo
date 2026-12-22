# TagalogGO (`0185_TagalogGo`)

Aplikasi mobile Android berbasis **Kotlin & Jetpack Compose (Material 3)** untuk penerjemahan teks kontekstual dua arah, pembelajaran kosakata percakapan harian (*Phrasebook* luring), dan pelatihan pelafalan suara antara **Bahasa Indonesia (`ID`)** dan **Bahasa Tagalog (`TL`)**.

- **Nama Pengembang:** M Dzaky Rafi Al Aziz (`20240140185`)
- **Mata Kuliah:** Pengembangan Aplikasi Mobile (Proyek Akhir)
- **Mobile Repository:** `https://github.com/PlayBoiUzi/0185_TagalogGo.git`
- **API Repository:** `https://github.com/PlayBoiUzi/0185_API_TagalogGo.git`

---

## 1. Fitur Utama Sistem (Sesuai SRS v0.4)

1. **Onboarding Pengguna Baru (`SF-1`):** Tiga layar pengantar interaktif bergaya modern pada pemakaian perdana setelah login dilengkapi tombol *Lanjut*, *Mulai*, dan *Lewati*.
2. **Manajemen Akun & Sesi Terenkripsi (`SF-2` s.d. `SF-5`):** Registrasi dengan validasi kata sandi kombinasi huruf & angka (`>= 8` karakter), Login dengan penguncian tombol *Masuk* 30 detik setelah 5 kali gagal beruntun, *Bottom Sheet* Lupa Kata Sandi, pembaruan token JWT otomatis via OkHttp `Authenticator`, penyimpanan sesi terenkripsi `AndroidKeyStore` (`AES/GCM/NoPadding`), serta Logout berkonfirmasi tanpa menghapus data lokal akun.
3. **Translator Dua Arah & Tukar Bahasa (`SF-6` & `SF-7`):** Penerjemahan otomatis `Indonesia ↔ Tagalog` dengan batas 500 karakter, jeda *debounce* 500 ms, pembatalan *coroutine* usang, pemeriksaan `translation_cache` (SHA-256) sebelum memanggil Google Gemini API lewat Backend Proxy, tombol *Tukar Arah* yang memindahkan hasil ke kolom masukan, salin ke Clipboard, dan tombol *Coba Lagi* saat gagal.
4. **Pelafalan Suara Berlapis (`SF-8` & `SF-9`):** Sintesis suara natural model `eleven_multilingual_v2` (ElevenLabs) yang diputar lewat **Media3 ExoPlayer**, dilengkapi penyimpanan cache MP3 lokal hingga **50 MB berbasis LRU** serta pengalihan otomatis (*fallback*) ke mesin **Android TextToSpeech (`id-ID` / `fil-PH`)** ketika perangkat sedang luring.
5. **Phrasebook Luring 6 Kategori & Akses Cepat Darurat (`SF-12` & `SF-13`):** Memuat 72 frasa percakapan terverifikasi beserta catatan tingkat kesopanan (`po` / `opo`) dari `assets/phrasebook_seed.json`, menempatkan kartu **Darurat** berwarna merah kontras di urutan teratas (`<= 2` ketukan), serta pencarian lintas kategori secara instan tanpa internet.
6. **Riwayat Terjemahan & Bookmark Favorit (`SF-10` & `SF-11`):** Penyimpanan otomatis terjemahan stabil (2 detik) terisolasi per `user_id` dengan batas **200 entri FIFO**, fitur buka ulang ke Translator, hapus 1 item dengan **Snackbar Batalkan (*Undo*) 4 detik**, serta sinkronisasi reaktif ikon Bookmark lintas halaman.
7. **Pengaturan, Manajemen Cache & Tentang Aplikasi (`SF-14` & `SF-15`):** Mode tema reaktif (*Terang*, *Gelap*, *Ikuti Sistem*), kecepatan suara (`0,75x`, `1,0x`, `1,25x`), indikator ukuran & pembersihan cache MP3 berkonfirmasi, serta informasi pengembang, lisensi pustaka, dan atribusi AI.

---

## 2. Arsitektur & Teknologi

- **Arsitektur:** MVVM (*Model-View-ViewModel*) dengan `StateFlow` satu arah dan *Repository Pattern*.
- **UI & Navigasi:** Jetpack Compose, Material Design 3 (sistem komponen *tactile* bergaya aplikasi belajar bahasa modern), Navigation Compose (4 Tab Utama + Pengaturan).
- **Persistensi Lokal:** Room Database 7 tabel (`user_profile`, `translation_history`, `phrase_category`, `phrase`, `bookmark`, `audio_cache`, `translation_cache`) dengan ekspor skema JSON, Jetpack DataStore Preferences, dan Android Keystore.
- **Jaringan & Audio:** Retrofit 2, OkHttp 4 (`Bearer JWT Interceptor` & `401 Authenticator`), Firebase Authentication, Media3 ExoPlayer, dan Android `TextToSpeech`.

---

## 3. Panduan Menjalankan & Pengujian

1. Buka folder `TagalogGo` pada **Android Studio** (JDK 21 / Embedded JBR, `minSdk 26`).
2. Jalankan Backend Proxy (`0185_API_TagalogGo`) menggunakan `npm run dev` pada port `3000` (pada mode *debug* Emulator, aplikasi otomatis mengarah ke `http://10.0.2.2:3000/`, atau sesuaikan `API_BASE_URL` pada berkas `.env`).
3. *(Opsional)* Letakkan `google-services.json` proyek Firebase Anda di dalam direktori `app/` untuk mengaktifkan autentikasi cloud Firebase; tanpa berkas tersebut aplikasi tetap berjalan mulus menggunakan mode autentikasi terhash lokal untuk keperluan pengujian luring di Emulator.
4. Jalankan kompilasi dan *unit test* melalui terminal:
   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest
   ```

---

## 4. Progress Mingguan (Weekly Progress)

Berikut adalah linimasa pengembangan proyek **TagalogGO** yang direkonstruksi secara riil berdasarkan riwayat *git commit*:

### 📅 Minggu Pengembangan (Desember 2026)
- **Inisialisasi & Setup Lingkungan** (`15008e5`, `ec0f69d`, `03711e2`, `f0bccb2`, `891b009`, `3e57be7`): Initial commit, konfigurasi `.gitignore` dan `.env.example`, penyesuaian `minSdk 26`, izin jaringan (`INTERNET`, `ACCESS_NETWORK_STATE`), pemblokiran lalu lintas HTTP *cleartext*, registrasi pustaka utama (Room + KSP, DataStore, Navigation, Retrofit 2, ExoPlayer, Firebase Auth), serta kerangka dasar `AppConfig`, `AppContainer`, dan `TagalogGoApp`.
- **Pondasi Kode, Sistem Desain UI & Keamanan Sesi** (`e664646`, `0eee0dd`, `35612ea`, `47dfa5e`, `1df4e15`, `63dd2aa`, `d3c98e0`, `46257e8`): Pembuatan hirarki `AppResult` & `AppError`, utilitas *hashing* SHA-256, validator formulir akun (`BR-02`, `BR-05`), pengelolaan preferensi tampilan/suara dengan Jetpack DataStore, enkripsi sesi Android Keystore, widget global (`LoadingIndicatorView`, `EmptyStateView`, `ConfirmActionDialog`), sistem desain *tactile* bergaya Duolingo, serta 72 frasa awal `phrasebook_seed.json`.
- **Skema Basis Data Lokal Room (7 Tabel)** (`c662f97`, `515fb84`, `040d211`, `f4c41b4`, `02b6564`, `e2c2a31`, `57a7555`): Implementasi 7 entitas Room (`user_profile`, `translation_history`, `phrase_category`, `phrase`, `bookmark`, `audio_cache`, `translation_cache`) sesuai ERD & RAT SRS beserta *interface* DAO dan ekspor skema JSON `1.json`.
- **Lapisan Jaringan JWT, Repository & Mesin Audio TTS Berlapis** (`531dc19`): Integrasi klien Retrofit + OkHttp `Authenticator` pembaruan token sesi otomatis, `AuthRepository`, `TranslationRepository`, `HistoryRepository` (200 FIFO), `BookmarkRepository`, `PhrasebookRepository`, serta `PronunciationPlayerManager` (ExoPlayer + cache MP3 50 MB LRU + *fallback* Android TTS).
- **Sistem Autentikasi Akun & Onboarding** (`0e9f04c`): Implementasi `AuthViewModel`, layar Onboarding 3 slide interaktif, layar Login dengan *lockout* hitung mundur 30 detik setelah 5 kali gagal, *Bottom Sheet* Reset Kata Sandi, serta layar Register.
- **Fitur Translator Dua Arah & Modul Phrasebook** (`c03ff99`): Implementasi halaman Translator dua arah dengan *debounce* 500 ms, tombol Tukar Arah bahasa, salin teks, coba lagi, serta halaman Phrasebook 6 kategori dengan kartu akses cepat Darurat berwarna merah kontras dan pencarian lintas kategori.
- **Riwayat, Bookmark, Pengaturan, Navigasi 4 Tab & Pengujian** (`6e7a88f`, `6e9e44c`): Implementasi halaman Riwayat dengan *Snackbar* Batalkan (*Undo*) 4 detik, halaman Bookmark Favorit, halaman Pengaturan (tema reaktif, kecepatan suara, manajemen cache MP3, Logout, dan Tentang Aplikasi Google Gemini API), integrasi `TagalogGoAppShell`, serta pengujian unit aturan bisnis.
- **Perbaikan Bug Kritis & Kepatuhan SRS** (`d8b153b`, `ea1c5b9`): Penggantian `OnConflictStrategy.REPLACE` menjadi `@Upsert` pada `UserProfileDao` & `PhrasebookDao` untuk mencegah penghapusan riwayat/bookmark akibat `ON DELETE CASCADE` saat login ulang (`REQ-18`), penambahan `Mutex` pada `PhrasebookSeeder`, pemisahan kegagalan jaringan dari hitungan *lockout* login (`REQ-11`), pesan sesi kedaluwarsa 401 (`REQ-15`), perlindungan output usang Translator, perbaikan *race condition* & pemulihan cache MP3 korup di `PronunciationPlayerManager`, serta isolasi ViewModel per `userUid` (`BR-07`).
- **Peningkatan Animasi, UI/UX & Poles Interaksi** (`8c1f898`, `92cc210`, `52e949b`, `1fe6c04`, `31f5639`): Perbaikan kontras *status bar* mode gelap/terang, tombol 3D taktil dengan animasi tekan fisik & getar (*haptic*), tombol suara *pulse ring*, animasi *bookmark pop* & *copy checkmark*, dialog konfirmasi modern, efek *parallax* Onboarding, meter kekuatan kata sandi *real-time* (`BR-02`), *shimmer loading* & tips budaya interaktif di Translator, filter sumber & suara dua arah di Bookmark, kartu tema visual & ulang panduan Onboarding di Pengaturan, serta transisi layar & lencana **Suara Luring** di `TagalogGoAppShell`.
