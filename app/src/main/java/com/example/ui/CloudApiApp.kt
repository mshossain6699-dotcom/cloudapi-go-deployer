package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.screens.DeployGuideScreen
import com.example.ui.screens.ItemsScreen
import com.example.ui.screens.ProjectDashboardScreen
import com.example.ui.screens.ServerConfigScreen

enum class AppDestination(
    val routeId: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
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
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    BackHandler(enabled = currentDestination != AppDestination.DASHBOARD) {
        currentDestination = AppDestination.DASHBOARD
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

    AtmosphereBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (useNavigationRail) 12.dp else 88.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.weight(0.2f))
                                AppDestination.entries.forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDestination = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("rail_${dest.routeId}")
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 780.dp)
                            ) {
                                when (currentDestination) {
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
                                        onClearLogs = viewModel::clearLogs
                                    )

                                    AppDestination.DEPLOY -> DeployGuideScreen(
                                        uiState = uiState,
                                        onToggleTheme = viewModel::toggleDarkTheme,
                                        onToggleStep = viewModel::toggleDeployStep,
                                        onSelectPlatform = viewModel::selectDeployPlatform,
                                        onSaveDeployCredentials = viewModel::saveDeploymentCredentials,
                                        onInitiateDeploy = viewModel::initiateCloudDeployment,
                                        onCopyCode = viewModel::showCopiedFeedback,
                                        onNavigateToServer = { currentDestination = AppDestination.SERVER }
                                    )
                                }
                            }
                        }
                    }

                    if (!useNavigationRail) {
                        FloatingPillNavBar(
                            currentDestination = currentDestination,
                            onSelect = { currentDestination = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
