package com.example.data.model

import androidx.annotation.StringRes

enum class CloudProvider(
    val displayName: String,
    val templateUrl: String,
    val domainSuffix: String
) {
    RENDER("Render", "https://your-app.onrender.com", ".onrender.com"),
    FLY_IO("Fly.io", "https://your-app.fly.dev", ".fly.dev"),
    RAILWAY("Railway", "https://your-app.up.railway.app", ".up.railway.app"),
    LOCAL("Local", "http://10.0.2.2:8080", "10.0.2.2")
}

data class ApiConfig(
    val baseUrl: String = "",
    val itemsPath: String = "/items",
    val authToken: String = "",
    val autoSyncEnabled: Boolean = false
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank()

    val normalizedBaseUrl: String
        get() = baseUrl.trim().trimEnd('/')

    val normalizedItemsPath: String
        get() {
            val cleaned = itemsPath.trim()
            if (cleaned.isEmpty()) return "/items"
            return if (cleaned.startsWith("/")) cleaned else "/$cleaned"
        }

    val fullItemsUrl: String
        get() = if (normalizedBaseUrl.isEmpty()) "" else "$normalizedBaseUrl$normalizedItemsPath"

    val isHttps: Boolean
        get() = normalizedBaseUrl.startsWith("https://", ignoreCase = true)

    val hostLabel: String
        get() = normalizedBaseUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
}

data class ApiItem(
    val id: String,
    val name: String,
    val description: String = "",
    val createdAt: String = "",
    val rawJson: String = ""
)

enum class HttpMethod {
    GET, POST, DELETE
}

data class HttpLogEntry(
    val id: Long,
    val method: HttpMethod,
    val url: String,
    val statusCode: Int?,
    val latencyMs: Long,
    val isSuccess: Boolean,
    val requestBody: String? = null,
    val responseBody: String = "",
    val errorMessage: String? = null,
    val timestampLabel: String
)

sealed interface ConnectionStatus {
    data object NotConfigured : ConnectionStatus
    data object Checking : ConnectionStatus
    data class Connected(
        val statusCode: Int,
        val latencyMs: Long,
        val isHttps: Boolean,
        val itemCount: Int
    ) : ConnectionStatus

    data class Error(
        val message: String,
        val statusCode: Int? = null,
        val latencyMs: Long = 0L
    ) : ConnectionStatus
}

sealed interface ItemsUiState {
    data object NotConfigured : ItemsUiState
    data object Loading : ItemsUiState
    data class Success(
        val items: List<ApiItem>,
        val lastUpdatedLabel: String
    ) : ItemsUiState

    data class Error(
        val message: String,
        val statusCode: Int? = null
    ) : ItemsUiState
}

data class ProbeResult(
    val isSuccess: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val isHttps: Boolean,
    val formattedBody: String,
    val itemCount: Int?,
    val errorMessage: String? = null
)

data class DeployStep(
    val id: String,
    val code: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val commandHint: String,
    val badge: String
)

enum class ContainerStatus(val stageIndex: Int, val shortLabel: String) {
    SOURCE(0, "Source"),
    DOCKERFILE(1, "Dockerfile"),
    BUILDING(2, "Building"),
    IMAGE_BUILT(3, "Image Built"),
    DEPLOYED(4, "Deployed"),
    FAILED(5, "Failed");

    val isContainerized: Boolean
        get() = this == IMAGE_BUILT || this == DEPLOYED

    companion object {
        val pipelineStages: List<ContainerStatus> = listOf(
            SOURCE,
            DOCKERFILE,
            BUILDING,
            IMAGE_BUILT,
            DEPLOYED,
            FAILED
        )

        fun fromNameOrDefault(raw: String?): ContainerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SOURCE
    }
}

enum class ProjectVisualStatus(val label: String) {
    DEPLOYED("Deployed"),
    BUILDING("Building"),
    FAILED("Failed"),
    READY("Image Ready"),
    PENDING("Pending")
}

enum class ProjectFilter {
    ALL,
    DEPLOYED,
    BUILDING,
    FAILED,
    CONTAINERIZED,
    NEEDS_DOCKER
}

data class GoBackendProject(
    val id: String,
    val name: String,
    val goVersion: String = "1.23",
    val dockerImage: String = "",
    val provider: CloudProvider = CloudProvider.RENDER,
    val baseUrl: String = "",
    val itemsPath: String = "/items",
    val containerStatus: ContainerStatus = ContainerStatus.SOURCE,
    val lastPingSuccess: Boolean? = null,
    val lastPingStatusCode: Int? = null,
    val lastPingLatencyMs: Long? = null,
    val updatedAt: String = ""
) {
    val hostLabel: String
        get() = baseUrl.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')

    val visualStatus: ProjectVisualStatus
        get() = when {
            containerStatus == ContainerStatus.FAILED || lastPingSuccess == false ->
                ProjectVisualStatus.FAILED
            containerStatus == ContainerStatus.DEPLOYED ->
                ProjectVisualStatus.DEPLOYED
            containerStatus == ContainerStatus.BUILDING || containerStatus == ContainerStatus.DOCKERFILE ->
                ProjectVisualStatus.BUILDING
            containerStatus == ContainerStatus.IMAGE_BUILT ->
                ProjectVisualStatus.READY
            else ->
                ProjectVisualStatus.PENDING
        }
}

enum class DeployPlatform(
    val displayName: String,
    val apiHostLabel: String,
    val targetLabel: String,
    val targetPlaceholder: String,
    val tokenPlaceholder: String
) {
    RENDER(
        displayName = "Render",
        apiHostLabel = "api.render.com/v1",
        targetLabel = "Service ID (srv-...)",
        targetPlaceholder = "srv-c123456789abcdef",
        tokenPlaceholder = "rnd_xxxxxxxxxxxxxxxxxxxx"
    ),
    FLY_IO(
        displayName = "Fly.io",
        apiHostLabel = "api.machines.dev/v1",
        targetLabel = "Fly App Name",
        targetPlaceholder = "my-go-items-api",
        tokenPlaceholder = "FlyV1 fm2_xxxxxxxxxxxxxxxx"
    ),
    RAILWAY(
        displayName = "Railway",
        apiHostLabel = "backboard.railway.com/graphql/v2",
        targetLabel = "Service ID or Hook URL",
        targetPlaceholder = "service-uuid or https://backboard.railway.com/deploy/...",
        tokenPlaceholder = "rw_xxxxxxxxxxxxxxxxxxxx"
    )
}

data class CloudDeploymentConfig(
    val selectedPlatform: DeployPlatform = DeployPlatform.RENDER,
    val renderApiToken: String = "",
    val renderServiceId: String = "",
    val flyApiToken: String = "",
    val flyAppName: String = "",
    val railwayApiToken: String = "",
    val railwayServiceId: String = "",
    val dockerImage: String = "ghcr.io/user/go-items-api:latest"
) {
    fun tokenFor(platform: DeployPlatform): String = when (platform) {
        DeployPlatform.RENDER -> renderApiToken
        DeployPlatform.FLY_IO -> flyApiToken
        DeployPlatform.RAILWAY -> railwayApiToken
    }

    fun targetFor(platform: DeployPlatform): String = when (platform) {
        DeployPlatform.RENDER -> renderServiceId
        DeployPlatform.FLY_IO -> flyAppName
        DeployPlatform.RAILWAY -> railwayServiceId
    }
}

data class DeployExecutionResult(
    val platform: DeployPlatform,
    val isSuccess: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val endpointUrl: String,
    val responseSummary: String,
    val timestampLabel: String
)
