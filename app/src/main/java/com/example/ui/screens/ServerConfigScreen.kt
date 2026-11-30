package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DeployPlatform
import com.example.data.model.HttpLogEntry
import com.example.data.model.ProbeResult
import com.example.ui.CloudApiUiState
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.HttpMethodBadge
import com.example.ui.components.ProviderTemplateChips
import com.example.ui.components.SmartBrandTopBar
import com.example.ui.components.SmartTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors

@Composable
fun ServerConfigScreen(
    uiState: CloudApiUiState,
    onToggleTheme: () -> Unit,
    onSaveConfig: (baseUrl: String, itemsPath: String, authToken: String) -> Unit,
    onTestEndpoint: (baseUrl: String, itemsPath: String, authToken: String) -> Unit,
    onClearUrlError: () -> Unit,
    onClearLogs: () -> Unit,
    onSavePlatformApiKey: (DeployPlatform, String) -> Unit = { _, _ -> },
    onClearPlatformApiKey: (DeployPlatform) -> Unit = {},
    onOpenDeployWizard: () -> Unit = {},
    openApiKeysTabTrigger: Boolean = false,
    onConsumeApiKeysTabTrigger: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var baseUrl by rememberSaveable { mutableStateOf(uiState.config.baseUrl) }
    var itemsPath by rememberSaveable { mutableStateOf(uiState.config.itemsPath) }
    var authToken by rememberSaveable { mutableStateOf(uiState.config.authToken) }
    var showToken by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Server, 1 = API Keys, 2 = Logs

    LaunchedEffect(openApiKeysTabTrigger) {
        if (openApiKeysTabTrigger) {
            selectedTab = 1
            onConsumeApiKeysTabTrigger()
        }
    }

    LaunchedEffect(uiState.config.baseUrl, uiState.config.itemsPath, uiState.config.authToken) {
        if (baseUrl.isBlank() && uiState.config.baseUrl.isNotBlank()) {
            baseUrl = uiState.config.baseUrl
        }
        if (itemsPath == "/items" && uiState.config.itemsPath != "/items") {
            itemsPath = uiState.config.itemsPath
        }
        if (authToken.isBlank() && uiState.config.authToken.isNotBlank()) {
            authToken = uiState.config.authToken
        }
    }

    val semantic = LocalSemanticApiColors.current
    val savedKeyCount = DeployPlatform.entries.count {
        uiState.deploymentConfig.tokenFor(it).isNotBlank()
    }

    Column(modifier = modifier.fillMaxSize()) {
        SmartBrandTopBar(
            isDarkTheme = uiState.isDarkTheme,
            connectionStatus = uiState.connectionStatus,
            onToggleTheme = onToggleTheme
        )

        // Sleek 3-Tab Segmented Pill Bar: Server | API Keys | Logs
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                SmartSegmentTab(
                    label = stringResource(R.string.server_tab_config),
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("server_segment_config")
                )
                SmartSegmentTab(
                    label = "API Keys ($savedKeyCount/3)",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("server_segment_api_keys")
                )
                SmartSegmentTab(
                    label = "${stringResource(R.string.server_tab_logs)} (${uiState.httpLogs.size})",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("server_segment_logs")
                )
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 124.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "title_row") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.server_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.server_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ConnectionStatusBadge(status = uiState.connectionStatus)
                    }
                }

                item(key = "config_card") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        shape = RoundedCornerShape(24.dp),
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
                                selectedUrl = baseUrl,
                                onSelectProvider = { provider ->
                                    baseUrl = provider.templateUrl
                                    onClearUrlError()
                                }
                            )

                            SmartTextField(
                                value = baseUrl,
                                onValueChange = {
                                    baseUrl = it
                                    onClearUrlError()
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
                                isError = uiState.urlInputErrorRes != null,
                                supportingText = uiState.urlInputErrorRes?.let { stringResource(it) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.testTag("server_base_url_input")
                            )

                            SmartTextField(
                                value = itemsPath,
                                onValueChange = { itemsPath = it },
                                label = stringResource(R.string.server_endpoint_label),
                                placeholder = stringResource(R.string.server_endpoint_placeholder),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Route,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                },
                                modifier = Modifier.testTag("server_endpoint_path_input")
                            )

                            SmartTextField(
                                value = authToken,
                                onValueChange = { authToken = it },
                                label = stringResource(R.string.server_token_label),
                                placeholder = stringResource(R.string.server_token_placeholder),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showToken = !showToken },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (showToken) {
                                                Icons.Filled.VisibilityOff
                                            } else {
                                                Icons.Filled.Visibility
                                            },
                                            contentDescription = stringResource(R.string.server_toggle_token_cd)
                                        )
                                    }
                                },
                                visualTransformation = if (showToken) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                modifier = Modifier.testTag("server_auth_token_input")
                            )

                            Text(
                                text = stringResource(R.string.server_https_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onTestEndpoint(baseUrl, itemsPath, authToken) },
                                    enabled = !uiState.isProbing,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("test_endpoint_button")
                                ) {
                                    if (uiState.isProbing) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.server_test_btn),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { onSaveConfig(baseUrl, itemsPath, authToken) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("save_server_config_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.server_save_btn),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.probeResult?.let { probe ->
                    item(key = "probe_result") {
                        ProbeResultCard(probe = probe)
                    }
                }
            }
        } else if (selectedTab == 1) {
            DeployApiKeysVaultTab(
                uiState = uiState,
                onSavePlatformApiKey = onSavePlatformApiKey,
                onClearPlatformApiKey = onClearPlatformApiKey,
                onOpenDeployWizard = onOpenDeployWizard
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 124.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "logs_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.server_logs_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.httpLogs.isNotEmpty()) {
                            TextButton(
                                onClick = onClearLogs,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_http_logs_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.server_logs_clear))
                            }
                        }
                    }
                }

                if (uiState.httpLogs.isEmpty()) {
                    item(key = "logs_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, semantic.subtleBorder),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(28.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Http,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.server_logs_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.httpLogs,
                        key = { it.id }
                    ) { logEntry ->
                        HttpLogCard(entry = logEntry)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProbeResultCard(probe: ProbeResult) {
    val semantic = LocalSemanticApiColors.current
    val accentColor = if (probe.isSuccess) semantic.liveFg else semantic.deleteFg

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("probe_result_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (probe.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.server_probe_result_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val statusLabel = buildString {
                    probe.statusCode?.let { append("HTTP $it • ") }
                    append("${probe.latencyMs}ms")
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }

            if (probe.errorMessage != null) {
                Text(
                    text = probe.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.deleteFg
                )
            }

            if (probe.formattedBody.isNotBlank()) {
                Surface(
                    color = semantic.codeSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = probe.formattedBody.take(1500),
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
private fun HttpLogCard(entry: HttpLogEntry) {
    var expanded by rememberSaveable(entry.id) { mutableStateOf(false) }
    val semantic = LocalSemanticApiColors.current
    val statusColor = if (entry.isSuccess) semantic.liveFg else semantic.deleteFg

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.subtleBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .testTag("http_log_item_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HttpMethodBadge(entry.method)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.url,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${entry.timestampLabel} • ${entry.statusCode ?: "ERR"} • ${entry.latencyMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    entry.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.deleteFg
                        )
                    }
                    entry.requestBody?.takeIf { it.isNotBlank() }?.let { req ->
                        LogPayloadBlock(label = "Request", payload = req)
                    }
                    if (entry.responseBody.isNotBlank()) {
                        LogPayloadBlock(label = "Response", payload = entry.responseBody)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogPayloadBlock(label: String, payload: String) {
    Surface(
        color = LocalSemanticApiColors.current.codeSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF818CF8)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = payload,
                    color = Color(0xFFE2E8F0),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun DeployApiKeysVaultTab(
    uiState: CloudApiUiState,
    onSavePlatformApiKey: (DeployPlatform, String) -> Unit,
    onClearPlatformApiKey: (DeployPlatform) -> Unit,
    onOpenDeployWizard: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    LazyColumn(
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "vault_header") {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Cloud Deployment API Key Storage",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Save your Render, Fly.io, and Railway API keys securely on-device. The 4-Step Go Deploy Wizard loads these keys automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Button(
                        onClick = onOpenDeployWizard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_open_deploy_wizard_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Step-by-Step Go Deploy Wizard")
                    }
                }
            }
        }

        items(
            items = DeployPlatform.entries,
            key = { it.name }
        ) { platform ->
            val savedToken = uiState.deploymentConfig.tokenFor(platform)
            var inputToken by rememberSaveable(platform.name, savedToken) {
                mutableStateOf(savedToken)
            }
            var showKey by rememberSaveable(platform.name) { mutableStateOf(false) }
            val isSaved = savedToken.isNotBlank()
            val helperHint = when (platform) {
                DeployPlatform.RENDER -> "Dashboard → Account Settings → API Keys"
                DeployPlatform.FLY_IO -> "Run: fly tokens create deploy"
                DeployPlatform.RAILWAY -> "Account Settings → Tokens → Create Token"
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (isSaved) semantic.liveFg.copy(alpha = 0.4f) else semantic.subtleBorder
                ),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_api_key_card_${platform.name.lowercase()}")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${platform.displayName} API Key",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = helperHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (isSaved) semantic.liveBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                if (isSaved) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = semantic.liveFg,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (isSaved) "Saved" else "Not Set",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSaved) semantic.liveFg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    SmartTextField(
                        value = inputToken,
                        onValueChange = { inputToken = it },
                        label = "${platform.displayName} Token",
                        placeholder = platform.tokenPlaceholder,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showKey = !showKey },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = stringResource(R.string.server_toggle_token_cd)
                                )
                            }
                        },
                        visualTransformation = if (showKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        modifier = Modifier.testTag("settings_api_key_input_${platform.name.lowercase()}")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onSavePlatformApiKey(platform, inputToken) },
                            enabled = inputToken.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("settings_save_key_${platform.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Key")
                        }

                        if (isSaved) {
                            OutlinedButton(
                                onClick = {
                                    inputToken = ""
                                    onClearPlatformApiKey(platform)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, semantic.deleteFg.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("settings_clear_key_${platform.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Clear key",
                                    tint = semantic.deleteFg,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
