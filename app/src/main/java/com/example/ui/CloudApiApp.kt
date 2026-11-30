package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.LocalOpenDrawerMenu
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DeployGuideScreen
import com.example.ui.screens.ItemsScreen
import com.example.ui.screens.ProjectDashboardScreen
import com.example.ui.screens.ServerConfigScreen
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.launch

enum class AppDestination(
    val routeId: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHAT(
        routeId = "chat_screen",
        labelRes = R.string.nav_chat,
        selectedIcon = Icons.Filled.Chat,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline
    ),
    DASHBOARD(
        routeId = "project_dashboard_screen",
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    ITEMS(
        routeId = "items_screen",
        labelRes = R.string.nav_items,
        selectedIcon = Icons.Filled.ListAlt,
        unselectedIcon = Icons.Outlined.ListAlt
    ),
    SERVER(
        routeId = "server_config_screen",
        labelRes = R.string.nav_server,
        selectedIcon = Icons.Filled.Dns,
        unselectedIcon = Icons.Outlined.Dns
    ),
    DEPLOY(
        routeId = "deploy_guide_screen",
        labelRes = R.string.nav_deploy,
        selectedIcon = Icons.Filled.RocketLaunch,
        unselectedIcon = Icons.Outlined.RocketLaunch
    )
}

@Composable
fun CloudApiApp(
    viewModel: CloudApiViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.CHAT) }
    var openModelSheetTrigger by rememberSaveable { mutableStateOf(false) }
    var openProviderTabTrigger by rememberSaveable { mutableStateOf(false) }
    var openHistoryTrigger by rememberSaveable { mutableStateOf(false) }
    var openDeployApiKeysTrigger by rememberSaveable { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val semantic = LocalSemanticApiColors.current

    BackHandler(enabled = drawerState.isOpen || currentDestination != AppDestination.CHAT) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            currentDestination = AppDestination.CHAT
        }
    }

    LaunchedEffect(uiState.feedback) {
        val fb = uiState.feedback ?: return@LaunchedEffect
        val message = when {
            fb.messageRes != null && fb.formatArg != null ->
                context.getString(fb.messageRes, fb.formatArg)
            fb.messageRes != null ->
                context.getString(fb.messageRes)
            else ->
                fb.rawMessage.orEmpty()
        }
        if (message.isNotBlank()) {
            snackbarHostState.showSnackbar(message)
        }
        viewModel.consumeFeedback()
    }

    val openDrawerLambda: () -> Unit = {
        scope.launch {
            drawerState.open()
        }
    }

    CompositionLocalProvider(LocalOpenDrawerMenu provides openDrawerLambda) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.width(310.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        // Drawer Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Hub,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "AI Chat • OpenRouter • Web Build",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Active AI Provider & Model Status Card
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = semantic.liveFg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (uiState.chatConfig.preset.isBuiltInFree) {
                                            "Free AI Token Active"
                                        } else {
                                            "Provider: ${uiState.chatConfig.activeProviderDisplayName}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Model: ${uiState.chatConfig.activeModelDisplayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // New Chat Session Button in Drawer
                        Button(
                            onClick = {
                                viewModel.startNewChatSession()
                                currentDestination = AppDestination.CHAT
                                scope.launch { drawerState.close() }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("drawer_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddComment,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("New Chat Session")
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = semantic.subtleBorder)
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "AI PROVIDERS & FREE TOKENS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text("Customize AI & Add Free Token") },
                            selected = false,
                            onClick = {
                                currentDestination = AppDestination.CHAT
                                openProviderTabTrigger = true
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("drawer_add_provider_button")
                        )

                        NavigationDrawerItem(
                            label = { Text("Change Model & Free Tokens") },
                            selected = false,
                            onClick = {
                                currentDestination = AppDestination.CHAT
                                openModelSheetTrigger = true
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("drawer_change_model_button")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = semantic.subtleBorder)
                        Spacer(modifier = Modifier.height(8.dp))

                        // Chat History Section in Drawer
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "CHAT HISTORY (${uiState.chatSessions.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (uiState.chatSessions.isNotEmpty()) {
                                Text(
                                    text = "View All",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable {
                                        currentDestination = AppDestination.CHAT
                                        openHistoryTrigger = true
                                        scope.launch { drawerState.close() }
                                    }
                                )
                            }
                        }

                        if (uiState.chatSessions.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Chats auto-save here",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            uiState.chatSessions.take(6).forEach { session ->
                                val isActiveSession = session.id == uiState.activeSessionId &&
                                    currentDestination == AppDestination.CHAT
                                Surface(
                                    color = if (isActiveSession) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isActiveSession) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.loadChatSession(session)
                                            currentDestination = AppDestination.CHAT
                                            scope.launch { drawerState.close() }
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = session.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${session.modelName} • ${session.updatedAtLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteChatSession(session.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete chat",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = semantic.subtleBorder)
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "WORKSPACE MENU",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )

                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                selected = selected,
                                onClick = {
                                    currentDestination = dest
                                    scope.launch { drawerState.close() }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .testTag("drawer_nav_${dest.routeId}")
                            )
                        }

                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = "Deploy API Keys (Settings)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = false,
                            onClick = {
                                currentDestination = AppDestination.SERVER
                                openDeployApiKeysTrigger = true
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = "Deploy API Keys Settings",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .testTag("drawer_deploy_api_keys_settings")
                        )
                    }
                }
            }
        ) {
            AtmosphereBackground {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                ) { innerPadding ->
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 780.dp)
                        ) {
                            when (currentDestination) {
                                AppDestination.CHAT -> ChatScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onSelectModelOption = viewModel::selectModelOption,
                                    onSaveChatConfig = { preset, url, key, model, sysPrompt ->
                                        viewModel.saveChatProviderConfig(preset, url, key, model, sysPrompt)
                                    },
                                    onSaveCustomAiProvider = viewModel::saveAndActivateCustomAiProvider,
                                    onActivateCustomAiProvider = viewModel::activateCustomAiProvider,
                                    onDeleteCustomAiProvider = viewModel::deleteCustomAiProvider,
                                    onAttachCodeFile = viewModel::attachCodeFile,
                                    onRemoveAttachedFile = viewModel::removeAttachedFile,
                                    onSendMessage = viewModel::sendChatMessage,
                                    onStartNewChat = viewModel::startNewChatSession,
                                    onLoadChatSession = viewModel::loadChatSession,
                                    onDeleteChatSession = viewModel::deleteChatSession,
                                    onCopyCode = viewModel::showCopiedFeedback,
                                    openModelSheetTrigger = openModelSheetTrigger,
                                    openProviderTabTrigger = openProviderTabTrigger,
                                    openHistoryTrigger = openHistoryTrigger,
                                    onConsumeSheetTriggers = {
                                        openModelSheetTrigger = false
                                        openProviderTabTrigger = false
                                        openHistoryTrigger = false
                                    }
                                )

                                AppDestination.DASHBOARD -> ProjectDashboardScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onFilterChange = viewModel::setProjectFilter,
                                    onSaveProject = viewModel::saveProject,
                                    onUpdateStatus = viewModel::updateProjectContainerStatus,
                                    onDeleteProject = viewModel::deleteProject,
                                    onPingProject = viewModel::pingProject,
                                    onOpenProjectApi = { project ->
                                        viewModel.activateProject(project) {
                                            currentDestination = AppDestination.ITEMS
                                        }
                                    },
                                    onNavigateToDeploy = { currentDestination = AppDestination.DEPLOY }
                                )

                                AppDestination.ITEMS -> ItemsScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onQuickConnect = { url ->
                                        viewModel.saveApiConfig(
                                            baseUrl = url,
                                            itemsPath = uiState.config.itemsPath,
                                            authToken = uiState.config.authToken
                                        )
                                    },
                                    onClearUrlError = viewModel::clearUrlInputError,
                                    onRefresh = { pull -> viewModel.refreshItems(isPullToRefresh = pull) },
                                    onToggleAutoSync = viewModel::toggleAutoSync,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onCreateItem = viewModel::createItem,
                                    onDeleteItem = viewModel::deleteItem,
                                    onNavigateToServer = { currentDestination = AppDestination.SERVER },
                                    onNavigateToDeploy = { currentDestination = AppDestination.DEPLOY }
                                )

                                AppDestination.SERVER -> ServerConfigScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onSaveConfig = { url, path, token ->
                                        viewModel.saveApiConfig(url, path, token)
                                    },
                                    onTestEndpoint = viewModel::testEndpoint,
                                    onClearUrlError = viewModel::clearUrlInputError,
                                    onClearLogs = viewModel::clearLogs,
                                    onSavePlatformApiKey = viewModel::savePlatformApiKey,
                                    onClearPlatformApiKey = viewModel::clearPlatformApiKey,
                                    onOpenDeployWizard = { currentDestination = AppDestination.DEPLOY },
                                    openApiKeysTabTrigger = openDeployApiKeysTrigger,
                                    onConsumeApiKeysTabTrigger = { openDeployApiKeysTrigger = false }
                                )

                                AppDestination.DEPLOY -> DeployGuideScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onToggleStep = viewModel::toggleDeployStep,
                                    onSelectPlatform = viewModel::selectDeployPlatform,
                                    onSaveDeployCredentials = viewModel::saveDeploymentCredentials,
                                    onInitiateDeploy = viewModel::initiateCloudDeployment,
                                    onCopyCode = viewModel::showCopiedFeedback,
                                    onNavigateToServer = { currentDestination = AppDestination.SERVER },
                                    onOpenApiKeySettings = {
                                        currentDestination = AppDestination.SERVER
                                        openDeployApiKeysTrigger = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
