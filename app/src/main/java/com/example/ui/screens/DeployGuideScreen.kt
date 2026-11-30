package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DeployPlatform
import com.example.data.model.DeployStep
import com.example.data.templates.BackendCodeTemplates
import com.example.ui.CloudApiUiState
import com.example.ui.components.CopyableCodeCard
import com.example.ui.components.SmartBrandTopBar
import com.example.ui.components.SmartHeroCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun DeployGuideScreen(
    uiState: CloudApiUiState,
    onToggleTheme: () -> Unit,
    onToggleStep: (String) -> Unit,
    onSelectPlatform: (DeployPlatform) -> Unit,
    onSaveDeployCredentials: (
        platform: DeployPlatform,
        apiToken: String,
        targetId: String,
        dockerImage: String
    ) -> Unit,
    onInitiateDeploy: (
        platform: DeployPlatform,
        apiToken: String,
        targetId: String,
        dockerImage: String
    ) -> Unit,
    onCopyCode: (label: String) -> Unit,
    onNavigateToServer: () -> Unit,
    onOpenApiKeySettings: () -> Unit = onNavigateToServer,
    modifier: Modifier = Modifier
) {
    val steps = BackendCodeTemplates.deploySteps
    val completedCount = steps.count { it.id in uiState.completedDeploySteps }
    val targetProgress = if (steps.isEmpty()) 0f else completedCount.toFloat() / steps.size.toFloat()
    val animatedProgress by animateFloatAsState(targetValue = targetProgress, label = "deploy_progress")

    var selectedCodeTab by rememberSaveable { mutableIntStateOf(0) }
    val clipboardManager = LocalClipboardManager.current
    val semantic = LocalSemanticApiColors.current

    val curlSnippet = remember(uiState.config.baseUrl, uiState.config.normalizedItemsPath) {
        BackendCodeTemplates.buildCurlCommands(
            baseUrl = uiState.config.baseUrl,
            itemsPath = uiState.config.normalizedItemsPath
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        SmartBrandTopBar(
            isDarkTheme = uiState.isDarkTheme,
            connectionStatus = uiState.connectionStatus,
            onToggleTheme = onToggleTheme
        )

        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 6.dp,
                bottom = 124.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "hero_pipeline") {
                SmartHeroCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Go → Docker → HTTPS",
                                    color = Color(0xFFBAE6FD),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.deploy_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.deploy_progress_label, completedCount, steps.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(68.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                strokeWidth = 6.dp,
                                strokeCap = StrokeCap.Round,
                                color = Color(0xFF34D399),
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = "${(animatedProgress * 100).toInt()}%",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            item(key = "live_cloud_deploy_config") {
                CloudDeploymentConfigCard(
                    config = uiState.deploymentConfig,
                    isDeploying = uiState.isDeploying,
                    deployResult = uiState.deployResult,
                    onSelectPlatform = onSelectPlatform,
                    onSaveCredentials = onSaveDeployCredentials,
                    onInitiateDeploy = onInitiateDeploy,
                    onOpenApiKeySettings = onOpenApiKeySettings,
                    onCopySnippet = onCopyCode
                )
            }

            item(key = "checklist_title") {
                Text(
                    text = stringResource(R.string.deploy_checklist_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(
                items = steps,
                key = { _, step -> step.id }
            ) { index, step ->
                val isCompleted = step.id in uiState.completedDeploySteps
                TimelineDeployStep(
                    step = step,
                    isCompleted = isCompleted,
                    isLast = index == steps.lastIndex,
                    onToggle = { onToggleStep(step.id) },
                    onActionClick = if (step.id == "step_c1") onNavigateToServer else null
                )
            }

            item(key = "templates_header") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.deploy_templates_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.deploy_templates_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "code_tabs") {
                val tabLabels = listOf("main.go", "Dockerfile", "curl")
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_template_tabs")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        tabLabels.forEachIndexed { index, label ->
                            val selected = selectedCodeTab == index
                            Surface(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    Color.Transparent
                                },
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedCodeTab = index }
                                    .minimumInteractiveComponentSize()
                                    .testTag("code_tab_$index")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "code_viewer") {
                when (selectedCodeTab) {
                    0 -> CopyableCodeCard(
                        title = "main.go",
                        languageBadge = "Go 1.23",
                        code = BackendCodeTemplates.goServerCode,
                        onCopyClick = {
                            clipboardManager.setText(AnnotatedString(BackendCodeTemplates.goServerCode))
                            onCopyCode("main.go")
                        }
                    )
                    1 -> CopyableCodeCard(
                        title = "Dockerfile",
                        languageBadge = "Docker",
                        code = BackendCodeTemplates.dockerfileCode,
                        onCopyClick = {
                            clipboardManager.setText(AnnotatedString(BackendCodeTemplates.dockerfileCode))
                            onCopyCode("Dockerfile")
                        }
                    )
                    else -> CopyableCodeCard(
                        title = "curl.sh",
                        languageBadge = "HTTPS",
                        code = curlSnippet,
                        onCopyClick = {
                            clipboardManager.setText(AnnotatedString(curlSnippet))
                            onCopyCode("curl commands")
                        }
                    )
                }
            }

            item(key = "summary_card") {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.deploy_summary_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.deploy_summary_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineDeployStep(
    step: DeployStep,
    isCompleted: Boolean,
    isLast: Boolean,
    onToggle: () -> Unit,
    onActionClick: (() -> Unit)?
) {
    val semantic = LocalSemanticApiColors.current

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Vertical Stepper Column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Surface(
                color = if (isCompleted) semantic.liveFg else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = CircleShape,
                border = BorderStroke(
                    width = 2.dp,
                    color = if (isCompleted) semantic.liveFg else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = step.code,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .height(94.dp)
                        .background(
                            if (isCompleted) semantic.liveFg.copy(alpha = 0.45f) else semantic.subtleBorder
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Step Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = if (isCompleted) semantic.liveFg.copy(alpha = 0.45f) else semantic.subtleBorder
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onToggle)
                .testTag("deploy_step_${step.id}")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(step.titleRes),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = step.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(step.descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = step.commandHint,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }

                    if (onActionClick != null) {
                        TextButton(
                            onClick = onActionClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("step_c1_open_server_btn")
                        ) {
                            Text(stringResource(R.string.nav_server))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
