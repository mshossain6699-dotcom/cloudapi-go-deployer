package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ApiConfig
import com.example.data.model.ChatPresetProvider
import com.example.data.model.ChatProviderConfig
import com.example.data.model.CloudDeploymentConfig
import com.example.data.model.CloudProvider
import com.example.data.model.ContainerStatus
import com.example.data.model.DeployPlatform
import com.example.data.model.GoBackendProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cloud_api_prefs"
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("api_base_url")
        val ITEMS_PATH = stringPreferencesKey("api_items_path")
        val AUTH_TOKEN = stringPreferencesKey("api_auth_token")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_enabled")
        val COMPLETED_STEPS = stringSetPreferencesKey("deploy_completed_steps")
        val DARK_THEME = booleanPreferencesKey("dark_theme_emerald_v3")
        val PROJECTS_JSON = stringPreferencesKey("go_backend_projects_json")

        val DEPLOY_PLATFORM = stringPreferencesKey("deploy_selected_platform")
        val RENDER_TOKEN = stringPreferencesKey("deploy_render_token")
        val RENDER_SERVICE_ID = stringPreferencesKey("deploy_render_service_id")
        val FLY_TOKEN = stringPreferencesKey("deploy_fly_token")
        val FLY_APP_NAME = stringPreferencesKey("deploy_fly_app_name")
        val RAILWAY_TOKEN = stringPreferencesKey("deploy_railway_token")
        val RAILWAY_SERVICE_ID = stringPreferencesKey("deploy_railway_service_id")
        val DEPLOY_DOCKER_IMAGE = stringPreferencesKey("deploy_docker_image")

        val CHAT_PRESET = stringPreferencesKey("chat_preset_provider_v2")
        val CHAT_ENDPOINT = stringPreferencesKey("chat_endpoint_url_v2")
        val CHAT_API_KEY = stringPreferencesKey("chat_api_key_v2")
        val CHAT_MODEL = stringPreferencesKey("chat_model_name_v2")
        val CHAT_CUSTOM_PROVIDER_NAME = stringPreferencesKey("chat_custom_provider_name_v1")
        val CHAT_SYSTEM_PROMPT = stringPreferencesKey("chat_system_prompt_v2")
        val PROVIDER_KEYS_JSON = stringPreferencesKey("chat_provider_keys_json_v1")
        val CUSTOM_AI_PROVIDERS_JSON = stringPreferencesKey("custom_ai_providers_json_v1")
        val CHAT_SESSIONS_JSON = stringPreferencesKey("chat_history_sessions_json_v1")
    }

    private val safeData: Flow<Preferences> = context.appDataStore.data.catch { cause ->
        if (cause is IOException) {
            emit(emptyPreferences())
        } else {
            throw cause
        }
    }

    val apiConfigFlow: Flow<ApiConfig> = safeData.map { prefs ->
        ApiConfig(
            baseUrl = prefs[Keys.BASE_URL].orEmpty(),
            itemsPath = prefs[Keys.ITEMS_PATH] ?: "/items",
            authToken = prefs[Keys.AUTH_TOKEN].orEmpty(),
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: false
        )
    }

    val completedStepsFlow: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.COMPLETED_STEPS] ?: emptySet()
    }

    val darkThemeFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.DARK_THEME] ?: false
    }

    val projectsFlow: Flow<List<GoBackendProject>> = safeData.map { prefs ->
        decodeProjects(prefs[Keys.PROJECTS_JSON].orEmpty())
    }

    val deploymentConfigFlow: Flow<CloudDeploymentConfig> = safeData.map { prefs ->
        val rawPlatform = prefs[Keys.DEPLOY_PLATFORM]
        val platform = DeployPlatform.entries.firstOrNull {
            it.name.equals(rawPlatform, ignoreCase = true)
        } ?: DeployPlatform.RENDER

        CloudDeploymentConfig(
            selectedPlatform = platform,
            renderApiToken = prefs[Keys.RENDER_TOKEN].orEmpty(),
            renderServiceId = prefs[Keys.RENDER_SERVICE_ID].orEmpty(),
            flyApiToken = prefs[Keys.FLY_TOKEN].orEmpty(),
            flyAppName = prefs[Keys.FLY_APP_NAME].orEmpty(),
            railwayApiToken = prefs[Keys.RAILWAY_TOKEN].orEmpty(),
            railwayServiceId = prefs[Keys.RAILWAY_SERVICE_ID].orEmpty(),
            dockerImage = prefs[Keys.DEPLOY_DOCKER_IMAGE] ?: "ghcr.io/user/go-items-api:latest"
        )
    }

    val providerKeysFlow: Flow<Map<String, String>> = safeData.map { prefs ->
        decodeProviderKeys(prefs[Keys.PROVIDER_KEYS_JSON].orEmpty())
    }

    val customAiProvidersFlow: Flow<List<com.example.data.model.CustomAiProviderEntry>> = safeData.map { prefs ->
        decodeCustomAiProviders(prefs[Keys.CUSTOM_AI_PROVIDERS_JSON].orEmpty())
    }

    val chatSessionsFlow: Flow<List<com.example.data.model.ChatSession>> = safeData.map { prefs ->
        decodeChatSessions(prefs[Keys.CHAT_SESSIONS_JSON].orEmpty())
    }

    val chatConfigFlow: Flow<ChatProviderConfig> = safeData.map { prefs ->
        val rawPreset = prefs[Keys.CHAT_PRESET]
        val preset = ChatPresetProvider.entries.firstOrNull {
            it.name.equals(rawPreset, ignoreCase = true)
        } ?: ChatPresetProvider.FREE_INSTANT

        val providerKeys = decodeProviderKeys(prefs[Keys.PROVIDER_KEYS_JSON].orEmpty())
        val savedKey = prefs[Keys.CHAT_API_KEY].orEmpty()
            .ifBlank { providerKeys[preset.name].orEmpty() }
        val effectiveKey = if (savedKey.isBlank() && preset.isBuiltInFree) {
            preset.defaultFreeToken
        } else {
            savedKey
        }

        ChatProviderConfig(
            preset = preset,
            endpointUrl = prefs[Keys.CHAT_ENDPOINT] ?: preset.defaultUrl,
            apiKey = effectiveKey,
            modelName = prefs[Keys.CHAT_MODEL] ?: preset.defaultModel,
            customProviderName = prefs[Keys.CHAT_CUSTOM_PROVIDER_NAME].orEmpty(),
            systemPrompt = prefs[Keys.CHAT_SYSTEM_PROMPT]
                ?: "You are an expert Full-Stack Web Builder and Coding Assistant. When asked to build a web app or UI, output a complete, self-contained HTML5 document with embedded CSS and JavaScript inside an ```html code block so the user can preview it live. When analyzing uploaded code files, provide clear explanations and production-ready code."
        )
    }

    suspend fun saveApiConfig(baseUrl: String, itemsPath: String, authToken: String) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = baseUrl.trim().trimEnd('/')
            val normalizedPath = itemsPath.trim().let {
                when {
                    it.isEmpty() -> "/items"
                    it.startsWith("/") -> it
                    else -> "/$it"
                }
            }
            prefs[Keys.ITEMS_PATH] = normalizedPath
            prefs[Keys.AUTH_TOKEN] = authToken.trim()
        }
    }

    suspend fun saveDeploymentConfig(
        platform: DeployPlatform,
        apiToken: String,
        targetId: String,
        dockerImage: String
    ) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.DEPLOY_PLATFORM] = platform.name
            prefs[Keys.DEPLOY_DOCKER_IMAGE] = dockerImage.trim().ifBlank {
                "ghcr.io/user/go-items-api:latest"
            }
            when (platform) {
                DeployPlatform.RENDER -> {
                    prefs[Keys.RENDER_TOKEN] = apiToken.trim()
                    prefs[Keys.RENDER_SERVICE_ID] = targetId.trim()
                }
                DeployPlatform.FLY_IO -> {
                    prefs[Keys.FLY_TOKEN] = apiToken.trim()
                    prefs[Keys.FLY_APP_NAME] = targetId.trim()
                }
                DeployPlatform.RAILWAY -> {
                    prefs[Keys.RAILWAY_TOKEN] = apiToken.trim()
                    prefs[Keys.RAILWAY_SERVICE_ID] = targetId.trim()
                }
            }
        }
    }

    suspend fun setSelectedDeployPlatform(platform: DeployPlatform) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.DEPLOY_PLATFORM] = platform.name
        }
    }

    suspend fun savePlatformApiKey(platform: DeployPlatform, apiToken: String) {
        context.appDataStore.edit { prefs ->
            val cleaned = apiToken.trim()
            when (platform) {
                DeployPlatform.RENDER -> prefs[Keys.RENDER_TOKEN] = cleaned
                DeployPlatform.FLY_IO -> prefs[Keys.FLY_TOKEN] = cleaned
                DeployPlatform.RAILWAY -> prefs[Keys.RAILWAY_TOKEN] = cleaned
            }
        }
    }

    suspend fun clearPlatformApiKey(platform: DeployPlatform) {
        savePlatformApiKey(platform, "")
    }

    suspend fun saveChatConfig(
        preset: ChatPresetProvider,
        endpointUrl: String,
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        customProviderName: String = ""
    ) {
        context.appDataStore.edit { prefs ->
            val cleanedKey = apiKey.trim()
            prefs[Keys.CHAT_PRESET] = preset.name
            prefs[Keys.CHAT_ENDPOINT] = endpointUrl.trim().ifBlank { preset.defaultUrl }
            prefs[Keys.CHAT_API_KEY] = cleanedKey
            prefs[Keys.CHAT_MODEL] = modelName.trim().ifBlank { preset.defaultModel }
            prefs[Keys.CHAT_CUSTOM_PROVIDER_NAME] = customProviderName.trim()
            prefs[Keys.CHAT_SYSTEM_PROMPT] = systemPrompt.trim()

            if (cleanedKey.isNotEmpty() && !preset.isBuiltInFree) {
                val map = decodeProviderKeys(prefs[Keys.PROVIDER_KEYS_JSON].orEmpty()).toMutableMap()
                map[preset.name] = cleanedKey
                val obj = JSONObject()
                map.forEach { (k, v) -> obj.put(k, v) }
                prefs[Keys.PROVIDER_KEYS_JSON] = obj.toString()
            }
        }
    }

    suspend fun saveCustomAiProviders(providers: List<com.example.data.model.CustomAiProviderEntry>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_AI_PROVIDERS_JSON] = encodeCustomAiProviders(providers)
        }
    }

    suspend fun saveChatSessions(sessions: List<com.example.data.model.ChatSession>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.CHAT_SESSIONS_JSON] = encodeChatSessions(sessions.take(30))
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.AUTO_SYNC] = enabled
        }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun toggleDeployStep(stepId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_STEPS] ?: emptySet()
            prefs[Keys.COMPLETED_STEPS] = if (stepId in current) {
                current - stepId
            } else {
                current + stepId
            }
        }
    }

    suspend fun saveProjects(projects: List<GoBackendProject>) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.PROJECTS_JSON] = encodeProjects(projects)
        }
    }

    private fun decodeProviderKeys(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k).trim()
                if (v.isNotEmpty()) {
                    map[k] = v
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeCustomAiProviders(
        providers: List<com.example.data.model.CustomAiProviderEntry>
    ): String {
        val arr = JSONArray()
        providers.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("providerName", entry.providerName)
                    put("modelId", entry.modelId)
                    put("endpointUrl", entry.endpointUrl)
                    put("apiToken", entry.apiToken)
                    put("isFreeToken", entry.isFreeToken)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCustomAiProviders(
        raw: String
    ): List<com.example.data.model.CustomAiProviderEntry> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<com.example.data.model.CustomAiProviderEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("providerName").trim()
                val model = obj.optString("modelId").trim()
                val url = obj.optString("endpointUrl").trim()
                if (id.isNotEmpty() && name.isNotEmpty() && url.isNotEmpty()) {
                    list.add(
                        com.example.data.model.CustomAiProviderEntry(
                            id = id,
                            providerName = name,
                            modelId = model.ifBlank { "openai" },
                            endpointUrl = url,
                            apiToken = obj.optString("apiToken").trim(),
                            isFreeToken = obj.optBoolean("isFreeToken", true)
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeChatSessions(sessions: List<com.example.data.model.ChatSession>): String {
        val arr = JSONArray()
        sessions.forEach { session ->
            val msgArray = JSONArray()
            session.messages.takeLast(40).forEach { msg ->
                val filesArr = JSONArray()
                msg.attachedFiles.forEach { file ->
                    filesArr.put(
                        JSONObject().apply {
                            put("id", file.id)
                            put("fileName", file.fileName)
                            put("content", file.content.take(4000))
                            put("lineCount", file.lineCount)
                            put("sizeLabel", file.sizeLabel)
                        }
                    )
                }
                msgArray.put(
                    JSONObject().apply {
                        put("id", msg.id)
                        put("isUser", msg.isUser)
                        put("text", msg.text)
                        put("timestampLabel", msg.timestampLabel)
                        msg.latencyMs?.let { put("latencyMs", it) }
                        put("isError", msg.isError)
                        put("modelBadge", msg.modelBadge)
                        put("attachedFiles", filesArr)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", session.id)
                    put("title", session.title)
                    put("providerName", session.providerName)
                    put("modelName", session.modelName)
                    put("updatedAtLabel", session.updatedAtLabel)
                    put("messages", msgArray)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeChatSessions(raw: String): List<com.example.data.model.ChatSession> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<com.example.data.model.ChatSession>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                val messages = ArrayList<com.example.data.model.ChatMessage>(msgArr.length())
                for (j in 0 until msgArr.length()) {
                    val mObj = msgArr.optJSONObject(j) ?: continue
                    val fArr = mObj.optJSONArray("attachedFiles") ?: JSONArray()
                    val files = ArrayList<com.example.data.model.UploadedCodeFile>(fArr.length())
                    for (k in 0 until fArr.length()) {
                        val fObj = fArr.optJSONObject(k) ?: continue
                        files.add(
                            com.example.data.model.UploadedCodeFile(
                                id = fObj.optString("id"),
                                fileName = fObj.optString("fileName"),
                                content = fObj.optString("content"),
                                lineCount = fObj.optInt("lineCount", 1),
                                sizeLabel = fObj.optString("sizeLabel")
                            )
                        )
                    }
                    messages.add(
                        com.example.data.model.ChatMessage(
                            id = mObj.optString("id"),
                            isUser = mObj.optBoolean("isUser"),
                            text = mObj.optString("text"),
                            timestampLabel = mObj.optString("timestampLabel"),
                            latencyMs = if (mObj.has("latencyMs")) mObj.optLong("latencyMs") else null,
                            isError = mObj.optBoolean("isError", false),
                            modelBadge = mObj.optString("modelBadge"),
                            attachedFiles = files
                        )
                    )
                }
                list.add(
                    com.example.data.model.ChatSession(
                        id = obj.optString("id"),
                        title = obj.optString("title", "New Chat"),
                        providerName = obj.optString("providerName", "Free AI"),
                        modelName = obj.optString("modelName", "GPT-4o Mini"),
                        updatedAtLabel = obj.optString("updatedAtLabel"),
                        messages = messages
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeProjects(projects: List<GoBackendProject>): String {
        val array = JSONArray()
        projects.forEach { project ->
            val obj = JSONObject().apply {
                put("id", project.id)
                put("name", project.name)
                put("goVersion", project.goVersion)
                put("dockerImage", project.dockerImage)
                put("provider", project.provider.name)
                put("baseUrl", project.baseUrl)
                put("itemsPath", project.itemsPath)
                put("containerStatus", project.containerStatus.name)
                project.lastPingSuccess?.let { put("lastPingSuccess", it) }
                project.lastPingStatusCode?.let { put("lastPingStatusCode", it) }
                project.lastPingLatencyMs?.let { put("lastPingLatencyMs", it) }
                put("updatedAt", project.updatedAt)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeProjects(raw: String): List<GoBackendProject> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<GoBackendProject>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val providerName = obj.optString("provider", CloudProvider.RENDER.name)
                val provider = CloudProvider.entries.firstOrNull {
                    it.name.equals(providerName, ignoreCase = true)
                } ?: CloudProvider.RENDER

                result.add(
                    GoBackendProject(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        goVersion = obj.optString("goVersion", "1.23"),
                        dockerImage = obj.optString("dockerImage", ""),
                        provider = provider,
                        baseUrl = obj.optString("baseUrl", ""),
                        itemsPath = obj.optString("itemsPath", "/items"),
                        containerStatus = ContainerStatus.fromNameOrDefault(
                            obj.optString("containerStatus")
                        ),
                        lastPingSuccess = if (obj.has("lastPingSuccess")) obj.optBoolean("lastPingSuccess") else null,
                        lastPingStatusCode = if (obj.has("lastPingStatusCode")) obj.optInt("lastPingStatusCode") else null,
                        lastPingLatencyMs = if (obj.has("lastPingLatencyMs")) obj.optLong("lastPingLatencyMs") else null,
                        updatedAt = obj.optString("updatedAt", "")
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
