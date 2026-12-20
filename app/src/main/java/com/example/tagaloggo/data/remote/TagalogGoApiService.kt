package com.example.tagaloggo.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Streaming

data class TranslateRequest(
    @SerializedName("text") val text: String,
    @SerializedName("source_lang") val sourceLang: String,
    @SerializedName("target_lang") val targetLang: String
)

data class TranslateResponse(
    @SerializedName("translated_text") val translatedText: String
)

data class TtsRequest(
    @SerializedName("text") val text: String,
    @SerializedName("lang") val lang: String
)

/**
 * Kontrak klien HTTP Retrofit menuju Backend Proxy (SRS Bab 4.4).
 */
interface TagalogGoApiService {

    @POST("translate")
    suspend fun translate(
        @Body request: TranslateRequest
    ): Response<TranslateResponse>

    @Streaming
    @POST("tts")
    suspend fun synthesizeSpeech(
        @Body request: TtsRequest
    ): Response<ResponseBody>
}
