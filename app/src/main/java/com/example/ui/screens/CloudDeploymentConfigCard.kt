package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.RocketLaunch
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
    modifier: Modifier = Modifier
) {
    val selectedPlatform = config.selectedPlatform
    var apiToken by rememberSaveable(selectedPlatform) {
        mutableStateOf(config.tokenFor(selectedPlatform))
    }
    var targetId by rememberSaveable(selectedPlatform) {
        mutableStateOf(config.targetFor(selectedPlatform))
    }
    var dockerImage by rememberSaveable {
        mutableStateOf(config.dockerImage)
    }
    var showToken by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(
        selectedPlatform,
        config.renderApiToken,
        config.renderServiceId,
        config.flyApiToken,
        config.flyAppName,
        config.railwayApiToken,
        config.railwayServiceId,
        config.dockerImage
    ) {
        val savedToken = config.tokenFor(selectedPlatform)
        if (apiToken.isBlank() && savedToken.isNotBlank()) {
            apiToken = savedToken
        }
        val savedTarget = config.targetFor(selectedPlatform)
        if (targetId.isBlank() && savedTarget.isNotBlank()) {
            targetId = savedTarget
        }
        if (dockerImage.isBlank() && config.dockerImage.isNotBlank()) {
            dockerImage = config.dockerImage
        }
    }

    val semantic = LocalSemanticApiColors.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.subtleBorder),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_deployment_config_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(20.dp)
        ) {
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
                            text = stringResource(R.string.deploy_live_config_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = selectedPlatform.apiHostLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                HttpMethodBadge(HttpMethod.POST)
            }

            Text(
                text = stringResource(R.string.deploy_live_config_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Provider Selector Row (Render / Fly.io / Railway)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.deploy_select_provider),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        DeployPlatform.entries.forEach { platform ->
                            val isSelected = platform == selectedPlatform
                            val hasSavedToken = config.tokenFor(platform).isNotBlank()
                            Surface(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectPlatform(platform) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("deploy_provider_${platform.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = platform.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1
                                    )
                                    if (hasSavedToken) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                semantic.liveFg
                                            },
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Masked API Token Input
            SmartTextField(
                value = apiToken,
                onValueChange = { apiToken = it },
                label = stringResource(R.string.deploy_api_token_label, selectedPlatform.displayName),
                placeholder = selectedPlatform.tokenPlaceholder,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { showToken = !showToken },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_deploy_token_visibility")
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
                modifier = Modifier.testTag("deploy_api_token_input")
            )

            // Target Service ID / App Name Input
            SmartTextField(
                value = targetId,
                onValueChange = { targetId = it },
                label = selectedPlatform.targetLabel,
                placeholder = selectedPlatform.targetPlaceholder,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                modifier = Modifier.testTag("deploy_target_id_input")
            )

            // Docker Image Tag Input
            SmartTextField(
                value = dockerImage,
                onValueChange = { dockerImage = it },
                label = stringResource(R.string.deploy_docker_image_label),
                placeholder = stringResource(R.string.deploy_docker_image_placeholder),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Inventory2,
                        contentDescription = null,
                        tint = semantic.getFg
                    )
                },
                modifier = Modifier.testTag("deploy_docker_image_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        onSaveCredentials(selectedPlatform, apiToken, targetId, dockerImage)
                    },
                    enabled = !isDeploying,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_deploy_token_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.deploy_save_token_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        onInitiateDeploy(selectedPlatform, apiToken, targetId, dockerImage)
                    },
                    enabled = !isDeploying,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("initiate_cloud_deploy_button")
                ) {
                    if (isDeploying) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.deploy_initiating),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.deploy_initiate_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            deployResult?.let { result ->
                DeployExecutionResultBox(result = result)
            }
        }
    }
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
                        imageVector = if (result.isSuccess) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.Error
                        },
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
