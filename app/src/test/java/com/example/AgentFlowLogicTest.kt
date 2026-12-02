package com.example

import com.example.data.network.AgentAutomationClient
import com.example.util.LanguageManager
import com.example.util.isValidHttpUrl
import com.example.util.normalizeWebUrl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AgentFlowLogicTest {

    @Test
    fun `supported languages includes all eight expected locales`() {
        val codes = LanguageManager.supportedLanguages.map { it.code }
        assertEquals(listOf("en", "tr", "es", "de", "fr", "ar", "hi", "ja"), codes)
    }

    @Test
    fun `normalizeWebUrl prepends https for bare hosts and preserves web schemes`() {
        assertEquals("https://example.com", normalizeWebUrl("example.com"))
        assertEquals("http://localhost:8000/hook", normalizeWebUrl("http://localhost:8000/hook"))
        assertEquals("https://n8n.example.com", normalizeWebUrl("  https://n8n.example.com  "))
    }

    @Test
    fun `isValidHttpUrl enforces https for remote hosts and allows local loopback http`() {
        assertTrue(isValidHttpUrl("https://n8n.example.com/webhook/agent"))
        assertTrue(isValidHttpUrl("http://10.0.2.2:8000/run"))
        assertTrue(isValidHttpUrl("http://localhost:5678/webhook"))
        assertFalse(isValidHttpUrl("http://remote.example.com/webhook"))
        assertFalse(isValidHttpUrl("ftp://example.com/file"))
        assertFalse(isValidHttpUrl("javascript:alert(1)"))
        assertFalse(isValidHttpUrl("not a url"))
        assertFalse(isValidHttpUrl("https://"))
    }

    @Test
    fun `buildPayloadJson emits expected schema`() {
        val client = AgentAutomationClient()
        val payload = client.buildPayloadJson(
            userId = "demo_user_001",
            task = "Summarize page",
            targetUrlOrApp = "https://example.com",
            languageTag = "tr",
            pretty = false,
        )
        val json = JSONObject(payload)
        assertEquals("demo_user_001", json.getString("user_id"))
        assertEquals("tr", json.getString("language"))
        assertEquals("Summarize page", json.getString("task"))
        assertEquals("https://example.com", json.getString("target"))
    }

    @Test
    fun `tryFormatJson formats valid json and preserves plain text`() {
        val formatted = AgentAutomationClient.tryFormatJson("{\"status\":\"ok\"}")
        assertTrue(formatted.contains("\n"))
        assertEquals("plain response", AgentAutomationClient.tryFormatJson("plain response"))
    }
}
