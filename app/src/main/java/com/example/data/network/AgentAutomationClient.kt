package com.example.data.network

import com.example.util.isValidHttpUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AutomationExecutionResponse(
    val requestPayloadJson: String,
    val httpCode: Int?,
    val isSuccess: Boolean,
    val latencyMs: Long,
    val rawBody: String,
    val prettyBody: String,
    val errorMessage: String? = null,
)

class AgentAutomationClient(
    private val baseClient: OkHttpClient = OkHttpClient(),
) {
    fun buildPayloadJson(
        userId: String,
        task: String,
        targetUrlOrApp: String,
        languageTag: String,
        pretty: Boolean = true,
    ): String {
        val json = JSONObject().apply {
            put("user_id", userId)
            put("language", languageTag)
            put("task", task)
            put("target", targetUrlOrApp)
        }
        return if (pretty) json.toString(2) else json.toString()
    }

    suspend fun runAutomation(
        webhookUrl: String,
        userId: String,
        task: String,
        targetUrlOrApp: String,
        languageTag: String,
        authHeaderName: String = "",
        authHeaderValue: String = "",
        timeoutSeconds: Int = 30,
    ): AutomationExecutionResponse = withContext(Dispatchers.IO) {
        val compactPayload = buildPayloadJson(
            userId = userId,
            task = task,
            targetUrlOrApp = targetUrlOrApp,
            languageTag = languageTag,
            pretty = false,
        )
        val prettyPayload = buildPayloadJson(
            userId = userId,
            task = task,
            targetUrlOrApp = targetUrlOrApp,
            languageTag = languageTag,
            pretty = true,
        )

        val startNs = System.nanoTime()
        try {
            if (!isValidHttpUrl(webhookUrl)) {
                return@withContext AutomationExecutionResponse(
                    requestPayloadJson = prettyPayload,
                    httpCode = null,
                    isSuccess = false,
                    latencyMs = 1L,
                    rawBody = "Blocked insecure webhook URL. Use https:// (or http://localhost).",
                    prettyBody = "Blocked insecure webhook URL. Use https:// (or http://localhost).",
                    errorMessage = "Insecure or invalid webhook URL",
                )
            }

            val client = baseClient.newBuilder()
                .connectTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .writeTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.CLEARTEXT))
                .build()

            val body = compactPayload
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val requestBuilder = Request.Builder()
                .url(webhookUrl.trim())
                .header("Accept", "application/json")
                .header("Accept-Language", languageTag)
                .post(body)

            if (authHeaderName.isNotBlank() && authHeaderValue.isNotBlank()) {
                requestBuilder.header(authHeaderName.trim(), authHeaderValue.trim())
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                val raw = response.body?.string().orEmpty()
                val effectiveRaw = raw.ifBlank { "{\"status\":\"ok\",\"http_code\":${response.code}}" }
                val pretty = tryFormatJson(effectiveRaw)

                if (!response.isSuccessful) {
                    AutomationExecutionResponse(
                        requestPayloadJson = prettyPayload,
                        httpCode = response.code,
                        isSuccess = false,
                        latencyMs = elapsedMs,
                        rawBody = effectiveRaw,
                        prettyBody = pretty,
                        errorMessage = "HTTP ${response.code}: ${response.message.ifBlank { "Request failed" }}",
                    )
                } else {
                    AutomationExecutionResponse(
                        requestPayloadJson = prettyPayload,
                        httpCode = response.code,
                        isSuccess = true,
                        latencyMs = elapsedMs,
                        rawBody = effectiveRaw,
                        prettyBody = pretty,
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val errMsg = e.localizedMessage ?: e.javaClass.simpleName
            AutomationExecutionResponse(
                requestPayloadJson = prettyPayload,
                httpCode = null,
                isSuccess = false,
                latencyMs = elapsedMs,
                rawBody = errMsg,
                prettyBody = errMsg,
                errorMessage = errMsg,
            )
        }
    }

    companion object {
        fun tryFormatJson(raw: String): String {
            val trimmed = raw.trim()
            return try {
                when {
                    trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                    trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                    else -> raw
                }
            } catch (_: Exception) {
                raw
            }
        }
    }
}
