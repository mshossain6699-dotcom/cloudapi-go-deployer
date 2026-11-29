package com.example.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AppPreferencesRepository
import com.example.data.model.ApiConfig
import com.example.data.model.ApiItem
import com.example.data.model.CloudDeploymentConfig
import com.example.data.model.CloudProvider
import com.example.data.model.ConnectionStatus
import com.example.data.model.ContainerStatus
import com.example.data.model.DeployExecutionResult
import com.example.data.model.DeployPlatform
import com.example.data.model.GoBackendProject
import com.example.data.model.HttpLogEntry
import com.example.data.model.ItemsUiState
import com.example.data.model.ProbeResult
import com.example.data.model.ProjectFilter
import com.example.data.remote.CloudApiRepository
import com.example.data.remote.UrlValidationResult
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UiFeedback(
    @StringRes val messageRes: Int? = null,
    val formatArg: String? = null,
    val rawMessage: String? = null
)

data class CloudApiUiState(
    val config: ApiConfig = ApiConfig(),
    val itemsState: ItemsUiState = ItemsUiState.NotConfigured,
    val connectionStatus: ConnectionStatus = ConnectionStatus.NotConfigured,
    val httpLogs: List<HttpLogEntry> = emptyList(),
    val completedDeploySteps: Set<String> = emptySet(),
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val isProbing: Boolean = false,
    val probeResult: ProbeResult? = null,
    val urlInputErrorRes: Int? = null,
    val feedback: UiFeedback? = null,
    val isDarkTheme: Boolean = false,
    val projects: List<GoBackendProject> = emptyList(),
    val projectFilter: ProjectFilter = ProjectFilter.ALL,
    val pingingProjectId: String? = null,
    val deploymentConfig: CloudDeploymentConfig = CloudDeploymentConfig(),
    val isDeploying: Boolean = false,
    val deployResult: DeployExecutionResult? = null
)

class CloudApiViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = AppPreferencesRepository(application.applicationContext)
    private val apiRepository = CloudApiRepository()

    private val _uiState = MutableStateFlow(CloudApiUiState())
    val uiState: StateFlow<CloudApiUiState> = _uiState.asStateFlow()

    private var autoSyncJob: Job? = null
    private var lastLoadedUrl: String? = null

    init {
        observePreferences()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.apiConfigFlow.collect { config ->
                _uiState.update { current ->
                    current.copy(
                        config = config,
                        itemsState = if (!config.isConfigured) {
                            ItemsUiState.NotConfigured
                        } else {
                            current.itemsState
                        },
                        connectionStatus = if (!config.isConfigured) {
                            ConnectionStatus.NotConfigured
                        } else {
                            current.connectionStatus
                        }
                    )
                }

                if (config.isConfigured) {
                    val endpointKey = "${config.fullItemsUrl}|${config.authToken}"
                    if (lastLoadedUrl != endpointKey) {
                        lastLoadedUrl = endpointKey
                        refreshItems(isPullToRefresh = false)
                    }
                    manageAutoSync(config.autoSyncEnabled)
                } else {
                    lastLoadedUrl = null
                    manageAutoSync(false)
                }
            }
        }

        viewModelScope.launch {
            preferencesRepository.completedStepsFlow.collect { steps ->
                _uiState.update { it.copy(completedDeploySteps = steps) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.darkThemeFlow.collect { dark ->
                _uiState.update { it.copy(isDarkTheme = dark) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.projectsFlow.collect { projects ->
                _uiState.update { it.copy(projects = projects) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.deploymentConfigFlow.collect { deployCfg ->
                _uiState.update { it.copy(deploymentConfig = deployCfg) }
            }
        }
    }

    private fun manageAutoSync(enabled: Boolean) {
        autoSyncJob?.cancel()
        if (!enabled) return
        autoSyncJob = viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                val cfg = _uiState.value.config
                if (cfg.isConfigured && !_uiState.value.isMutating) {
                    refreshItems(isPullToRefresh = false, silent = true)
                }
            }
        }
    }

    fun clearUrlInputError() {
        _uiState.update { it.copy(urlInputErrorRes = null) }
    }

    fun saveApiConfig(
        baseUrl: String,
        itemsPath: String = "/items",
        authToken: String = ""
    ): Boolean {
        return when (val validation = apiRepository.validateUrl(baseUrl)) {
            is UrlValidationResult.InvalidFormat -> {
                _uiState.update { it.copy(urlInputErrorRes = R.string.err_invalid_url) }
                false
            }
            is UrlValidationResult.CleartextNotAllowed -> {
                _uiState.update { it.copy(urlInputErrorRes = R.string.err_cleartext_blocked) }
                false
            }
            is UrlValidationResult.Valid -> {
                _uiState.update { it.copy(urlInputErrorRes = null) }
                viewModelScope.launch {
                    preferencesRepository.saveApiConfig(
                        baseUrl = validation.normalizedUrl,
                        itemsPath = itemsPath,
                        authToken = authToken
                    )
                    _uiState.update {
                        it.copy(feedback = UiFeedback(messageRes = R.string.msg_config_saved))
                    }
                }
                true
            }
        }
    }

    fun testEndpoint(baseUrl: String, itemsPath: String, authToken: String) {
        val validation = apiRepository.validateUrl(baseUrl)
        when (validation) {
            is UrlValidationResult.InvalidFormat -> {
                _uiState.update { it.copy(urlInputErrorRes = R.string.err_invalid_url) }
                return
            }
            is UrlValidationResult.CleartextNotAllowed -> {
                _uiState.update { it.copy(urlInputErrorRes = R.string.err_cleartext_blocked) }
                return
            }
            is UrlValidationResult.Valid -> {
                _uiState.update {
                    it.copy(
                        urlInputErrorRes = null,
                        isProbing = true,
                        connectionStatus = ConnectionStatus.Checking
                    )
                }
                val testConfig = ApiConfig(
                    baseUrl = validation.normalizedUrl,
                    itemsPath = itemsPath.ifBlank { "/items" },
                    authToken = authToken
                )
                viewModelScope.launch {
                    val (probe, logEntry) = apiRepository.probeConnection(testConfig)
                    _uiState.update { current ->
                        current.copy(
                            isProbing = false,
                            probeResult = probe,
                            httpLogs = (listOf(logEntry) + current.httpLogs).take(40),
                            connectionStatus = if (probe.isSuccess) {
                                ConnectionStatus.Connected(
                                    statusCode = probe.statusCode ?: 200,
                                    latencyMs = probe.latencyMs,
                                    isHttps = probe.isHttps,
                                    itemCount = probe.itemCount ?: 0
                                )
                            } else {
                                ConnectionStatus.Error(
                                    message = probe.errorMessage.orEmpty(),
                                    statusCode = probe.statusCode,
                                    latencyMs = probe.latencyMs
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    fun refreshItems(isPullToRefresh: Boolean = false, silent: Boolean = false) {
        val config = _uiState.value.config
        if (!config.isConfigured) {
            _uiState.update {
                it.copy(
                    itemsState = ItemsUiState.NotConfigured,
                    connectionStatus = ConnectionStatus.NotConfigured
                )
            }
            return
        }

        viewModelScope.launch {
            if (!silent) {
                _uiState.update { current ->
                    current.copy(
                        isRefreshing = isPullToRefresh,
                        itemsState = if (!isPullToRefresh && current.itemsState !is ItemsUiState.Success) {
                            ItemsUiState.Loading
                        } else {
                            current.itemsState
                        },
                        connectionStatus = ConnectionStatus.Checking
                    )
                }
            }

            val result = apiRepository.fetchItems(config)
            val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

            _uiState.update { current ->
                val updatedLogs = (listOf(result.logEntry) + current.httpLogs).take(40)
                if (result.isSuccess) {
                    val items = result.data.orEmpty()
                    current.copy(
                        isRefreshing = false,
                        httpLogs = updatedLogs,
                        itemsState = ItemsUiState.Success(
                            items = items,
                            lastUpdatedLabel = timeLabel
                        ),
                        connectionStatus = ConnectionStatus.Connected(
                            statusCode = result.statusCode ?: 200,
                            latencyMs = result.latencyMs,
                            isHttps = config.isHttps,
                            itemCount = items.size
                        )
                    )
                } else {
                    current.copy(
                        isRefreshing = false,
                        httpLogs = updatedLogs,
                        itemsState = if (silent && current.itemsState is ItemsUiState.Success) {
                            current.itemsState
                        } else {
                            ItemsUiState.Error(
                                message = result.errorMessage.orEmpty(),
                                statusCode = result.statusCode
                            )
                        },
                        connectionStatus = ConnectionStatus.Error(
                            message = result.errorMessage.orEmpty(),
                            statusCode = result.statusCode,
                            latencyMs = result.latencyMs
                        )
                    )
                }
            }
        }
    }

    fun createItem(name: String, description: String, onSuccess: () -> Unit) {
        val config = _uiState.value.config
        if (!config.isConfigured) return
        if (name.isBlank()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_empty_item_name))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = apiRepository.createItem(config, name, description)
            _uiState.update { current ->
                current.copy(
                    isMutating = false,
                    httpLogs = (listOf(result.logEntry) + current.httpLogs).take(40),
                    feedback = if (result.isSuccess) {
                        UiFeedback(messageRes = R.string.msg_item_created)
                    } else {
                        UiFeedback(rawMessage = result.errorMessage)
                    }
                )
            }
            if (result.isSuccess) {
                onSuccess()
                refreshItems(isPullToRefresh = false, silent = true)
            }
        }
    }

    fun deleteItem(item: ApiItem) {
        val config = _uiState.value.config
        if (!config.isConfigured) return

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = apiRepository.deleteItem(config, item.id)
            _uiState.update { current ->
                current.copy(
                    isMutating = false,
                    httpLogs = (listOf(result.logEntry) + current.httpLogs).take(40),
                    feedback = if (result.isSuccess) {
                        UiFeedback(messageRes = R.string.msg_item_deleted)
                    } else {
                        UiFeedback(rawMessage = result.errorMessage)
                    }
                )
            }
            if (result.isSuccess) {
                refreshItems(isPullToRefresh = false, silent = true)
            }
        }
    }

    fun toggleAutoSync() {
        val next = !_uiState.value.config.autoSyncEnabled
        viewModelScope.launch {
            preferencesRepository.setAutoSyncEnabled(next)
        }
    }

    fun toggleDarkTheme() {
        val next = !_uiState.value.isDarkTheme
        viewModelScope.launch {
            preferencesRepository.setDarkThemeEnabled(next)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleDeployStep(stepId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleDeployStep(stepId)
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(httpLogs = emptyList()) }
    }

    fun setProjectFilter(filter: ProjectFilter) {
        _uiState.update { it.copy(projectFilter = filter) }
    }

    fun saveProject(
        existingId: String?,
        name: String,
        goVersion: String,
        dockerImage: String,
        provider: CloudProvider,
        baseUrl: String,
        itemsPath: String,
        containerStatus: ContainerStatus
    ): Boolean {
        val cleanedName = name.trim()
        if (cleanedName.isEmpty()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_project_name_required))
            }
            return false
        }

        val cleanedUrl = baseUrl.trim().trimEnd('/')
        if (cleanedUrl.isNotEmpty()) {
            when (apiRepository.validateUrl(cleanedUrl)) {
                is UrlValidationResult.InvalidFormat -> {
                    _uiState.update {
                        it.copy(feedback = UiFeedback(messageRes = R.string.err_invalid_url))
                    }
                    return false
                }
                is UrlValidationResult.CleartextNotAllowed -> {
                    _uiState.update {
                        it.copy(feedback = UiFeedback(messageRes = R.string.err_cleartext_blocked))
                    }
                    return false
                }
                is UrlValidationResult.Valid -> Unit
            }
        }

        val cleanedPath = itemsPath.trim().let {
            when {
                it.isEmpty() -> "/items"
                it.startsWith("/") -> it
                else -> "/$it"
            }
        }
        val nowLabel = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())

        viewModelScope.launch {
            val currentList = _uiState.value.projects
            val updatedList = if (existingId != null) {
                currentList.map { project ->
                    if (project.id == existingId) {
                        project.copy(
                            name = cleanedName,
                            goVersion = goVersion.trim().ifBlank { "1.23" },
                            dockerImage = dockerImage.trim(),
                            provider = provider,
                            baseUrl = cleanedUrl,
                            itemsPath = cleanedPath,
                            containerStatus = containerStatus,
                            updatedAt = nowLabel
                        )
                    } else {
                        project
                    }
                }
            } else {
                val created = GoBackendProject(
                    id = UUID.randomUUID().toString(),
                    name = cleanedName,
                    goVersion = goVersion.trim().ifBlank { "1.23" },
                    dockerImage = dockerImage.trim(),
                    provider = provider,
                    baseUrl = cleanedUrl,
                    itemsPath = cleanedPath,
                    containerStatus = containerStatus,
                    updatedAt = nowLabel
                )
                listOf(created) + currentList
            }
            preferencesRepository.saveProjects(updatedList)
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.msg_project_saved))
            }
        }
        return true
    }

    fun updateProjectContainerStatus(projectId: String, newStatus: ContainerStatus) {
        val nowLabel = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        viewModelScope.launch {
            val updated = _uiState.value.projects.map { project ->
                if (project.id == projectId) {
                    project.copy(containerStatus = newStatus, updatedAt = nowLabel)
                } else {
                    project
                }
            }
            preferencesRepository.saveProjects(updated)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.projects.filterNot { it.id == projectId }
            preferencesRepository.saveProjects(updated)
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.msg_project_deleted))
            }
        }
    }

    fun pingProject(project: GoBackendProject) {
        if (project.baseUrl.isBlank()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_invalid_url))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(pingingProjectId = project.id) }
            val probeConfig = ApiConfig(
                baseUrl = project.baseUrl,
                itemsPath = project.itemsPath.ifBlank { "/items" },
                authToken = _uiState.value.config.authToken
            )
            val (probe, logEntry) = apiRepository.probeConnection(probeConfig)
            val nowLabel = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())

            val updatedProjects = _uiState.value.projects.map { item ->
                if (item.id == project.id) {
                    item.copy(
                        lastPingSuccess = probe.isSuccess,
                        lastPingStatusCode = probe.statusCode,
                        lastPingLatencyMs = probe.latencyMs,
                        containerStatus = when {
                            probe.isSuccess -> ContainerStatus.DEPLOYED
                            else -> ContainerStatus.FAILED
                        },
                        updatedAt = nowLabel
                    )
                } else {
                    item
                }
            }
            preferencesRepository.saveProjects(updatedProjects)
            _uiState.update { current ->
                current.copy(
                    pingingProjectId = null,
                    httpLogs = (listOf(logEntry) + current.httpLogs).take(40)
                )
            }
        }
    }

    fun activateProject(project: GoBackendProject, onActivated: () -> Unit) {
        if (project.baseUrl.isBlank()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_invalid_url))
            }
            return
        }
        val ok = saveApiConfig(
            baseUrl = project.baseUrl,
            itemsPath = project.itemsPath,
            authToken = _uiState.value.config.authToken
        )
        if (ok) {
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        messageRes = R.string.msg_project_activated,
                        formatArg = project.name
                    )
                )
            }
            onActivated()
        }
    }

    fun selectDeployPlatform(platform: DeployPlatform) {
        viewModelScope.launch {
            preferencesRepository.setSelectedDeployPlatform(platform)
        }
    }

    fun saveDeploymentCredentials(
        platform: DeployPlatform,
        apiToken: String,
        targetId: String,
        dockerImage: String
    ) {
        viewModelScope.launch {
            preferencesRepository.saveDeploymentConfig(
                platform = platform,
                apiToken = apiToken,
                targetId = targetId,
                dockerImage = dockerImage
            )
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        messageRes = R.string.msg_deploy_config_saved,
                        formatArg = platform.displayName
                    )
                )
            }
        }
    }

    fun initiateCloudDeployment(
        platform: DeployPlatform,
        apiToken: String,
        targetId: String,
        dockerImage: String
    ) {
        if (apiToken.isBlank()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_deploy_token_required))
            }
            return
        }
        if (targetId.isBlank()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_deploy_target_required))
            }
            return
        }

        viewModelScope.launch {
            preferencesRepository.saveDeploymentConfig(
                platform = platform,
                apiToken = apiToken,
                targetId = targetId,
                dockerImage = dockerImage
            )
            _uiState.update { it.copy(isDeploying = true) }

            val (execResult, logEntry) = apiRepository.triggerCloudDeployment(
                platform = platform,
                apiToken = apiToken,
                targetId = targetId,
                dockerImage = dockerImage
            )

            if (execResult.isSuccess && "step_b1" !in _uiState.value.completedDeploySteps) {
                preferencesRepository.toggleDeployStep("step_b1")
            }

            _uiState.update { current ->
                current.copy(
                    isDeploying = false,
                    deployResult = execResult,
                    httpLogs = (listOf(logEntry) + current.httpLogs).take(40),
                    feedback = if (execResult.isSuccess) {
                        UiFeedback(
                            messageRes = R.string.msg_deploy_triggered,
                            formatArg = platform.displayName
                        )
                    } else {
                        UiFeedback(rawMessage = execResult.responseSummary)
                    }
                )
            }
        }
    }

    fun showCopiedFeedback(label: String) {
        _uiState.update {
            it.copy(feedback = UiFeedback(messageRes = R.string.deploy_copied_msg, formatArg = label))
        }
    }

    fun consumeFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }
}
