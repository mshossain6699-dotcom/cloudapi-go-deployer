package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CloudProvider
import com.example.data.model.ContainerStatus
import com.example.data.model.GoBackendProject
import com.example.ui.components.SmartTextField
import com.example.ui.theme.LocalSemanticApiColors

@Composable
fun ProjectEditorDialog(
    initialProject: GoBackendProject?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        goVersion: String,
        dockerImage: String,
        provider: CloudProvider,
        baseUrl: String,
        itemsPath: String,
        containerStatus: ContainerStatus
    ) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialProject?.name.orEmpty()) }
    var goVersion by rememberSaveable { mutableStateOf(initialProject?.goVersion ?: "1.23") }
    var dockerImage by rememberSaveable { mutableStateOf(initialProject?.dockerImage.orEmpty()) }
    var provider by rememberSaveable { mutableStateOf(initialProject?.provider ?: CloudProvider.RENDER) }
    var baseUrl by rememberSaveable { mutableStateOf(initialProject?.baseUrl.orEmpty()) }
    var itemsPath by rememberSaveable { mutableStateOf(initialProject?.itemsPath ?: "/items") }
    var containerStatus by rememberSaveable {
        mutableStateOf(initialProject?.containerStatus ?: ContainerStatus.DOCKERFILE)
    }

    val semantic = LocalSemanticApiColors.current
    val goVersions = listOf("1.23", "1.22", "1.21")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(
                    if (initialProject == null) {
                        R.string.dialog_project_add_title
                    } else {
                        R.string.dialog_project_edit_title
                    }
                ),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                SmartTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.dialog_project_name_label),
                    placeholder = stringResource(R.string.dialog_project_name_placeholder),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.testTag("project_name_input")
                )

                // Go Version Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dialog_project_go_version),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        goVersions.forEach { ver ->
                            val selected = goVersion == ver
                            SelectChipPill(
                                text = "Go $ver",
                                selected = selected,
                                borderColor = semantic.subtleBorder,
                                onClick = { goVersion = ver }
                            )
                        }
                    }
                }

                // Containerization Status Picker with color-coded chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dialog_project_stage),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        ContainerStatus.entries.forEach { stage ->
                            val (stageBg, stageFg) = statusColors(stage)
                            val isSelected = containerStatus == stage
                            Surface(
                                color = if (isSelected) stageBg else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) stageFg else semantic.subtleBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { containerStatus = stage }
                                    .minimumInteractiveComponentSize()
                                    .testTag("dialog_stage_${stage.name.lowercase()}")
                            ) {
                                Text(
                                    text = stage.shortLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) stageFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                SmartTextField(
                    value = dockerImage,
                    onValueChange = { dockerImage = it },
                    label = stringResource(R.string.dialog_project_docker_label),
                    placeholder = stringResource(R.string.dialog_project_docker_placeholder),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = semantic.getFg
                        )
                    },
                    modifier = Modifier.testTag("project_docker_image_input")
                )

                // Cloud Provider Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dialog_project_provider),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        CloudProvider.entries.forEach { item ->
                            SelectChipPill(
                                text = item.displayName,
                                selected = provider == item,
                                borderColor = semantic.subtleBorder,
                                onClick = {
                                    provider = item
                                    if (baseUrl.isBlank()) {
                                        baseUrl = item.templateUrl
                                    }
                                }
                            )
                        }
                    }
                }

                SmartTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = stringResource(R.string.dialog_project_url_label),
                    placeholder = stringResource(R.string.dialog_project_url_placeholder),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.testTag("project_url_input")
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
                    modifier = Modifier.testTag("project_endpoint_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        goVersion,
                        dockerImage,
                        provider,
                        baseUrl,
                        itemsPath,
                        containerStatus
                    )
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_project_dialog_button")
            ) {
                Text(stringResource(R.string.dialog_project_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}

@Composable
private fun SelectChipPill(
    text: String,
    selected: Boolean,
    borderColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else borderColor
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
