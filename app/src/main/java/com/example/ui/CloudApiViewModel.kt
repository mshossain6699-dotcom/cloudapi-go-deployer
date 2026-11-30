package com.example.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AppPreferencesRepository
import com.example.data.model.AiModelOption
import com.example.data.model.ApiConfig
import com.example.data.model.ApiItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPresetProvider
import com.example.data.model.ChatProviderConfig
import com.example.data.model.ChatSession
import com.example.data.model.CloudDeploymentConfig
import com.example.data.model.CloudProvider
import com.example.data.model.ConnectionStatus
import com.example.data.model.ContainerStatus
import com.example.data.model.CustomAiProviderEntry
import com.example.data.model.DeployExecutionResult
import com.example.data.model.DeployPlatform
import com.example.data.model.GoBackendProject
import com.example.data.model.HttpLogEntry
import com.example.data.model.ItemsUiState
import com.example.data.model.ProbeResult
import com.example.data.model.ProjectFilter
import com.example.data.model.UploadedCodeFile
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
    val deployResult: DeployExecutionResult? = null,
    val chatConfig: ChatProviderConfig = ChatProviderConfig(),
    val providerKeys: Map<String, String> = emptyMap(),
    val customAiProviders: List<CustomAiProviderEntry> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatSessions: List<ChatSession> = emptyList(),
    val activeSessionId: String? = null,
    val uploadedFiles: List<UploadedCodeFile> = emptyList(),
    val isChatSending: Boolean = false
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

        viewModelScope.launch {
            preferencesRepository.chatConfigFlow.collect { chatCfg ->
                _uiState.update { it.copy(chatConfig = chatCfg) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.providerKeysFlow.collect { keys ->
                _uiState.update { it.copy(providerKeys = keys) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.customAiProvidersFlow.collect { customProviders ->
                _uiState.update { it.copy(customAiProviders = customProviders) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.chatSessionsFlow.collect { sessions ->
                _uiState.update { current ->
                    val shouldRestoreLatest = current.activeSessionId == null &&
                        current.chatMessages.isEmpty() &&
                        sessions.isNotEmpty()
                    if (shouldRestoreLatest) {
                        val latest = sessions.first()
                        current.copy(
                            chatSessions = sessions,
                            activeSessionId = latest.id,
                            chatMessages = latest.messages
                        )
                    } else {
                        current.copy(chatSessions = sessions)
                    }
                }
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

    fun savePlatformApiKey(platform: DeployPlatform, apiToken: String) {
        val cleaned = apiToken.trim()
        if (cleaned.isEmpty()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_deploy_token_required))
            }
            return
        }
        viewModelScope.launch {
            preferencesRepository.savePlatformApiKey(platform, cleaned)
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        rawMessage = "${platform.displayName} API key securely saved in Settings"
                    )
                )
            }
        }
    }

    fun clearPlatformApiKey(platform: DeployPlatform) {
        viewModelScope.launch {
            preferencesRepository.clearPlatformApiKey(platform)
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        rawMessage = "${platform.displayName} API key removed from Settings"
                    )
                )
            }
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

    fun saveChatProviderConfig(
        preset: ChatPresetProvider,
        endpointUrl: String,
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        customProviderName: String = ""
    ): Boolean {
        val cleanedUrl = endpointUrl.trim()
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

        viewModelScope.launch {
            preferencesRepository.saveChatConfig(
                preset = preset,
                endpointUrl = cleanedUrl,
                apiKey = apiKey,
                modelName = modelName,
                systemPrompt = systemPrompt,
                customProviderName = customProviderName
            )
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.msg_chat_config_saved))
            }
        }
        return true
    }

    fun saveAndActivateCustomAiProvider(
        existingId: String?,
        providerName: String,
        modelId: String,
        endpointUrl: String,
        apiToken: String,
        isFreeToken: Boolean
    ): Boolean {
        val cleanedName = providerName.trim().ifBlank { "My Free AI" }
        val cleanedModel = modelId.trim().ifBlank { "openai" }
        val cleanedUrl = endpointUrl.trim()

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

        val entry = CustomAiProviderEntry(
            id = existingId ?: UUID.randomUUID().toString(),
            providerName = cleanedName,
            modelId = cleanedModel,
            endpointUrl = cleanedUrl,
            apiToken = apiToken.trim(),
            isFreeToken = isFreeToken
        )

        viewModelScope.launch {
            val currentList = _uiState.value.customAiProviders
            val updatedList = if (existingId != null) {
                currentList.map { if (it.id == existingId) entry else it }
            } else {
                listOf(entry) + currentList
            }
            preferencesRepository.saveCustomAiProviders(updatedList)
            preferencesRepository.saveChatConfig(
                preset = ChatPresetProvider.CUSTOM_AI,
                endpointUrl = entry.endpointUrl,
                apiKey = entry.apiToken,
                modelName = entry.modelId,
                systemPrompt = _uiState.value.chatConfig.systemPrompt,
                customProviderName = entry.providerName
            )
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        rawMessage = "Saved & activated ${entry.providerName} (${entry.modelId})"
                    )
                )
            }
        }
        return true
    }

    fun activateCustomAiProvider(entry: CustomAiProviderEntry) {
        viewModelScope.launch {
            preferencesRepository.saveChatConfig(
                preset = ChatPresetProvider.CUSTOM_AI,
                endpointUrl = entry.endpointUrl,
                apiKey = entry.apiToken,
                modelName = entry.modelId,
                systemPrompt = _uiState.value.chatConfig.systemPrompt,
                customProviderName = entry.providerName
            )
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        rawMessage = "Switched to ${entry.providerName} • ${entry.modelId}"
                    )
                )
            }
        }
    }

    fun deleteCustomAiProvider(providerId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.customAiProviders.filterNot { it.id == providerId }
            preferencesRepository.saveCustomAiProviders(updated)
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(rawMessage = "Custom AI provider removed")
                )
            }
        }
    }

    fun selectModelOption(option: AiModelOption) {
        val currentCfg = _uiState.value.chatConfig
        val savedKeys = _uiState.value.providerKeys
        val nextKey = when {
            option.preset.isBuiltInFree -> option.preset.defaultFreeToken
            currentCfg.preset == option.preset && currentCfg.apiKey.isNotBlank() -> currentCfg.apiKey
            !savedKeys[option.preset.name].isNullOrBlank() -> savedKeys[option.preset.name].orEmpty()
            else -> ""
        }
        viewModelScope.launch {
            preferencesRepository.saveChatConfig(
                preset = option.preset,
                endpointUrl = option.preset.defaultUrl,
                apiKey = nextKey,
                modelName = option.modelId,
                systemPrompt = currentCfg.systemPrompt,
                customProviderName = ""
            )
            _uiState.update {
                it.copy(
                    feedback = UiFeedback(
                        rawMessage = "Model switched to ${option.displayName}"
                    )
                )
            }
        }
    }

    fun attachCodeFile(fileName: String, content: String) {
        val cleanedContent = content.trimEnd()
        if (cleanedContent.isBlank()) {
            _uiState.update {
                it.copy(feedback = UiFeedback(rawMessage = "Selected file is empty"))
            }
            return
        }
        val lines = cleanedContent.lines().size.coerceAtLeast(1)
        val byteLen = cleanedContent.toByteArray(Charsets.UTF_8).size
        val sizeLabel = if (byteLen >= 1024) {
            String.format(Locale.US, "%.1f KB", byteLen / 1024.0)
        } else {
            "$byteLen B"
        }
        val uploaded = UploadedCodeFile(
            id = UUID.randomUUID().toString(),
            fileName = fileName.ifBlank { "code_snippet.txt" },
            content = cleanedContent,
            lineCount = lines,
            sizeLabel = sizeLabel
        )
        _uiState.update { current ->
            current.copy(
                uploadedFiles = (current.uploadedFiles.filterNot { it.fileName == uploaded.fileName } + uploaded).take(5),
                feedback = UiFeedback(rawMessage = "Uploaded ${uploaded.fileName} ($lines lines)")
            )
        }
    }

    fun removeAttachedFile(fileId: String) {
        _uiState.update { current ->
            current.copy(uploadedFiles = current.uploadedFiles.filterNot { it.id == fileId })
        }
    }

    fun sendChatMessage(promptText: String) {
        val filesToSend = _uiState.value.uploadedFiles
        val cleanedPrompt = promptText.trim().ifBlank {
            if (filesToSend.isNotEmpty()) {
                "Analyze the uploaded coding file(s), check for improvements, and generate updated production code."
            } else {
                ""
            }
        }
        if (cleanedPrompt.isEmpty() || _uiState.value.isChatSending) return

        val chatConfig = _uiState.value.chatConfig
        if (!chatConfig.isConfigured) {
            _uiState.update {
                it.copy(feedback = UiFeedback(messageRes = R.string.err_chat_key_required))
            }
            return
        }

        val nowLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanedPrompt,
            timestampLabel = nowLabel,
            modelBadge = chatConfig.activeModelDisplayName,
            attachedFiles = filesToSend
        )
        val historyBefore = _uiState.value.chatMessages
        val sessionId = _uiState.value.activeSessionId ?: UUID.randomUUID().toString()
        val messagesWithUser = historyBefore + userMsg

        _uiState.update { current ->
            current.copy(
                activeSessionId = sessionId,
                chatMessages = messagesWithUser,
                uploadedFiles = emptyList(),
                isChatSending = true
            )
        }
        persistSessionToHistory(sessionId, messagesWithUser, chatConfig)

        viewModelScope.launch {
            val result = apiRepository.sendChatMessage(
                chatConfig = chatConfig,
                history = historyBefore,
                userMessage = cleanedPrompt,
                attachedFiles = filesToSend
            )
            val replyTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            val assistantMsg = if (result.isSuccess) {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = result.data.orEmpty().ifBlank { "OK" },
                    timestampLabel = replyTime,
                    latencyMs = result.latencyMs,
                    isError = false,
                    modelBadge = chatConfig.activeModelDisplayName
                )
            } else {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = result.errorMessage ?: "Request failed",
                    timestampLabel = replyTime,
                    latencyMs = result.latencyMs,
                    isError = true,
                    modelBadge = chatConfig.activeModelDisplayName
                )
            }

            val updatedMessages = _uiState.value.chatMessages + assistantMsg
            _uiState.update { current ->
                current.copy(
                    isChatSending = false,
                    chatMessages = updatedMessages,
                    httpLogs = (listOf(result.logEntry) + current.httpLogs).take(40)
                )
            }
            persistSessionToHistory(sessionId, updatedMessages, chatConfig)
        }
    }

    private fun persistSessionToHistory(
        sessionId: String,
        messages: List<ChatMessage>,
        chatConfig: ChatProviderConfig
    ) {
        if (messages.isEmpty()) return
        val firstUserMsg = messages.firstOrNull { it.isUser }
        val autoTitle = when {
            firstUserMsg?.attachedFiles?.isNotEmpty() == true ->
                "📎 ${firstUserMsg.attachedFiles.first().fileName} • ${firstUserMsg.text.take(28)}"
            firstUserMsg != null ->
                firstUserMsg.text.lines().first().take(42)
            else ->
                "Chat Session"
        }
        val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        val updatedSession = ChatSession(
            id = sessionId,
            title = autoTitle,
            providerName = chatConfig.preset.displayName,
            modelName = chatConfig.activeModelDisplayName,
            updatedAtLabel = stamp,
            messages = messages
        )
        val existing = _uiState.value.chatSessions.filterNot { it.id == sessionId }
        val nextSessions = (listOf(updatedSession) + existing).take(30)
        _uiState.update { it.copy(chatSessions = nextSessions) }
        viewModelScope.launch {
            preferencesRepository.saveChatSessions(nextSessions)
        }
    }

    fun startNewChatSession() {
        _uiState.update {
            it.copy(
                activeSessionId = UUID.randomUUID().toString(),
                chatMessages = emptyList(),
                uploadedFiles = emptyList()
            )
        }
    }

    fun loadChatSession(session: ChatSession) {
        _uiState.update {
            it.copy(
                activeSessionId = session.id,
                chatMessages = session.messages,
                uploadedFiles = emptyList()
            )
        }
    }

    fun deleteChatSession(sessionId: String) {
        val remaining = _uiState.value.chatSessions.filterNot { it.id == sessionId }
        val isDeletingActive = _uiState.value.activeSessionId == sessionId
        _uiState.update { current ->
            current.copy(
                chatSessions = remaining,
                activeSessionId = if (isDeletingActive) remaining.firstOrNull()?.id else current.activeSessionId,
                chatMessages = if (isDeletingActive) remaining.firstOrNull()?.messages.orEmpty() else current.chatMessages
            )
        }
        viewModelScope.launch {
            preferencesRepository.saveChatSessions(remaining)
        }
    }

    fun clearChatHistory() {
        startNewChatSession()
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
