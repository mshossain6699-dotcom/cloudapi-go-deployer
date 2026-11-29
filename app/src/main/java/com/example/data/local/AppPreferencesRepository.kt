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
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled_v2_black")
        val PROJECTS_JSON = stringPreferencesKey("go_backend_projects_json")

        val DEPLOY_PLATFORM = stringPreferencesKey("deploy_selected_platform")
        val RENDER_TOKEN = stringPreferencesKey("deploy_render_token")
        val RENDER_SERVICE_ID = stringPreferencesKey("deploy_render_service_id")
        val FLY_TOKEN = stringPreferencesKey("deploy_fly_token")
        val FLY_APP_NAME = stringPreferencesKey("deploy_fly_app_name")
        val RAILWAY_TOKEN = stringPreferencesKey("deploy_railway_token")
        val RAILWAY_SERVICE_ID = stringPreferencesKey("deploy_railway_service_id")
        val DEPLOY_DOCKER_IMAGE = stringPreferencesKey("deploy_docker_image")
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
        prefs[Keys.DARK_THEME] ?: true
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
