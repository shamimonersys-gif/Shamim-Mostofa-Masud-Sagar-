package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class PresetServer(
    val label: String,
    val url: String,
)

val PRESET_SERVERS = listOf(
    PresetServer("Oner Systems", "http://160.30.189.165:7700/"),
    PresetServer("A2Z Trading", "http://103.143.148.246:7007/"),
    PresetServer("Tech Treasure", "http://103.147.182.94:7401/"),
    PresetServer("KR Systems", "http://103.132.155.21:7301/"),
    PresetServer("Cotec / GreenSun", "http://103.106.118.58:7503/"),
)

const val DEFAULT_SERVER_URL = "http://160.30.189.165:7700/"

sealed interface ServerProbeResult {
    data class Connected(
        val url: String,
        val statusCode: Int,
        val latencyMs: Long,
    ) : ServerProbeResult

    data class Failed(
        val url: String,
        val userMessage: String,
        val technicalReason: String,
    ) : ServerProbeResult
}

object ServerUrlValidator {
    private val blockedSchemes = listOf("javascript:", "file:", "content:", "data:", "intent:")

    fun normalize(rawInput: String): Result<String> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("অনুগ্রহ করে সার্ভার IP বা URL লিখুন।"))
        }

        val lower = trimmed.lowercase()
        if (blockedSchemes.any { lower.startsWith(it) }) {
            return Result.failure(IllegalArgumentException("শুধুমাত্র http:// বা https:// সার্ভার ঠিকানা ব্যবহারযোগ্য।"))
        }

        val withScheme = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }

        val parsed = withScheme.toHttpUrlOrNull()
            ?: return Result.failure(
                IllegalArgumentException("সঠিক IP বা URL ফরম্যাট দিন (যেমন: http://103.132.155.21:8081/)।"),
            )

        if (parsed.host.isBlank()) {
            return Result.failure(IllegalArgumentException("সার্ভার Host/IP পাওয়া যায়নি।"))
        }

        return Result.success(parsed.toString())
    }
}

class ServerConnector(
    private val client: OkHttpClient = defaultClient(),
) {
    suspend fun connect(rawInput: String): ServerProbeResult {
        val normalizedResult = ServerUrlValidator.normalize(rawInput)
        val normalizedUrl = normalizedResult.getOrElse { error ->
            return ServerProbeResult.Failed(
                url = rawInput,
                userMessage = error.message ?: "সঠিক সার্ভার IP দিন।",
                technicalReason = "Invalid URL",
            )
        }

        return withContext(Dispatchers.IO) {
            val startNanos = System.nanoTime()
            try {
                val request = Request.Builder()
                    .url(normalizedUrl)
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                    ServerProbeResult.Connected(
                        url = normalizedUrl,
                        statusCode = response.code,
                        latencyMs = elapsedMs,
                    )
                }
            } catch (e: SocketTimeoutException) {
                ServerProbeResult.Failed(
                    url = normalizedUrl,
                    userMessage = "সার্ভার থেকে রেসপন্স আসতে সময় শেষ হয়ে গেছে (Timeout)। IP ও পোর্ট যাচাই করুন।",
                    technicalReason = e.message ?: "SocketTimeoutException",
                )
            } catch (e: UnknownHostException) {
                ServerProbeResult.Failed(
                    url = normalizedUrl,
                    userMessage = "সার্ভার Host/IP খুঁজে পাওয়া যায়নি। ইন্টারনেট বা নেটওয়ার্ক সংযোগ দেখুন।",
                    technicalReason = e.message ?: "UnknownHostException",
                )
            } catch (e: ConnectException) {
                ServerProbeResult.Failed(
                    url = normalizedUrl,
                    userMessage = "সার্ভারটি এই IP ও পোর্টে সংযোগ গ্রহণ করছে না। সার্ভার চালু আছে কিনা দেখুন।",
                    technicalReason = e.message ?: "ConnectException",
                )
            } catch (e: IOException) {
                ServerProbeResult.Failed(
                    url = normalizedUrl,
                    userMessage = "সার্ভারের সাথে সংযুক্ত হওয়া যায়নি: ${e.localizedMessage ?: "Network error"}",
                    technicalReason = e.javaClass.simpleName,
                )
            }
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
