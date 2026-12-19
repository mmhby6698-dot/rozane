package ir.roozaneh.app.data.ai

import ir.roozaneh.app.data.local.AiModelEntity
import ir.roozaneh.app.data.local.AiProviderEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AiResult(
    val text: String,
    val latencyMs: Long
)

class AiException(message: String) : IOException(message)

/**
 * One adapter that understands the three wire formats used by the supported
 * providers. New OpenAI-compatible vendors need no code at all: the
 * "CUSTOM" kind plus a base URL is enough.
 */
class AiClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    fun modelsFor(provider: AiProviderEntity): List<String> =
        provider.models.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    suspend fun testConnection(provider: AiProviderEntity, apiKey: String, model: String): Result<String> =
        runCatching {
            val reply = complete(provider, apiKey, model, "Reply with the single word: pong", maxTokens = 16)
            if (reply.text.isBlank()) throw AiException("Empty response") else reply.text.trim()
        }

    /** URL, JSON body and headers of a completion request (no network). */
    internal fun buildRequest(
        provider: AiProviderEntity,
        key: String,
        model: String,
        prompt: String,
        system: String?,
        maxTokens: Int
    ): Triple<String, kotlinx.serialization.json.JsonObject, Map<String, String>> {
        val base = provider.baseUrl.trim().trimEnd('/')
        return when (provider.kind.uppercase()) {
            "ANTHROPIC" -> Triple(
                if (base.contains("/v1/messages")) base else "$base/v1/messages",
                buildJsonObject {
                    put("model", model)
                    put("max_tokens", maxTokens)
                    system?.let { put("system", it) }
                    put("messages", buildJsonArray {
                        add(buildJsonObject {
                            put("role", "user")
                            put("content", prompt)
                        })
                    })
                },
                mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01")
            )

            "GEMINI" -> {
                val root = if (base.contains("/v1beta")) base else "$base/v1beta"
                Triple(
                    // The key goes in the x-goog-api-key header, never in the URL query string
                    // (URLs end up in logs, proxies and error reports).
                    "$root/models/$model:generateContent",
                    buildJsonObject {
                        system?.let {
                            put("systemInstruction", buildJsonObject {
                                put("parts", buildJsonArray { add(buildJsonObject { put("text", it) }) })
                            })
                        }
                        put("contents", buildJsonArray {
                            add(buildJsonObject {
                                put("role", "user")
                                put("parts", buildJsonArray { add(buildJsonObject { put("text", prompt) }) })
                            })
                        })
                        put("generationConfig", buildJsonObject { put("maxOutputTokens", maxTokens) })
                    },
                    mapOf("x-goog-api-key" to key)
                )
            }

            else -> {
                // OpenAI-compatible: OpenAI, Grok (x.ai), DeepSeek, Qwen (DashScope) and custom gateways.
                val messages = buildJsonArray {
                    system?.let {
                        add(buildJsonObject {
                            put("role", "system")
                            put("content", it)
                        })
                    }
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", prompt)
                    })
                }
                Triple(
                    if (base.endsWith("/chat/completions")) base else "$base/chat/completions",
                    buildJsonObject {
                        put("model", model)
                        put("messages", messages)
                        put("temperature", 0.4)
                        put("max_tokens", maxTokens)
                    },
                    mapOf("Authorization" to "Bearer $key")
                )
            }
        }

    }

    fun complete(
        provider: AiProviderEntity,
        apiKey: String,
        model: String,
        prompt: String,
        system: String? = null,
        maxTokens: Int = 1500
    ): AiResult {
        val started = System.currentTimeMillis()
        val key = apiKey.trim()
        if (key.isEmpty()) throw AiException("Missing API key for ${provider.name}")

        val (url, body, headers) = buildRequest(provider, key, model, prompt, system, maxTokens)

        val request = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody(mediaType))
            .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
            .build()

        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching {
                    json.parseToJsonElement(raw).jsonObject["error"]
                        ?.let { element ->
                            element.jsonObject["message"]?.jsonPrimitive?.content
                                ?: element.jsonPrimitive.content
                        }
                }.getOrNull()
                throw AiException("HTTP ${response.code}: ${message ?: raw.take(240)}")
            }
            val parsed = json.parseToJsonElement(raw) as? JsonObject
                ?: throw AiException("Malformed response")
            val text = when (provider.kind.uppercase()) {
                "ANTHROPIC" -> parsed["content"]?.jsonArray
                    ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.content ?: "" }
                "GEMINI" -> parsed["candidates"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
                    ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.content ?: "" }
                else -> parsed["choices"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
            }
            return AiResult(text.orEmpty(), System.currentTimeMillis() - started)
        }
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"

        val PRESETS = listOf(
            ProviderPreset("OPENAI", "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini,gpt-4o,o4-mini"),
            ProviderPreset("GEMINI", "Google Gemini", "https://generativelanguage.googleapis.com", "$DEFAULT_GEMINI_MODEL,gemini-2.0-flash,gemini-1.5-pro"),
            ProviderPreset("ANTHROPIC", "Anthropic Claude", "https://api.anthropic.com", "claude-3-5-sonnet-latest,claude-3-5-haiku-latest"),
            ProviderPreset("GROK", "xAI Grok", "https://api.x.ai/v1", "grok-beta,grok-2-latest"),
            ProviderPreset("DEEPSEEK", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat,deepseek-reasoner"),
            ProviderPreset("QWEN", "Alibaba Qwen", "https://dashscope-intl.aliyuncs.com/compatible-mode/v1", "qwen-plus,qwen-turbo"),
            ProviderPreset("CUSTOM", "Custom / compatible API", "", "")
        )
    }
}

data class ProviderPreset(
    val kind: String,
    val label: String,
    val baseUrl: String,
    val models: String
)
