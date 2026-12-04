package com.example

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.DEFAULT_SERVER_URL
import com.example.data.ServerHistoryCodec
import com.example.data.ServerUrlValidator
import com.example.ui.server.ServerChipItem
import com.example.ui.server.ServerClipboardUtils
import com.example.ui.server.ServerSearchHelper
import com.example.ui.server.isLikelyEmulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerUrlValidatorTest {

    @Test
    fun `normalizes bare IP and port to http URL`() {
        val ips = listOf(
            "103.143.148.246:7007",
            "103.147.182.94:7401",
            "160.30.189.165:7700",
            "103.132.155.21:7301",
            "103.106.118.58:7503",
        )
        ips.forEach { raw ->
            val result = ServerUrlValidator.normalize(raw)
            assertTrue(result.isSuccess)
            assertEquals("http://$raw/", result.getOrNull())
        }
        assertEquals("http://160.30.189.165:7700/", DEFAULT_SERVER_URL)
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

    @Test
    fun `server history codec prepends deduplicates and caps at 25`() {
        val initial = listOf(
            "http://160.30.189.165:7700/",
            "http://103.143.148.246:7007/",
        )
        val reordered = ServerHistoryCodec.prepend(initial, "HTTP://103.143.148.246:7007/")
        assertEquals(
            listOf("HTTP://103.143.148.246:7007/", "http://160.30.189.165:7700/"),
            reordered,
        )

        var history = emptyList<String>()
        for (i in 1..28) {
            history = ServerHistoryCodec.prepend(history, "http://192.168.1.$i:8080/")
        }
        assertEquals(25, history.size)
        assertEquals("http://192.168.1.28:8080/", history.first())

        val encoded = ServerHistoryCodec.encode(history)
        assertEquals(history, ServerHistoryCodec.decode(encoded))
    }

    @Test
    fun `clipboard utils sanitizes newlines and inserts at selection`() {
        assertEquals(
            "http://103.106.118.58:7503/",
            ServerClipboardUtils.sanitizeSingleLine("  http://103.106.118.58:7503/\r\n "),
        )

        val current = TextFieldValue(
            text = "http://old.example:7000/",
            selection = TextRange(7, 18),
        )
        val updated = ServerClipboardUtils.insertAtSelection(current, "103.132.155.21\n")
        assertEquals("http://103.132.155.21:7000/", updated.text)
        assertEquals(TextRange(21), updated.selection)
    }

    @Test
    fun `search helper matches by port middle octet label and tokens`() {
        val chips = listOf(
            ServerChipItem("Oner Systems", "http://160.30.189.165:7700/", isSaved = true, isPreset = true),
            ServerChipItem("A2Z Trading", "http://103.143.148.246:7007/", isSaved = false, isPreset = true),
            ServerChipItem("Saved IP", "http://103.106.118.58:7503/", isSaved = true, isPreset = false),
        )

        assertEquals(1, ServerSearchHelper.filterChips(chips, "7503").size)
        assertEquals("http://103.106.118.58:7503/", ServerSearchHelper.filterChips(chips, "118.58").single().url)
        assertEquals("http://103.143.148.246:7007/", ServerSearchHelper.filterChips(chips, "a2z").single().url)
        assertEquals("http://160.30.189.165:7700/", ServerSearchHelper.filterChips(chips, "160 7700").single().url)
        assertTrue(ServerSearchHelper.isSameServerUrl("103.106.118.58:7503", "http://103.106.118.58:7503/"))
        assertFalse(ServerSearchHelper.isSameServerUrl("103.106.118.58:7503", "http://160.30.189.165:7700/"))
    }

    @Test
    fun `emulator detector identifies emulator and physical device fingerprints`() {
        assertTrue(
            isLikelyEmulator(
                fingerprint = "google/sdk_gphone64_x86_64/emu64xa:15/...",
                model = "sdk_gphone64_x86_64",
                manufacturer = "Google",
                brand = "google",
                device = "emu64xa",
                hardware = "ranchu",
                product = "sdk_gphone64_x86_64",
            ),
        )
        assertFalse(
            isLikelyEmulator(
                fingerprint = "samsung/a54xnsxx/a54x:14/UP1A.231005.007/A546EXXU8CXG1:user/release-keys",
                model = "SM-A546E",
                manufacturer = "samsung",
                brand = "samsung",
                device = "a54x",
                hardware = "s5e8835",
                product = "a54xnsxx",
            ),
        )
    }
}
