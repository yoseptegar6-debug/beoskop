package com.beoskop.player.data.drive

import org.junit.Assert.assertTrue
import org.junit.Test

class DriveErrorParserTest {

    @Test
    fun parse_401IsUnauthorized() {
        assertTrue(DriveErrorParser.parse(401, null) is DriveApiError.Unauthorized)
    }

    @Test
    fun parse_403CannotDownloadIsRestrictedByOwner() {
        val body = """{"error":{"code":403,"message":"Cannot download","errors":[{"reason":"cannotDownloadFile"}]}}"""
        assertTrue(DriveErrorParser.parse(403, body) is DriveApiError.RestrictedByOwner)
    }

    @Test
    fun parse_403QuotaExceededIsQuotaError() {
        val body = """{"error":{"code":403,"message":"Quota exceeded","errors":[{"reason":"downloadQuotaExceeded"}]}}"""
        assertTrue(DriveErrorParser.parse(403, body) is DriveApiError.QuotaExceeded)
    }

    @Test
    fun parse_404IsNotFoundAnd429IsRetryable() {
        assertTrue(DriveErrorParser.parse(404, null) is DriveApiError.FileNotFound)
        assertTrue(DriveErrorParser.parse(429, null) is DriveApiError.Retryable)
        assertTrue(DriveErrorParser.parse(503, null) is DriveApiError.Retryable)
    }
}
