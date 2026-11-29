package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ApiItem
import com.example.data.model.ConnectionStatus
import com.example.data.model.HttpMethod
import com.example.data.model.ItemsUiState
import com.example.ui.CloudApiUiState
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.HttpMethodBadge
import com.example.ui.components.ProviderTemplateChips
import com.example.ui.components.SmartBrandTopBar
import com.example.ui.components.SmartHeroCard
import com.example.ui.components.SmartTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
    uiState: CloudApiUiState,
    onToggleTheme: () -> Unit,
    onQuickConnect: (String) -> Unit,
    onClearUrlError: () -> Unit,
    onRefresh: (Boolean) -> Unit,
    onToggleAutoSync: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCreateItem: (String, String, () -> Unit) -> Unit,
    onDeleteItem: (ApiItem) -> Unit,
    onNavigateToServer: () -> Unit,
    onNavigateToDeploy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<ApiItem?>(null) }
    val semantic = LocalSemanticApiColors.current

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SmartBrandTopBar(
                isDarkTheme = uiState.isDarkTheme,
                connectionStatus = uiState.connectionStatus,
                onToggleTheme = onToggleTheme,
                trailingAction = if (uiState.config.isConfigured) {
                    {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, semantic.subtleBorder),
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(
                                onClick = { onRefresh(false) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("refresh_items_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.items_refresh_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else null
            )

            if (uiState.isMutating) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            when (val state = uiState.itemsState) {
                is ItemsUiState.NotConfigured -> {
                    SmartOnboardingView(
                        urlErrorRes = uiState.urlInputErrorRes,
                        onClearError = onClearUrlError,
                        onConnect = onQuickConnect,
                        onOpenDeployGuide = onNavigateToDeploy
                    )
                }

                is ItemsUiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 40.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                strokeWidth = 3.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.items_loading),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.config.fullItemsUrl,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is ItemsUiState.Error -> {
                    SmartErrorState(
                        endpointUrl = uiState.config.fullItemsUrl,
                        errorMessage = state.message,
                        statusCode = state.statusCode,
                        onRetry = { onRefresh(false) },
                        onOpenServerConfig = onNavigateToServer
                    )
                }

                is ItemsUiState.Success -> {
                    val filteredItems by remember(state.items, uiState.searchQuery) {
                        derivedStateOf {
                            val q = uiState.searchQuery.trim()
                            if (q.isEmpty()) {
                                state.items
                            } else {
                                state.items.filter { item ->
                                    item.name.contains(q, ignoreCase = true) ||
                                        item.description.contains(q, ignoreCase = true) ||
                                        item.id.contains(q, ignoreCase = true)
                                }
                            }
                        }
                    }

                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { onRefresh(true) },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 6.dp,
                                bottom = 160.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(key = "live_bento_hero") {
                                ConnectedHeroDashboard(
                                    uiState = uiState,
                                    itemCount = state.items.size,
                                    lastUpdated = state.lastUpdatedLabel,
                                    onToggleAutoSync = onToggleAutoSync,
                                    onOpenServerConfig = onNavigateToServer
                                )
                            }

                            if (state.items.isNotEmpty()) {
                                item(key = "search_pill") {
                                    OutlinedTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = onSearchChange,
                                        placeholder = { Text(stringResource(R.string.items_search_placeholder)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        trailingIcon = {
                                            if (uiState.searchQuery.isNotEmpty()) {
                                                IconButton(onClick = { onSearchChange("") }) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = stringResource(R.string.items_clear_search_cd)
                                                    )
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(999.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = semantic.subtleBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("items_search_input")
                                    )
                                }
                            }

                            if (state.items.isEmpty()) {
                                item(key = "empty_list") {
                                    EmptyItemsCard(onAddClick = { showAddDialog = true })
                                }
                            } else if (filteredItems.isEmpty()) {
                                item(key = "search_empty") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, semantic.subtleBorder),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.items_search_empty),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(24.dp)
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = filteredItems,
                                    key = { "${it.id}_${it.name.hashCode()}" }
                                ) { item ->
                                    SmartItemCard(
                                        item = item,
                                        onDeleteClick = { itemToDelete = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.config.isConfigured) {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null
                    )
                },
                text = { Text(stringResource(R.string.items_add_fab)) },
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 92.dp)
                    .testTag("add_item_fab")
            )
        }
    }

    if (showAddDialog) {
        AddItemDialog(
            endpointPath = uiState.config.normalizedItemsPath,
            isBusy = uiState.isMutating,
            onDismiss = { showAddDialog = false },
            onSubmit = { name, desc ->
                onCreateItem(name, desc) {
                    showAddDialog = false
                }
            }
        )
    }

    itemToDelete?.let { pendingItem ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = pendingItem.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.dialog_delete_body,
                            uiState.config.normalizedItemsPath,
                            pendingItem.id
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.deleteFg
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(pendingItem)
                        itemToDelete = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(stringResource(R.string.dialog_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun ConnectedHeroDashboard(
    uiState: CloudApiUiState,
    itemCount: Int,
    lastUpdated: String,
    onToggleAutoSync: () -> Unit,
    onOpenServerConfig: () -> Unit
) {
    val latencyMs = (uiState.connectionStatus as? ConnectionStatus.Connected)?.latencyMs

    SmartHeroCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                ConnectionStatusBadge(
                    status = uiState.connectionStatus,
                    onDarkSurface = true
                )
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(
                        onClick = onOpenServerConfig,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_server_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.items_configure_server),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = uiState.config.hostLabel,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HttpMethodBadge(HttpMethod.GET, onDarkSurface = true)
                    Text(
                        text = "${uiState.config.normalizedItemsPath} • $lastUpdated",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeroBentoTile(
                    label = stringResource(R.string.metric_items),
                    value = itemCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                HeroBentoTile(
                    label = stringResource(R.string.metric_latency),
                    value = latencyMs?.let { "${it}ms" } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                HeroSyncTile(
                    enabled = uiState.config.autoSyncEnabled,
                    onClick = onToggleAutoSync,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroBentoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.09f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroSyncTile(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (enabled) Color(0xFF065F46).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.09f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) Color(0xFF34D399).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("auto_sync_toggle_chip")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoMode,
                    contentDescription = null,
                    tint = if (enabled) Color(0xFF6EE7B7) else Color(0xFF94A3B8),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.metric_sync),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) Color(0xFFA7F3D0) else Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(if (enabled) R.string.metric_on else R.string.metric_off),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color(0xFF34D399) else Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SmartOnboardingView(
    urlErrorRes: Int?,
    onClearError: () -> Unit,
    onConnect: (String) -> Unit,
    onOpenDeployGuide: () -> Unit
) {
    var urlInput by rememberSaveable { mutableStateOf("") }
    val semantic = LocalSemanticApiColors.current

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp)
    ) {
        // Executive Hero Banner Card
        SmartHeroCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HttpMethodBadge(HttpMethod.GET, onDarkSurface = true)
                    HttpMethodBadge(HttpMethod.POST, onDarkSurface = true)
                    HttpMethodBadge(HttpMethod.DELETE, onDarkSurface = true)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.setup_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )
            }
        }

        // Clean White Floating Setup Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.setup_quick_hosts),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ProviderTemplateChips(
                    selectedUrl = urlInput,
                    onSelectProvider = { provider ->
                        urlInput = provider.templateUrl
                        onClearError()
                    }
                )

                SmartTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        onClearError()
                    },
                    label = stringResource(R.string.setup_url_label),
                    placeholder = stringResource(R.string.setup_url_placeholder),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = urlErrorRes != null,
                    supportingText = urlErrorRes?.let { stringResource(it) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onConnect(urlInput) }
                    ),
                    modifier = Modifier.testTag("quick_setup_url_input")
                )

                Button(
                    onClick = { onConnect(urlInput) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("quick_setup_connect_button")
                ) {
                    Text(
                        text = stringResource(R.string.setup_connect_btn),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                TextButton(
                    onClick = onOpenDeployGuide,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .minimumInteractiveComponentSize()
                        .testTag("quick_setup_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.setup_view_guide_btn))
                }
            }
        }

        // Crisp 3-Column Bento Capability Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FeatureBentoCard(
                icon = Icons.Filled.Lock,
                iconTint = semantic.liveFg,
                iconBg = semantic.liveBg,
                title = stringResource(R.string.feature_https_title),
                subtitle = stringResource(R.string.feature_https_sub),
                modifier = Modifier.weight(1f)
            )
            FeatureBentoCard(
                icon = Icons.Filled.Sync,
                iconTint = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                title = stringResource(R.string.feature_realtime_title),
                subtitle = stringResource(R.string.feature_realtime_sub),
                modifier = Modifier.weight(1f)
            )
            FeatureBentoCard(
                icon = Icons.Filled.Code,
                iconTint = semantic.postFg,
                iconBg = semantic.postBg,
                title = stringResource(R.string.feature_ready_title),
                subtitle = stringResource(R.string.feature_ready_sub),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FeatureBentoCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LocalSemanticApiColors.current.subtleBorder),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Surface(
                color = iconBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SmartItemCard(
    item: ApiItem,
    onDeleteClick: () -> Unit
) {
    var showRawJson by rememberSaveable(item.id) { mutableStateOf(false) }
    val semantic = LocalSemanticApiColors.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.subtleBorder),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { showRawJson = !showRawJson }
            .testTag("api_item_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "#${item.id}",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.createdAt.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.createdAt,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                Surface(
                    color = semantic.deleteBg,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.items_delete_cd),
                            tint = semantic.deleteFg,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showRawJson && item.rawJson.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = semantic.codeSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "JSON",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF818CF8)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.rawJson,
                            color = Color(0xFFE2E8F0),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyItemsCard(onAddClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LocalSemanticApiColors.current.subtleBorder),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(30.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Inbox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.items_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.items_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_state_add_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.items_add_fab))
            }
        }
    }
}

@Composable
private fun SmartErrorState(
    endpointUrl: String,
    errorMessage: String,
    statusCode: Int?,
    onRetry: () -> Unit,
    onOpenServerConfig: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, semantic.deleteFg.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    color = semantic.deleteBg,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = semantic.deleteFg,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.status_error) +
                        (statusCode?.let { " (HTTP $it)" }.orEmpty()),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = endpointUrl,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (errorMessage.isNotBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenServerConfig,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("error_configure_server_button")
                    ) {
                        Text(stringResource(R.string.items_configure_server))
                    }
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("error_retry_button")
                    ) {
                        Text(stringResource(R.string.items_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddItemDialog(
    endpointPath: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.dialog_add_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HttpMethodBadge(HttpMethod.POST)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = endpointPath,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SmartTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.dialog_add_name_label),
                    placeholder = stringResource(R.string.dialog_add_name_placeholder),
                    modifier = Modifier.testTag("add_item_name_input")
                )
                SmartTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(R.string.dialog_add_desc_label),
                    placeholder = stringResource(R.string.dialog_add_desc_placeholder),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.testTag("add_item_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, description) },
                enabled = !isBusy && name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_item_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(stringResource(R.string.dialog_add_submit))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
