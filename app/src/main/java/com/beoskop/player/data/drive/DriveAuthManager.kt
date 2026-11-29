package com.beoskop.player.data.drive

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String, val email: String?) : DriveAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Failed(val message: String) : DriveAuthOutcome
}

/**
 * Manages Google Drive OAuth via Play Services Authorization API (scope: drive.readonly).
 * Passwords are never seen, and access tokens are kept only in memory (never stored in Room).
 */
@Singleton
class DriveAuthManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    companion object {
        const val DRIVE_READONLY_SCOPE = "https://www.googleapis.com/auth/drive.readonly"
    }

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var tokenFetchedAtMs: Long = 0L

    private fun buildAuthRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_READONLY_SCOPE)))
            .build()
    }

    suspend fun requestAuthorization(): DriveAuthOutcome = withContext(Dispatchers.IO) {
        runCatching {
            val result = Identity.getAuthorizationClient(context)
                .authorize(buildAuthRequest())
                .await()

            if (result.hasResolution()) {
                val pi = result.pendingIntent
                if (pi != null) {
                    DriveAuthOutcome.NeedsConsent(pi)
                } else {
                    DriveAuthOutcome.Failed("Google authorization consent unavailable")
                }
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    DriveAuthOutcome.Failed("No access token returned")
                } else {
                    cachedToken = token
                    tokenFetchedAtMs = System.currentTimeMillis()
                    val email = fetchUserEmail(token)
                    DriveAuthOutcome.Authorized(token, email)
                }
            }
        }.getOrElse { err ->
            DriveAuthOutcome.Failed(err.localizedMessage ?: "Google Drive authorization failed")
        }
    }

    suspend fun handleConsentResult(data: Intent?): DriveAuthOutcome = withContext(Dispatchers.IO) {
        if (data == null) return@withContext DriveAuthOutcome.Failed("Authorization cancelled")
        runCatching {
            val result: AuthorizationResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                DriveAuthOutcome.Failed("No access token returned")
            } else {
                cachedToken = token
                tokenFetchedAtMs = System.currentTimeMillis()
                val email = fetchUserEmail(token)
                DriveAuthOutcome.Authorized(token, email)
            }
        }.getOrElse { err ->
            DriveAuthOutcome.Failed(err.localizedMessage ?: "Failed to read authorization result")
        }
    }

    /**
     * Obtains a valid access token silently, refreshing if forceRefresh is true or near 50 minutes old.
     */
    suspend fun getAccessToken(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        val current = cachedToken
        val ageMs = System.currentTimeMillis() - tokenFetchedAtMs
        if (!forceRefresh && !current.isNullOrBlank() && ageMs < 50 * 60 * 1000L) {
            return@withContext current
        }

        runCatching {
            val result = Identity.getAuthorizationClient(context)
                .authorize(buildAuthRequest())
                .await()
            if (!result.hasResolution()) {
                val fresh = result.accessToken
                if (!fresh.isNullOrBlank()) {
                    cachedToken = fresh
                    tokenFetchedAtMs = System.currentTimeMillis()
                    return@withContext fresh
                }
            }
            null
        }.getOrNull()
    }

    fun getAccessTokenBlocking(forceRefresh: Boolean = false): String? {
        return kotlinx.coroutines.runBlocking { getAccessToken(forceRefresh) }
    }

    suspend fun revokeAndSignOut() = withContext(Dispatchers.IO) {
        val token = cachedToken ?: getAccessToken(forceRefresh = false)
        cachedToken = null
        tokenFetchedAtMs = 0L
        if (!token.isNullOrBlank()) {
            runCatching {
                val req = Request.Builder()
                    .url("https://oauth2.googleapis.com/revoke?token=$token")
                    .post("".toRequestBody(null))
                    .build()
                okHttpClient.newCall(req).execute().close()
            }
        }
    }

    private fun fetchUserEmail(accessToken: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/about?fields=user(emailAddress)")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                JSONObject(body)
                    .optJSONObject("user")
                    ?.optString("emailAddress")
                    ?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }
}
