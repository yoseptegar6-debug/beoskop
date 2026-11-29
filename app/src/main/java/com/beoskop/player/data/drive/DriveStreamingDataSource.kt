package com.beoskop.player.data.drive

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

/**
 * Wraps OkHttp for Media3 ExoPlayer Google Drive streaming:
 * - Attaches Authorization: Bearer <token> on every Range request
 * - Automatically refreshes expired OAuth token once upon HTTP 401 so movies > 1 hour never interrupt!
 */
@OptIn(UnstableApi::class)
object DriveStreamingDataSource {

    fun createFactory(
        baseClient: OkHttpClient,
        authManager: DriveAuthManager
    ): DataSource.Factory {
        val driveClient = baseClient.newBuilder()
            .addInterceptor(DriveAuthInterceptor(authManager))
            .build()
        return OkHttpDataSource.Factory(driveClient)
    }

    private class DriveAuthInterceptor(
        private val authManager: DriveAuthManager
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val original = chain.request()
            val token = authManager.getAccessTokenBlocking(forceRefresh = false)
            val authedReq = if (!token.isNullOrBlank()) {
                original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                original
            }

            val firstResponse = chain.proceed(authedReq)
            if (firstResponse.code != 401) {
                return firstResponse
            }

            // Refresh token once and retry request seamlessly
            firstResponse.close()
            val freshToken = authManager.getAccessTokenBlocking(forceRefresh = true)
            if (freshToken.isNullOrBlank()) {
                return chain.proceed(original)
            }
            val retried = original.newBuilder()
                .header("Authorization", "Bearer $freshToken")
                .build()
            return chain.proceed(retried)
        }
    }
}
