package com.beoskop.player.data.drive

sealed interface DriveApiError {
    data object Unauthorized : DriveApiError
    data class RestrictedByOwner(val reason: String) : DriveApiError
    data class QuotaExceeded(val reason: String) : DriveApiError
    data object FileNotFound : DriveApiError
    data class Retryable(val httpCode: Int) : DriveApiError
    data class Other(val httpCode: Int, val message: String) : DriveApiError
}

/**
 * Pure-Kotlin parser for exact Google Drive API v3 error reasons (PRD v1.2 Section 4).
 */
object DriveErrorParser {

    private val reasonRegex = Regex(""""reason"\s*:\s*"([^"]+)"""")
    private val messageRegex = Regex(""""message"\s*:\s*"([^"]+)"""")

    fun parse(httpCode: Int, responseBody: String?): DriveApiError {
        if (httpCode == 401) return DriveApiError.Unauthorized
        if (httpCode == 404) return DriveApiError.FileNotFound
        if (httpCode == 429 || httpCode in 500..599) return DriveApiError.Retryable(httpCode)

        val reason = extractReason(responseBody)
        val message = extractMessage(responseBody)

        if (httpCode == 403) {
            return when (reason) {
                "downloadQuotaExceeded",
                "userRateLimitExceeded",
                "rateLimitExceeded",
                "dailyLimitExceeded" -> DriveApiError.QuotaExceeded(reason)

                "cannotDownloadFile",
                "cannotDownloadAbusiveFile",
                "insufficientFilePermissions",
                "forbidden",
                "copyRequiresWriterPermission",
                "domainPolicy" -> DriveApiError.RestrictedByOwner(reason)

                else -> {
                    if (message.contains("quota", ignoreCase = true)) {
                        DriveApiError.QuotaExceeded(reason.ifBlank { "quota" })
                    } else {
                        DriveApiError.RestrictedByOwner(reason.ifBlank { "forbidden" })
                    }
                }
            }
        }

        return DriveApiError.Other(httpCode, message.ifBlank { "HTTP $httpCode" })
    }

    internal fun extractReason(body: String?): String {
        if (body.isNullOrBlank()) return ""
        return reasonRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun extractMessage(body: String?): String {
        if (body.isNullOrBlank()) return ""
        return messageRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
    }
}
