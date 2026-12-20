package com.example.tagaloggo.data.remote

import com.example.tagaloggo.BuildConfig
import com.example.tagaloggo.data.local.session.EncryptedSessionManager
import com.example.tagaloggo.util.AppConfig
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

fun interface TokenRefreshHandler {
    suspend fun refreshTokenOrNull(): String?
}

/**
 * Konfigurasi Retrofit 2 & OkHttp 4 dengan penyisipan Bearer JWT otomatis (REQ-13),
 * pembaruan token sesi transparan saat HTTP 401 (REQ-14), serta pengakhiran sesi
 * saat refresh token dicabut (REQ-15).
 */
object NetworkClient {

    private const val HEADER_AUTHORIZATION = "Authorization"
    private const val HEADER_RETRY_MARKER = "X-Auth-Retried"

    fun createApiService(
        sessionManager: EncryptedSessionManager,
        tokenRefreshHandler: TokenRefreshHandler,
        onSessionExpired: () -> Unit
    ): TagalogGoApiService {
        val authInterceptor = Interceptor { chain ->
            val currentSession = sessionManager.getSession()
            val original = chain.request()
            val requestBuilder = original.newBuilder()
                .header("Accept", "application/json, audio/mpeg")

            if (currentSession != null && original.header(HEADER_AUTHORIZATION) == null) {
                requestBuilder.header(HEADER_AUTHORIZATION, "Bearer ${currentSession.idToken}")
            }
            chain.proceed(requestBuilder.build())
        }

        val tokenAuthenticator = Authenticator { _: Route?, response: Response ->
            if (response.request.header(HEADER_RETRY_MARKER) != null) {
                onSessionExpired()
                return@Authenticator null
            }

            val refreshedToken = runBlocking {
                tokenRefreshHandler.refreshTokenOrNull()
            }

            if (refreshedToken.isNullOrBlank()) {
                sessionManager.clearSession()
                onSessionExpired()
                null
            } else {
                sessionManager.updateIdToken(refreshedToken)
                response.request.newBuilder()
                    .header(HEADER_AUTHORIZATION, "Bearer $refreshedToken")
                    .header(HEADER_RETRY_MARKER, "true")
                    .build()
            }
        }

        val okHttpBuilder = OkHttpClient.Builder()
            .connectTimeout(AppConfig.NETWORK_CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(AppConfig.NETWORK_READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            okHttpBuilder.addInterceptor(logging)
        }

        val normalizedBaseUrl = if (AppConfig.API_BASE_URL.endsWith("/")) {
            AppConfig.API_BASE_URL
        } else {
            "${AppConfig.API_BASE_URL}/"
        }

        return Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(okHttpBuilder.build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TagalogGoApiService::class.java)
    }
}
