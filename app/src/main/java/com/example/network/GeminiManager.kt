package com.example.network

import com.example.data.model.AIConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/"

    /**
     * Tests the connectivity to the configured endpoint.
     * Works by sending a minimalist prompt.
     */
    suspend fun testConnection(config: AIConfig): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(Exception("API Key 不能为空"))
        }

        val baseUrl = if (config.baseUrl.isBlank()) DEFAULT_BASE_URL else config.baseUrl
        val model = if (config.modelName.isBlank()) "gemini-3.5-flash" else config.modelName

        // Construct standard URL
        val url = if (baseUrl.contains("generativelanguage.googleapis.com")) {
            "${baseUrl.trimEnd('/')}/v1beta/models/$model:generateContent?key=${config.apiKey}"
        } else {
            // Hand over to custom proxy or fallback
            if (baseUrl.contains("?key=")) {
                baseUrl
            } else {
                "${baseUrl.trimEnd('/')}/v1beta/models/$model:generateContent?key=${config.apiKey}"
            }
        }

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "Ping. Respond with 'Pong' only.")
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.1f)
                put("maxOutputTokens", 10)
            })
        }

        val body = jsonRequest.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                val respBody = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    Result.success("连接成功！")
                } else {
                    Result.failure(Exception("HTTP $code: ${parseError(respBody)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Generates general content for writing assistance.
     */
    suspend fun generateContent(
        config: AIConfig,
        prompt: String,
        systemInstruction: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(Exception("API Key 未配置，请先在设置中配置 AI 参数"))
        }

        val baseUrl = if (config.baseUrl.isBlank()) DEFAULT_BASE_URL else config.baseUrl
        val model = if (config.modelName.isBlank()) "gemini-3.5-flash" else config.modelName

        val url = if (baseUrl.contains("generativelanguage.googleapis.com")) {
            "${baseUrl.trimEnd('/')}/v1beta/models/$model:generateContent?key=${config.apiKey}"
        } else {
            if (baseUrl.contains("?key=")) {
                baseUrl
            } else {
                "${baseUrl.trimEnd('/')}/v1beta/models/$model:generateContent?key=${config.apiKey}"
            }
        }

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", config.temperature)
                put("maxOutputTokens", config.maxTokens)
            })
            if (!systemInstruction.isNullOrBlank()) {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstruction)
                        })
                    })
                })
            }
        }

        val body = jsonRequest.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                val respBody = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val jsonObj = JSONObject(respBody)
                    val text = jsonObj.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")

                    if (!text.isNullOrBlank()) {
                        Result.success(text)
                    } else {
                        Result.failure(Exception("API返回内容为空。请检查模型配置。"))
                    }
                } else {
                    Result.failure(Exception("AI 调用失败 (HTTP $code): ${parseError(respBody)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseError(responseBody: String): String {
        return try {
            val json = JSONObject(responseBody)
            json.optJSONObject("error")?.optString("message") ?: responseBody
        } catch (e: Exception) {
            responseBody.take(150)
        }
    }
}
