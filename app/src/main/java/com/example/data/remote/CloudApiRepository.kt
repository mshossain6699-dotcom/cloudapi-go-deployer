package com.example.data.remote

import com.example.data.model.ApiConfig
import com.example.data.model.ApiItem
import com.example.data.model.HttpLogEntry
import com.example.data.model.HttpMethod
import com.example.data.model.ProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class ApiCallResult<T>(
    val data: T? = null,
    val statusCode: Int? = null,
    val latencyMs: Long = 0L,
    val rawBody: String = "",
    val errorMessage: String? = null,
    val logEntry: HttpLogEntry
) {
    val isSuccess: Boolean get() = errorMessage == null
}

class CloudApiRepository {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    // Base URL is overridden per call via Retrofit @Url so users can change server URLs live.
    private val service: CloudApiService = Retrofit.Builder()
        .baseUrl("https://localhost/")
        .client(okHttpClient)
        .build()
        .create(CloudApiService::class.java)

    private val logIdCounter = AtomicLong(1L)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val localDevHosts = setOf("localhost", "127.0.0.1", "10.0.2.2")

    fun validateUrl(baseUrl: String): UrlValidationResult {
        val trimmed = baseUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return UrlValidationResult.InvalidFormat
        val parsed = trimmed.toHttpUrlOrNull() ?: return UrlValidationResult.InvalidFormat
        if (parsed.scheme == "http" && parsed.host.lowercase(Locale.ROOT) !in localDevHosts) {
            return UrlValidationResult.CleartextNotAllowed
        }
        return UrlValidationResult.Valid(trimmed)
    }

    suspend fun fetchItems(config: ApiConfig): ApiCallResult<List<ApiItem>> =
        withContext(Dispatchers.IO) {
            val targetUrl = config.fullItemsUrl
            val startNanos = System.nanoTime()
            try {
                val response = service.getItems(
                    fullUrl = targetUrl,
                    authorization = buildAuthHeader(config.authToken)
                )
                val latencyMs = elapsedMs(startNanos)
                val bodyString = if (response.isSuccessful) {
                    response.body()?.string().orEmpty()
                } else {
                    response.errorBody()?.string().orEmpty()
                }
                val formatted = prettyFormatJson(bodyString)
                if (response.isSuccessful) {
                    val items = parseItems(bodyString)
                    val log = buildLog(
                        method = HttpMethod.GET,
                        url = targetUrl,
                        statusCode = response.code(),
                        latencyMs = latencyMs,
                        isSuccess = true,
                        responseBody = formatted
                    )
                    ApiCallResult(
                        data = items,
                        statusCode = response.code(),
                        latencyMs = latencyMs,
                        rawBody = formatted,
                        logEntry = log
                    )
                } else {
                    val err = "HTTP ${response.code()} ${response.message()}".trim()
                    val log = buildLog(
                        method = HttpMethod.GET,
                        url = targetUrl,
                        statusCode = response.code(),
                        latencyMs = latencyMs,
                        isSuccess = false,
                        responseBody = formatted,
                        errorMessage = err
                    )
                    ApiCallResult(
                        statusCode = response.code(),
                        latencyMs = latencyMs,
                        rawBody = formatted,
                        errorMessage = err,
                        logEntry = log
                    )
                }
            } catch (e: IOException) {
                val latencyMs = elapsedMs(startNanos)
                val err = e.localizedMessage ?: "Network connection failed"
                val log = buildLog(
                    method = HttpMethod.GET,
                    url = targetUrl,
                    statusCode = null,
                    latencyMs = latencyMs,
                    isSuccess = false,
                    errorMessage = err
                )
                ApiCallResult(latencyMs = latencyMs, errorMessage = err, logEntry = log)
            } catch (e: Exception) {
                val latencyMs = elapsedMs(startNanos)
                val err = e.localizedMessage ?: "Unexpected error occurred"
                val log = buildLog(
                    method = HttpMethod.GET,
                    url = targetUrl,
                    statusCode = null,
                    latencyMs = latencyMs,
                    isSuccess = false,
                    errorMessage = err
                )
                ApiCallResult(latencyMs = latencyMs, errorMessage = err, logEntry = log)
            }
        }

    suspend fun createItem(
        config: ApiConfig,
        name: String,
        description: String
    ): ApiCallResult<Unit> = withContext(Dispatchers.IO) {
        val targetUrl = config.fullItemsUrl
        val payload = JSONObject().apply {
            put("name", name.trim())
            put("title", name.trim())
            if (description.isNotBlank()) {
                put("description", description.trim())
            }
        }.toString()
        val prettyPayload = prettyFormatJson(payload)
        val startNanos = System.nanoTime()

        try {
            val response = service.createItem(
                fullUrl = targetUrl,
                body = payload.toRequestBody(jsonMediaType),
                authorization = buildAuthHeader(config.authToken)
            )
            val latencyMs = elapsedMs(startNanos)
            val bodyString = if (response.isSuccessful) {
                response.body()?.string().orEmpty()
            } else {
                response.errorBody()?.string().orEmpty()
            }
            val formattedResponse = prettyFormatJson(bodyString)
            if (response.isSuccessful) {
                val log = buildLog(
                    method = HttpMethod.POST,
                    url = targetUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = true,
                    requestBody = prettyPayload,
                    responseBody = formattedResponse
                )
                ApiCallResult(
                    data = Unit,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    rawBody = formattedResponse,
                    logEntry = log
                )
            } else {
                val err = "HTTP ${response.code()} ${response.message()}".trim()
                val log = buildLog(
                    method = HttpMethod.POST,
                    url = targetUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = false,
                    requestBody = prettyPayload,
                    responseBody = formattedResponse,
                    errorMessage = err
                )
                ApiCallResult(
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    rawBody = formattedResponse,
                    errorMessage = err,
                    logEntry = log
                )
            }
        } catch (e: Exception) {
            val latencyMs = elapsedMs(startNanos)
            val err = e.localizedMessage ?: "Failed to create item"
            val log = buildLog(
                method = HttpMethod.POST,
                url = targetUrl,
                statusCode = null,
                latencyMs = latencyMs,
                isSuccess = false,
                requestBody = prettyPayload,
                errorMessage = err
            )
            ApiCallResult(latencyMs = latencyMs, errorMessage = err, logEntry = log)
        }
    }

    suspend fun deleteItem(
        config: ApiConfig,
        itemId: String
    ): ApiCallResult<Unit> = withContext(Dispatchers.IO) {
        val encodedId = URLEncoder.encode(itemId, "UTF-8").replace("+", "%20")
        val targetUrl = "${config.fullItemsUrl.trimEnd('/')}/$encodedId"
        val startNanos = System.nanoTime()

        try {
            val response = service.deleteItem(
                fullUrl = targetUrl,
                authorization = buildAuthHeader(config.authToken)
            )
            val latencyMs = elapsedMs(startNanos)
            val bodyString = if (response.isSuccessful) {
                response.body()?.string().orEmpty()
            } else {
                response.errorBody()?.string().orEmpty()
            }
            val formattedResponse = prettyFormatJson(bodyString)
            if (response.isSuccessful) {
                val log = buildLog(
                    method = HttpMethod.DELETE,
                    url = targetUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = true,
                    responseBody = formattedResponse
                )
                ApiCallResult(
                    data = Unit,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    rawBody = formattedResponse,
                    logEntry = log
                )
            } else {
                val err = "HTTP ${response.code()} ${response.message()}".trim()
                val log = buildLog(
                    method = HttpMethod.DELETE,
                    url = targetUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = false,
                    responseBody = formattedResponse,
                    errorMessage = err
                )
                ApiCallResult(
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    rawBody = formattedResponse,
                    errorMessage = err,
                    logEntry = log
                )
            }
        } catch (e: Exception) {
            val latencyMs = elapsedMs(startNanos)
            val err = e.localizedMessage ?: "Failed to delete item"
            val log = buildLog(
                method = HttpMethod.DELETE,
                url = targetUrl,
                statusCode = null,
                latencyMs = latencyMs,
                isSuccess = false,
                errorMessage = err
            )
            ApiCallResult(latencyMs = latencyMs, errorMessage = err, logEntry = log)
        }
    }

    suspend fun probeConnection(config: ApiConfig): Pair<ProbeResult, HttpLogEntry> {
        val result = fetchItems(config)
        val probe = ProbeResult(
            isSuccess = result.isSuccess,
            statusCode = result.statusCode,
            latencyMs = result.latencyMs,
            isHttps = config.isHttps,
            formattedBody = result.rawBody.ifBlank { if (result.isSuccess) "[]" else "" },
            itemCount = result.data?.size,
            errorMessage = result.errorMessage
        )
        return probe to result.logEntry
    }

    suspend fun triggerCloudDeployment(
        platform: com.example.data.model.DeployPlatform,
        apiToken: String,
        targetId: String,
        dockerImage: String
    ): Pair<com.example.data.model.DeployExecutionResult, HttpLogEntry> =
        withContext(Dispatchers.IO) {
            val cleanedTarget = targetId.trim()
            val cleanedImage = dockerImage.trim().ifBlank { "ghcr.io/user/go-items-api:latest" }
            val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

            val (endpointUrl, payloadJson) = when (platform) {
                com.example.data.model.DeployPlatform.RENDER -> {
                    val url = if (cleanedTarget.startsWith("https://", ignoreCase = true)) {
                        cleanedTarget
                    } else {
                        val encId = URLEncoder.encode(cleanedTarget, "UTF-8")
                        "https://api.render.com/v1/services/$encId/deploys"
                    }
                    val body = JSONObject().apply {
                        put("clearCache", "do_not_clear")
                        if (cleanedImage.isNotBlank()) {
                            put("imageUrl", cleanedImage)
                        }
                    }.toString()
                    url to body
                }

                com.example.data.model.DeployPlatform.FLY_IO -> {
                    val url = if (cleanedTarget.startsWith("https://", ignoreCase = true)) {
                        cleanedTarget
                    } else {
                        val encApp = URLEncoder.encode(cleanedTarget, "UTF-8")
                        "https://api.machines.dev/v1/apps/$encApp/machines"
                    }
                    val body = JSONObject().apply {
                        put(
                            "config",
                            JSONObject().apply {
                                put("image", cleanedImage)
                                put(
                                    "env",
                                    JSONObject().apply {
                                        put("PORT", "8080")
                                    }
                                )
                            }
                        )
                    }.toString()
                    url to body
                }

                com.example.data.model.DeployPlatform.RAILWAY -> {
                    if (cleanedTarget.startsWith("https://", ignoreCase = true)) {
                        cleanedTarget to JSONObject().apply {
                            put("dockerImage", cleanedImage)
                        }.toString()
                    } else {
                        val url = "https://backboard.railway.com/graphql/v2"
                        val query = "mutation ServiceInstanceDeploy(${'$'}serviceId: String!) { serviceInstanceDeploy(serviceId: ${'$'}serviceId) }"
                        val body = JSONObject().apply {
                            put("query", query)
                            put(
                                "variables",
                                JSONObject().apply {
                                    put("serviceId", cleanedTarget)
                                }
                            )
                        }.toString()
                        url to body
                    }
                }
            }

            val prettyRequest = prettyFormatJson(payloadJson)
            val startNanos = System.nanoTime()

            try {
                val response = service.createItem(
                    fullUrl = endpointUrl,
                    body = payloadJson.toRequestBody(jsonMediaType),
                    authorization = buildAuthHeader(apiToken)
                )
                val latencyMs = elapsedMs(startNanos)
                val rawResponse = if (response.isSuccessful) {
                    response.body()?.string().orEmpty()
                } else {
                    response.errorBody()?.string().orEmpty()
                }
                val formattedResponse = prettyFormatJson(rawResponse)
                val isOk = response.isSuccessful

                val summary = if (isOk) {
                    formattedResponse.ifBlank {
                        "HTTP ${response.code()} — Deployment triggered on ${platform.displayName}"
                    }
                } else {
                    val msg = formattedResponse.ifBlank { response.message() }
                    "HTTP ${response.code()}: $msg"
                }

                val log = buildLog(
                    method = HttpMethod.POST,
                    url = endpointUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = isOk,
                    requestBody = prettyRequest,
                    responseBody = formattedResponse,
                    errorMessage = if (isOk) null else "HTTP ${response.code()}"
                )

                val execResult = com.example.data.model.DeployExecutionResult(
                    platform = platform,
                    isSuccess = isOk,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    endpointUrl = endpointUrl,
                    responseSummary = summary.take(1500),
                    timestampLabel = timeLabel
                )
                execResult to log
            } catch (e: Exception) {
                val latencyMs = elapsedMs(startNanos)
                val err = e.localizedMessage ?: "Cloud deployment request failed"
                val log = buildLog(
                    method = HttpMethod.POST,
                    url = endpointUrl,
                    statusCode = null,
                    latencyMs = latencyMs,
                    isSuccess = false,
                    requestBody = prettyRequest,
                    errorMessage = err
                )
                val execResult = com.example.data.model.DeployExecutionResult(
                    platform = platform,
                    isSuccess = false,
                    statusCode = null,
                    latencyMs = latencyMs,
                    endpointUrl = endpointUrl,
                    responseSummary = err,
                    timestampLabel = timeLabel
                )
                execResult to log
            }
        }

    suspend fun sendChatMessage(
        chatConfig: com.example.data.model.ChatProviderConfig,
        history: List<com.example.data.model.ChatMessage>,
        userMessage: String,
        attachedFiles: List<com.example.data.model.UploadedCodeFile> = emptyList()
    ): ApiCallResult<String> = withContext(Dispatchers.IO) {
        val targetUrl = chatConfig.endpointUrl.trim()
        val combinedUserPrompt = buildString {
            if (attachedFiles.isNotEmpty()) {
                appendLine("### Uploaded Coding Files:")
                attachedFiles.forEach { file ->
                    val ext = file.fileName.substringAfterLast(".", "txt")
                    appendLine("File: `${file.fileName}` (${file.lineCount} lines, ${file.sizeLabel})")
                    appendLine("```$ext")
                    appendLine(file.content.take(12_000))
                    appendLine("```")
                    appendLine()
                }
            }
            append(userMessage.trim())
        }

        val messagesArray = JSONArray().apply {
            if (chatConfig.systemPrompt.isNotBlank()) {
                put(
                    JSONObject().apply {
                        put("role", "system")
                        put("content", chatConfig.systemPrompt.trim())
                    }
                )
            }
            history.takeLast(10).filter { !it.isError }.forEach { msg ->
                put(
                    JSONObject().apply {
                        put("role", if (msg.isUser) "user" else "assistant")
                        put("content", msg.text)
                    }
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", combinedUserPrompt)
                }
            )
        }

        val payloadJson = JSONObject().apply {
            if (chatConfig.modelName.isNotBlank()) {
                put("model", chatConfig.modelName.trim())
            }
            put("messages", messagesArray)
            if (chatConfig.preset == com.example.data.model.ChatPresetProvider.CUSTOM_GO) {
                put("prompt", combinedUserPrompt)
                put("message", combinedUserPrompt)
            }
        }.toString()

        val prettyRequest = prettyFormatJson(payloadJson)
        val startNanos = System.nanoTime()

        val authHeader = if (
            chatConfig.preset.isBuiltInFree &&
            chatConfig.apiKey == chatConfig.preset.defaultFreeToken
        ) {
            null
        } else {
            buildAuthHeader(chatConfig.apiKey)
        }

        try {
            val response = service.createItem(
                fullUrl = targetUrl,
                body = payloadJson.toRequestBody(jsonMediaType),
                authorization = authHeader
            )
            val latencyMs = elapsedMs(startNanos)
            val rawResponse = if (response.isSuccessful) {
                response.body()?.string().orEmpty()
            } else {
                response.errorBody()?.string().orEmpty()
            }
            val formattedResponse = prettyFormatJson(rawResponse)

            if (response.isSuccessful) {
                val replyText = parseChatReply(rawResponse)
                val log = buildLog(
                    method = HttpMethod.POST,
                    url = targetUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = true,
                    requestBody = prettyRequest,
                    responseBody = formattedResponse
                )
                ApiCallResult(
                    data = replyText,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    rawBody = formattedResponse,
                    logEntry = log
                )
            } else {
                val apiErr = extractErrorDetail(rawResponse)
                    ?: "HTTP ${response.code()} ${response.message()}".trim()
                val log = buildLog(
                    method = HttpMethod.POST,
                    url = targetUrl,
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    isSuccess = false,
                    requestBody = prettyRequest,
                    responseBody = formattedResponse,
                    errorMessage = apiErr
                )
                ApiCallResult(
                    statusCode = response.code(),
                    latencyMs = latencyMs,
                    rawBody = formattedResponse,
                    errorMessage = apiErr,
                    logEntry = log
                )
            }
        } catch (e: Exception) {
            val latencyMs = elapsedMs(startNanos)
            val err = e.localizedMessage ?: "Failed to connect to chat API"
            val log = buildLog(
                method = HttpMethod.POST,
                url = targetUrl,
                statusCode = null,
                latencyMs = latencyMs,
                isSuccess = false,
                requestBody = prettyRequest,
                errorMessage = err
            )
            ApiCallResult(latencyMs = latencyMs, errorMessage = err, logEntry = log)
        }
    }

    private fun parseChatReply(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return "Empty response from server."
        return try {
            val obj = JSONObject(trimmed)
            // 1. OpenAI / Groq / OpenRouter / Gemini compatible choices[0].message.content
            val choices = obj.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val firstChoice = choices.optJSONObject(0)
                val msgObj = firstChoice?.optJSONObject("message")
                val content = msgObj?.optString("content")?.trim()
                if (!content.isNullOrEmpty()) return content
                val textChoice = firstChoice?.optString("text")?.trim()
                if (!textChoice.isNullOrEmpty()) return textChoice
            }
            // 2. Gemini native candidates[0].content.parts[0].text
            val candidates = obj.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val parts = candidates.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                val partText = parts?.optJSONObject(0)?.optString("text")?.trim()
                if (!partText.isNullOrEmpty()) return partText
            }
            // 3. Custom Go backend common fields
            val directReply = firstNonBlank(
                obj,
                listOf("reply", "response", "content", "message", "text", "answer", "output", "name")
            )
            directReply ?: obj.toString(2)
        } catch (_: Exception) {
            trimmed
        }
    }

    private fun extractErrorDetail(rawBody: String): String? {
        val trimmed = rawBody.trim()
        if (!trimmed.startsWith("{")) return null
        return try {
            val obj = JSONObject(trimmed)
            val errObj = obj.optJSONObject("error")
            if (errObj != null) {
                val msg = errObj.optString("message").trim()
                if (msg.isNotEmpty()) return msg
            }
            firstNonBlank(obj, listOf("error", "message", "detail"))
        } catch (_: Exception) {
            null
        }
    }

    private fun buildAuthHeader(token: String): String? {
        val cleaned = token.trim()
        if (cleaned.isEmpty()) return null
        return if (cleaned.startsWith("Bearer ", ignoreCase = true)) cleaned else "Bearer $cleaned"
    }

    private fun elapsedMs(startNanos: Long): Long =
        ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)

    private fun buildLog(
        method: HttpMethod,
        url: String,
        statusCode: Int?,
        latencyMs: Long,
        isSuccess: Boolean,
        requestBody: String? = null,
        responseBody: String = "",
        errorMessage: String? = null
    ): HttpLogEntry {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
        return HttpLogEntry(
            id = logIdCounter.getAndIncrement(),
            method = method,
            url = url,
            statusCode = statusCode,
            latencyMs = latencyMs,
            isSuccess = isSuccess,
            requestBody = requestBody,
            responseBody = responseBody.take(4000),
            errorMessage = errorMessage,
            timestampLabel = formatter.format(Date())
        )
    }

    internal fun parseItems(rawBody: String): List<ApiItem> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) {
            return emptyList()
        }

        return try {
            when {
                trimmed.startsWith("[") -> parseJsonArray(JSONArray(trimmed))
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    val arrayKeys = listOf("items", "data", "results", "records", "list")
                    val nestedArray = arrayKeys.firstNotNullOfOrNull { key ->
                        obj.optJSONArray(key)
                    }
                    if (nestedArray != null) {
                        parseJsonArray(nestedArray)
                    } else if (obj.length() == 0) {
                        emptyList()
                    } else {
                        listOf(parseJsonObject(obj, 0))
                    }
                }
                else -> emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseJsonArray(array: JSONArray): List<ApiItem> {
        val items = ArrayList<ApiItem>(array.length())
        for (index in 0 until array.length()) {
            val element = array.opt(index) ?: continue
            when (element) {
                is JSONObject -> items.add(parseJsonObject(element, index))
                else -> {
                    val text = element.toString()
                    items.add(
                        ApiItem(
                            id = (index + 1).toString(),
                            name = text,
                            rawJson = text
                        )
                    )
                }
            }
        }
        return items
    }

    private fun parseJsonObject(obj: JSONObject, index: Int): ApiItem {
        val id = firstNonBlank(obj, listOf("id", "ID", "_id", "uuid", "key"))
            ?: (index + 1).toString()
        val name = firstNonBlank(
            obj,
            listOf("name", "title", "Name", "Title", "item", "label", "text")
        ) ?: "Item #$id"
        val description = firstNonBlank(
            obj,
            listOf("description", "desc", "Description", "note", "body", "details", "message")
        ).orEmpty()
        val createdAt = firstNonBlank(
            obj,
            listOf("created_at", "createdAt", "timestamp", "updated_at", "date")
        ).orEmpty()

        return ApiItem(
            id = id,
            name = name,
            description = description,
            createdAt = createdAt,
            rawJson = obj.toString(2)
        )
    }

    private fun firstNonBlank(obj: JSONObject, keys: List<String>): String? {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val value = obj.opt(key)?.toString()?.trim().orEmpty()
                if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) {
                    return value
                }
            }
        }
        return null
    }

    private fun prettyFormatJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }
}

sealed interface UrlValidationResult {
    data class Valid(val normalizedUrl: String) : UrlValidationResult
    data object InvalidFormat : UrlValidationResult
    data object CleartextNotAllowed : UrlValidationResult
}
