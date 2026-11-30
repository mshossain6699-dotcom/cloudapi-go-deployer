package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CloudDeploymentConfig
import com.example.data.model.DeployExecutionResult
import com.example.data.model.DeployPlatform
import com.example.data.model.HttpMethod
import com.example.ui.components.HttpMethodBadge
import com.example.ui.components.SmartTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun CloudDeploymentConfigCard(
    config: CloudDeploymentConfig,
    isDeploying: Boolean,
    deployResult: DeployExecutionResult?,
    onSelectPlatform: (DeployPlatform) -> Unit,
    onSaveCredentials: (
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
    onOpenApiKeySettings: () -> Unit = {},
    onCopySnippet: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedPlatform = config.selectedPlatform
    val storedApiKey = config.tokenFor(selectedPlatform)
    val hasStoredKey = storedApiKey.isNotBlank()

    var currentStep by rememberSaveable { mutableIntStateOf(0) } // 0..3
    var targetId by rememberSaveable(selectedPlatform) {
        mutableStateOf(config.targetFor(selectedPlatform))
    }
    var dockerImage by rememberSaveable {
        mutableStateOf(config.dockerImage)
    }
    var goVersion by rememberSaveable { mutableStateOf("1.23") }
    var containerPort by rememberSaveable { mutableStateOf("8080") }

    LaunchedEffect(
        selectedPlatform,
        config.renderServiceId,
        config.flyAppName,
        config.railwayServiceId,
        config.dockerImage
    ) {
        val savedTarget = config.targetFor(selectedPlatform)
        if (targetId.isBlank() && savedTarget.isNotBlank()) {
            targetId = savedTarget
        }
        if (dockerImage.isBlank() && config.dockerImage.isNotBlank()) {
            dockerImage = config.dockerImage
        }
    }

    val semantic = LocalSemanticApiColors.current
    val clipboard = LocalClipboardManager.current
    val stepTitles = listOf("Platform", "Container", "Target", "Deploy")

    val canAdvanceFromStep = when (currentStep) {
        0 -> hasStoredKey
        1 -> dockerImage.isNotBlank()
        2 -> targetId.isNotBlank()
        else -> hasStoredKey && targetId.isNotBlank() && dockerImage.isNotBlank()
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.subtleBorder),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_deployment_wizard_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(18.dp)
        ) {
            // Wizard Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Go Container Deploy Wizard",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Step ${currentStep + 1} of 4 • ${selectedPlatform.displayName} (${selectedPlatform.apiHostLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HttpMethodBadge(HttpMethod.POST)
            }

            // 4-Step Progress Indicator Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                stepTitles.forEachIndexed { idx, label ->
                    val isActive = idx == currentStep
                    val isDone = idx < currentStep || (idx == 0 && hasStoredKey && currentStep > 0)
                    Surface(
                        color = when {
                            isActive -> MaterialTheme.colorScheme.primary
                            isDone -> semantic.liveBg
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = if (isActive) null else BorderStroke(1.dp, semantic.subtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { currentStep = idx }
                            .testTag("wizard_step_tab_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = semantic.liveFg,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = "${idx + 1}.$label",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.onPrimary
                                    isDone -> semantic.liveFg
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Animated Step Body
            AnimatedContent(targetState = currentStep, label = "wizard_step_content") { step ->
                when (step) {
                    0 -> WizardStepPlatformAndKey(
                        config = config,
                        selectedPlatform = selectedPlatform,
                        hasStoredKey = hasStoredKey,
                        storedKeyPreview = maskTokenPreview(storedApiKey),
                        onSelectPlatform = onSelectPlatform,
                        onOpenApiKeySettings = onOpenApiKeySettings
                    )

                    1 -> WizardStepGoContainer(
                        dockerImage = dockerImage,
                        goVersion = goVersion,
                        containerPort = containerPort,
                        onDockerImageChange = { dockerImage = it },
                        onGoVersionChange = { goVersion = it },
                        onPortChange = { containerPort = it },
                        onCopyBuildCmd = { cmd ->
                            clipboard.setText(AnnotatedString(cmd))
                            onCopySnippet("Docker Build Command")
                        }
                    )

                    2 -> WizardStepServiceTarget(
                        platform = selectedPlatform,
                        targetId = targetId,
                        onTargetIdChange = { targetId = it },
                        onSaveTarget = {
                            onSaveCredentials(selectedPlatform, storedApiKey, targetId, dockerImage)
                        }
                    )

                    else -> WizardStepReviewAndDeploy(
                        platform = selectedPlatform,
                        hasStoredKey = hasStoredKey,
                        dockerImage = dockerImage,
                        containerPort = containerPort,
                        targetId = targetId,
                        isDeploying = isDeploying,
                        deployResult = deployResult,
                        onOpenApiKeySettings = onOpenApiKeySettings,
                        onInitiateDeploy = {
                            onInitiateDeploy(selectedPlatform, storedApiKey, targetId, dockerImage)
                        }
                    )
                }
            }

            // Wizard Footer Navigation (Back / Next)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep -= 1 },
                        enabled = !isDeploying,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("wizard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back")
                    }
                }

                if (currentStep < 3) {
                    Button(
                        onClick = {
                            if (currentStep == 2) {
                                onSaveCredentials(selectedPlatform, storedApiKey, targetId, dockerImage)
                            }
                            currentStep += 1
                        },
                        enabled = canAdvanceFromStep,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("wizard_next_button")
                    ) {
                        Text(
                            text = if (!hasStoredKey && currentStep == 0) {
                                "Add API Key in Settings First"
                            } else {
                                "Next: ${stepTitles[currentStep + 1]}"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (canAdvanceFromStep) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepPlatformAndKey(
    config: CloudDeploymentConfig,
    selectedPlatform: DeployPlatform,
    hasStoredKey: Boolean,
    storedKeyPreview: String,
    onSelectPlatform: (DeployPlatform) -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Choose your cloud platform for containerized Go deployment:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Platform Cards Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DeployPlatform.entries.forEach { platform ->
                val isSelected = platform == selectedPlatform
                val keyReady = config.tokenFor(platform).isNotBlank()
                val tierLabel = when (platform) {
                    DeployPlatform.RENDER -> "Free Tier"
                    DeployPlatform.FLY_IO -> "Edge VM"
                    DeployPlatform.RAILWAY -> "Trial"
                }

                Surface(
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPlatform(platform) }
                        .testTag("deploy_provider_${platform.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = platform.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1
                            )
                            if (keyReady) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Key Saved",
                                    tint = semantic.liveFg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = tierLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Settings API Key Verification Banner
        Surface(
            color = if (hasStoredKey) semantic.liveBg.copy(alpha = 0.65f) else semantic.postBg.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (hasStoredKey) semantic.liveFg.copy(alpha = 0.4f) else semantic.postFg.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hasStoredKey) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (hasStoredKey) semantic.liveFg else semantic.postFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasStoredKey) {
                                "${selectedPlatform.displayName} API Key Loaded from Settings"
                            } else {
                                "${selectedPlatform.displayName} API Key Required in Settings"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (hasStoredKey) semantic.liveFg else semantic.postFg
                        )
                        Text(
                            text = if (hasStoredKey) {
                                "Stored Token: $storedKeyPreview"
                            } else {
                                "Store your ${selectedPlatform.displayName} API key in Settings before proceeding to Step 2."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenApiKeySettings,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_open_api_key_settings_button")
                ) {
                    Icon(
                        imageVector = if (hasStoredKey) Icons.Filled.Settings else Icons.Filled.Key,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasStoredKey) {
                            "Manage ${selectedPlatform.displayName} Key in Settings"
                        } else {
                            "Store ${selectedPlatform.displayName} API Key in Settings"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardStepGoContainer(
    dockerImage: String,
    goVersion: String,
    containerPort: String,
    onDockerImageChange: (String) -> Unit,
    onGoVersionChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onCopyBuildCmd: (String) -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val cleanedImage = dockerImage.trim().ifBlank { "ghcr.io/user/go-items-api:latest" }
    val buildCmd = "docker build --build-arg GO_VERSION=$goVersion -t $cleanedImage . && docker push $cleanedImage"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Configure your containerized Go image and runtime port:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SmartTextField(
            value = dockerImage,
            onValueChange = onDockerImageChange,
            label = stringResource(R.string.deploy_docker_image_label),
            placeholder = stringResource(R.string.deploy_docker_image_placeholder),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.testTag("deploy_docker_image_input")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SmartTextField(
                value = goVersion,
                onValueChange = onGoVersionChange,
                label = "Go Version",
                placeholder = "1.23",
                modifier = Modifier.weight(1f)
            )
            SmartTextField(
                value = containerPort,
                onValueChange = onPortChange,
                label = "Expose Port",
                placeholder = "8080",
                modifier = Modifier.weight(1f)
            )
        }

        // Generated Build & Push Command Box
        Surface(
            color = semantic.codeSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buildCmd,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onCopyBuildCmd(buildCmd) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy build command",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepServiceTarget(
    platform: DeployPlatform,
    targetId: String,
    onTargetIdChange: (String) -> Unit,
    onSaveTarget: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Enter your ${platform.displayName} service identifier so CloudAPI can trigger live deploys:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SmartTextField(
            value = targetId,
            onValueChange = onTargetIdChange,
            label = platform.targetLabel,
            placeholder = platform.targetPlaceholder,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.testTag("deploy_target_id_input")
        )

        OutlinedButton(
            onClick = onSaveTarget,
            enabled = targetId.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_deploy_token_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save ${platform.displayName} Target Config")
        }
    }
}

@Composable
private fun WizardStepReviewAndDeploy(
    platform: DeployPlatform,
    hasStoredKey: Boolean,
    dockerImage: String,
    containerPort: String,
    targetId: String,
    isDeploying: Boolean,
    deployResult: DeployExecutionResult?,
    onOpenApiKeySettings: () -> Unit,
    onInitiateDeploy: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Text(
                    text = "Pre-Deploy Summary",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                SummaryRow("Cloud Platform", "${platform.displayName} (${platform.apiHostLabel})")
                SummaryRow(
                    "Settings API Key",
                    if (hasStoredKey) "Verified & Loaded ✓" else "Missing — Set in Settings",
                    valueColor = if (hasStoredKey) semantic.liveFg else semantic.deleteFg
                )
                SummaryRow("Go Docker Image", "$dockerImage (:$containerPort)")
                SummaryRow("Target Service", targetId.ifBlank { "Not configured" })
            }
        }

        if (!hasStoredKey) {
            OutlinedButton(
                onClick = onOpenApiKeySettings,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Configure API Key in Settings")
            }
        }

        Button(
            onClick = onInitiateDeploy,
            enabled = !isDeploying && hasStoredKey && targetId.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("initiate_cloud_deploy_button")
        ) {
            if (isDeploying) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.deploy_initiating))
            } else {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Launch Live Deploy to ${platform.displayName}")
            }
        }

        deployResult?.let { result ->
            DeployExecutionResultBox(result = result)
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun maskTokenPreview(token: String): String {
    val cleaned = token.trim()
    if (cleaned.isEmpty()) return "Not set"
    if (cleaned.length <= 8) return "••••••••"
    return "${cleaned.take(4)}••••••••${cleaned.takeLast(4)}"
}

@Composable
private fun DeployExecutionResultBox(result: DeployExecutionResult) {
    val semantic = LocalSemanticApiColors.current
    val accent = if (result.isSuccess) semantic.liveFg else semantic.deleteFg

    Surface(
        color = semantic.codeSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deploy_execution_result_box")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (result.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${result.platform.displayName} • ${stringResource(R.string.deploy_result_title)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                Text(
                    text = "${result.statusCode?.let { "HTTP $it • " }.orEmpty()}${result.latencyMs}ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            Text(
                text = result.endpointUrl,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = result.responseSummary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = Color(0xFFE2E8F0)
                )
            }
        }
    }
}
