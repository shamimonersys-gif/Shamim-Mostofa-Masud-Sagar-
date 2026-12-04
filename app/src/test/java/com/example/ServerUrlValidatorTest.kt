package com.example

import com.example.data.DEFAULT_SERVER_URL
import com.example.data.ServerUrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerUrlValidatorTest {

    @Test
    fun `normalizes bare IP and port to http URL`() {
        val result = ServerUrlValidator.normalize("103.132.155.21:8081")
        assertTrue(result.isSuccess)
        assertEquals(DEFAULT_SERVER_URL, result.getOrNull())
    }

    @Test
    fun `preserves explicit https URL`() {
        val result = ServerUrlValidator.normalize("  https://erp.onersys.com/login  ")
        assertTrue(result.isSuccess)
        assertEquals("https://erp.onersys.com/login", result.getOrNull())
    }

    @Test
    fun `rejects empty and dangerous schemes`() {
        assertTrue(ServerUrlValidator.normalize("   ").isFailure)
        assertTrue(ServerUrlValidator.normalize("javascript:alert(1)").isFailure)
        assertTrue(ServerUrlValidator.normalize("file:///etc/passwd").isFailure)
    }
}
