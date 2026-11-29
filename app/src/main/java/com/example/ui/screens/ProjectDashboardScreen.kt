package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CloudProvider
import com.example.data.model.ContainerStatus
import com.example.data.model.GoBackendProject
import com.example.data.model.ProjectFilter
import com.example.data.model.ProjectVisualStatus
import com.example.ui.CloudApiUiState
import com.example.ui.components.SmartBrandTopBar
import com.example.ui.components.SmartHeroCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun ProjectDashboardScreen(
    uiState: CloudApiUiState,
    onToggleTheme: () -> Unit,
    onFilterChange: (ProjectFilter) -> Unit,
    onSaveProject: (
        existingId: String?,
        name: String,
        goVersion: String,
        dockerImage: String,
        provider: CloudProvider,
        baseUrl: String,
        itemsPath: String,
        containerStatus: ContainerStatus
    ) -> Boolean,
    onUpdateStatus: (projectId: String, status: ContainerStatus) -> Unit,
    onDeleteProject: (projectId: String) -> Unit,
    onPingProject: (GoBackendProject) -> Unit,
    onOpenProjectApi: (GoBackendProject) -> Unit,
    onNavigateToDeploy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<GoBackendProject?>(null) }
    var deletingProject by remember { mutableStateOf<GoBackendProject?>(null) }

    val semantic = LocalSemanticApiColors.current
    val totalCount = uiState.projects.size
    val containerizedCount = uiState.projects.count { it.containerStatus.isContainerized }
    val deployedCount = uiState.projects.count { it.visualStatus == ProjectVisualStatus.DEPLOYED }
    val targetRate = if (totalCount == 0) 0f else containerizedCount.toFloat() / totalCount.toFloat()
    val animatedRate by animateFloatAsState(targetValue = targetRate, label = "container_rate")

    val filteredProjects by remember(uiState.projects, uiState.projectFilter) {
        derivedStateOf {
            when (uiState.projectFilter) {
                ProjectFilter.ALL -> uiState.projects
                ProjectFilter.DEPLOYED -> uiState.projects.filter {
                    it.visualStatus == ProjectVisualStatus.DEPLOYED
                }
                ProjectFilter.BUILDING -> uiState.projects.filter {
                    it.visualStatus == ProjectVisualStatus.BUILDING
                }
                ProjectFilter.FAILED -> uiState.projects.filter {
                    it.visualStatus == ProjectVisualStatus.FAILED
                }
                ProjectFilter.CONTAINERIZED -> uiState.projects.filter {
                    it.containerStatus.isContainerized
                }
                ProjectFilter.NEEDS_DOCKER -> uiState.projects.filter {
                    !it.containerStatus.isContainerized
                }
            }
        }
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
                top = 4.dp,
                bottom = 132.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "dashboard_section_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.dashboard_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (totalCount > 0) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_header_add_project_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.dashboard_add_cd),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.dashboard_add_project),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item(key = "dashboard_hero") {
                DashboardSummaryHero(
                    totalCount = totalCount,
                    containerizedCount = containerizedCount,
                    deployedCount = deployedCount,
                    containerizationRate = animatedRate
                )
            }

            if (totalCount > 0) {
                item(key = "container_breakdown") {
                    ContainerizationBreakdownCard(projects = uiState.projects)
                }

                item(key = "filter_bar") {
                    ProjectFilterRow(
                        selectedFilter = uiState.projectFilter,
                        onSelectFilter = onFilterChange
                    )
                }
            }

            if (uiState.projects.isEmpty()) {
                item(key = "empty_projects") {
                    EmptyDashboardCard(
                        onAddClick = { showCreateDialog = true },
                        onOpenDeployGuide = onNavigateToDeploy
                    )
                }
            } else if (filteredProjects.isEmpty()) {
                item(key = "empty_filter") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_empty_filter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(
                    items = filteredProjects,
                    key = { it.id }
                ) { project ->
                    val isActiveServer = uiState.config.isConfigured &&
                        project.baseUrl.isNotBlank() &&
                        uiState.config.normalizedBaseUrl.equals(
                            project.baseUrl.trimEnd('/'),
                            ignoreCase = true
                        )

                    GoProjectCard(
                        project = project,
                        isActiveServer = isActiveServer,
                        isPinging = uiState.pingingProjectId == project.id,
                        onSelectStage = { stage -> onUpdateStatus(project.id, stage) },
                        onPingClick = { onPingProject(project) },
                        onOpenApiClick = { onOpenProjectApi(project) },
                        onEditClick = { editingProject = project },
                        onDeleteClick = { deletingProject = project }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        ProjectEditorDialog(
            initialProject = null,
            onDismiss = { showCreateDialog = false },
            onSave = { name, goVer, dockerImg, provider, url, path, status ->
                val saved = onSaveProject(null, name, goVer, dockerImg, provider, url, path, status)
                if (saved) showCreateDialog = false
            }
        )
    }

    editingProject?.let { project ->
        ProjectEditorDialog(
            initialProject = project,
            onDismiss = { editingProject = null },
            onSave = { name, goVer, dockerImg, provider, url, path, status ->
                val saved = onSaveProject(project.id, name, goVer, dockerImg, provider, url, path, status)
                if (saved) editingProject = null
            }
        )
    }

    deletingProject?.let { project ->
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.dialog_project_delete_title)) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_project_delete_body, project.name),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(project.id)
                        deletingProject = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_project_button")
                ) {
                    Text(stringResource(R.string.dialog_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProject = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
fun ProjectVisualStatusChip(
    visualStatus: ProjectVisualStatus,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current
    val pulseTransition = rememberInfiniteTransition(label = "badge_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_pulse_alpha"
    )

    val (bgColor, fgColor, icon: ImageVector) = when (visualStatus) {
        ProjectVisualStatus.DEPLOYED ->
            Triple(semantic.liveBg, semantic.liveFg, Icons.Filled.CheckCircle)
        ProjectVisualStatus.BUILDING ->
            Triple(semantic.postBg, semantic.postFg, Icons.Filled.Build)
        ProjectVisualStatus.FAILED ->
            Triple(semantic.deleteBg, semantic.deleteFg, Icons.Filled.ErrorOutline)
        ProjectVisualStatus.READY ->
            Triple(semantic.getBg, semantic.getFg, Icons.Filled.Inventory2)
        ProjectVisualStatus.PENDING ->
            Triple(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Filled.Schedule
            )
    }

    val animateDot = visualStatus == ProjectVisualStatus.DEPLOYED ||
        visualStatus == ProjectVisualStatus.BUILDING

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(if (animateDot) pulseAlpha else 1f)
                    .clip(CircleShape)
                    .background(fgColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = visualStatus.label,
                color = fgColor,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DashboardSummaryHero(
    totalCount: Int,
    containerizedCount: Int,
    deployedCount: Int,
    containerizationRate: Float
) {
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
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Go • Docker • Cloud",
                            color = Color(0xFFD1FAE5),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.dashboard_container_rate),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color.White
                    )
                    Text(
                        text = "$containerizedCount of $totalCount containerized",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(64.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { containerizationRate },
                        strokeWidth = 6.dp,
                        strokeCap = StrokeCap.Round,
                        color = Color(0xFF6EE7B7),
                        trackColor = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = "${(containerizationRate * 100).toInt()}%",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SummaryBentoTile(
                    label = stringResource(R.string.dashboard_metric_total),
                    value = totalCount.toString(),
                    accentColor = Color(0xFFA7F3D0),
                    modifier = Modifier.weight(1f)
                )
                SummaryBentoTile(
                    label = stringResource(R.string.dashboard_metric_containerized),
                    value = containerizedCount.toString(),
                    accentColor = Color(0xFF5EEAD4),
                    modifier = Modifier.weight(1f)
                )
                SummaryBentoTile(
                    label = stringResource(R.string.dashboard_metric_deployed),
                    value = deployedCount.toString(),
                    accentColor = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryBentoTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD1FAE5),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ContainerizationBreakdownCard(projects: List<GoBackendProject>) {
    val semantic = LocalSemanticApiColors.current
    val total = projects.size.coerceAtLeast(1)

    val deployedCount = projects.count { it.visualStatus == ProjectVisualStatus.DEPLOYED }
    val buildingCount = projects.count { it.visualStatus == ProjectVisualStatus.BUILDING }
    val readyCount = projects.count { it.visualStatus == ProjectVisualStatus.READY }
    val failedCount = projects.count { it.visualStatus == ProjectVisualStatus.FAILED }
    val pendingCount = projects.count { it.visualStatus == ProjectVisualStatus.PENDING }

    val segments = listOf(
        Triple("Deployed", deployedCount, semantic.liveFg),
        Triple("Building", buildingCount, semantic.postFg),
        Triple("Image Ready", readyCount, semantic.getFg),
        Triple("Failed", failedCount, semantic.deleteFg),
        Triple("Source", pendingCount, MaterialTheme.colorScheme.outline)
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, semantic.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.dashboard_breakdown_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Multi-segment horizontal distribution bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                segments.forEach { (_, count, color) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat() / total.toFloat())
                                .fillMaxSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(color)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                segments.forEach { (label, count, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "$label ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectFilterRow(
    selectedFilter: ProjectFilter,
    onSelectFilter: (ProjectFilter) -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val filters = listOf(
        Triple(ProjectFilter.ALL, R.string.dashboard_filter_all, MaterialTheme.colorScheme.primary),
        Triple(ProjectFilter.DEPLOYED, R.string.dashboard_filter_deployed, semantic.liveFg),
        Triple(ProjectFilter.BUILDING, R.string.dashboard_filter_building, semantic.postFg),
        Triple(ProjectFilter.FAILED, R.string.dashboard_filter_failed, semantic.deleteFg),
        Triple(ProjectFilter.CONTAINERIZED, R.string.dashboard_filter_containerized, semantic.getFg),
        Triple(ProjectFilter.NEEDS_DOCKER, R.string.dashboard_filter_pending, MaterialTheme.colorScheme.outline)
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        filters.forEach { (filter, labelRes, dotColor) ->
            val selected = filter == selectedFilter
            Surface(
                color = if (selected) {
                    dotColor.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) dotColor else semantic.subtleBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectFilter(filter) }
                    .minimumInteractiveComponentSize()
                    .testTag("dashboard_filter_${filter.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    if (filter != ProjectFilter.ALL) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GoProjectCard(
    project: GoBackendProject,
    isActiveServer: Boolean,
    isPinging: Boolean,
    onSelectStage: (ContainerStatus) -> Unit,
    onPingClick: () -> Unit,
    onOpenApiClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val visualStatus = project.visualStatus

    val cardBorderColor = when {
        isActiveServer -> MaterialTheme.colorScheme.primary
        visualStatus == ProjectVisualStatus.DEPLOYED -> semantic.liveFg.copy(alpha = 0.4f)
        visualStatus == ProjectVisualStatus.BUILDING -> semantic.postFg.copy(alpha = 0.4f)
        visualStatus == ProjectVisualStatus.FAILED -> semantic.deleteFg.copy(alpha = 0.5f)
        else -> semantic.subtleBorder
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isActiveServer) 1.5.dp else 1.dp,
            color = cardBorderColor
        ),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            // Top Row: Project Name + Color-Coded Status Badge + Actions
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActiveServer) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_active_badge),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Color-coded status chip + metadata pills
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        ProjectVisualStatusChip(
                            visualStatus = visualStatus,
                            modifier = Modifier.testTag("status_badge_${project.id}")
                        )
                        MetaPill(text = "Go ${project.goVersion}")
                        MetaPill(text = project.provider.displayName)
                    }
                }

                Row {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_project_${project.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.dashboard_edit_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_project_${project.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.dashboard_delete_cd),
                            tint = semantic.deleteFg,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Docker Image & Endpoint Details
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = semantic.getFg,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = project.dockerImage.ifBlank {
                                stringResource(R.string.dashboard_no_image)
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudQueue,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (project.baseUrl.isNotBlank()) {
                                "${project.hostLabel}${project.itemsPath}"
                            } else {
                                stringResource(R.string.dashboard_no_url)
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Interactive Color-Coded Status Chip Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_stage_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    project.lastPingSuccess?.let { ok ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) semantic.liveFg else semantic.deleteFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = buildString {
                                    project.lastPingStatusCode?.let { append("HTTP $it") }
                                        ?: append(if (ok) "OK" else "ERR")
                                    project.lastPingLatencyMs?.let { append(" • ${it}ms") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ok) semantic.liveFg else semantic.deleteFg
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ContainerStatus.pipelineStages.forEach { stage ->
                        val active = stage == project.containerStatus
                        val (stageBg, stageFg) = statusColors(stage)

                        Surface(
                            color = if (active) stageBg else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) stageFg else semantic.subtleBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectStage(stage) }
                                .minimumInteractiveComponentSize()
                                .testTag("stage_${project.id}_${stage.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) stageFg else stageFg.copy(alpha = 0.65f)
                                        )
                                )
                                Text(
                                    text = stage.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = if (active) {
                                        stageFg
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Action Row: Real Ping + Open API
            if (project.baseUrl.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onPingClick,
                        enabled = !isPinging,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("ping_project_${project.id}")
                    ) {
                        if (isPinging) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.NetworkPing,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dashboard_ping_btn))
                    }

                    Button(
                        onClick = onOpenApiClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("open_api_project_${project.id}")
                    ) {
                        Text(stringResource(R.string.dashboard_open_api_btn))
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyDashboardCard(
    onAddClick: () -> Unit,
    onOpenDeployGuide: () -> Unit
) {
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
                .padding(26.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(58.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.dashboard_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.dashboard_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_dashboard_add_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.dashboard_add_project))
            }
            TextButton(
                onClick = onOpenDeployGuide,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("empty_dashboard_guide_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.dashboard_open_deploy_guide))
            }
        }
    }
}

@Composable
internal fun statusColors(status: ContainerStatus): Pair<Color, Color> {
    val semantic = LocalSemanticApiColors.current
    return when (status) {
        ContainerStatus.DEPLOYED -> semantic.liveBg to semantic.liveFg
        ContainerStatus.BUILDING, ContainerStatus.DOCKERFILE -> semantic.postBg to semantic.postFg
        ContainerStatus.FAILED -> semantic.deleteBg to semantic.deleteFg
        ContainerStatus.IMAGE_BUILT -> semantic.getBg to semantic.getFg
        ContainerStatus.SOURCE ->
            MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
}
