package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CloudProvider
import com.example.data.model.ConnectionStatus
import com.example.data.model.HttpMethod
import com.example.ui.AppDestination
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun AtmosphereBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val tintTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
    val tintBottom = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tintTop, Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.06f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.9f, size.height * 0.06f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tintBottom, Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.88f),
                        radius = size.width * 0.7f
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.1f, size.height * 0.88f)
                )
            }
    ) {
        content()
    }
}

val LocalOpenDrawerMenu = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun SmartBrandTopBar(
    isDarkTheme: Boolean,
    connectionStatus: ConnectionStatus,
    onToggleTheme: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current
    val openMenuAction = onOpenMenu ?: LocalOpenDrawerMenu.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (openMenuAction != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = openMenuAction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_left_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Open Menu",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Hub,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.4).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val subtitleColor = when (connectionStatus) {
                    is ConnectionStatus.Connected -> semantic.liveFg
                    is ConnectionStatus.Error -> semantic.deleteFg
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val subtitleText = when (connectionStatus) {
                    is ConnectionStatus.Connected -> "${if (connectionStatus.isHttps) "HTTPS" else "HTTP"} • ${connectionStatus.latencyMs}ms"
                    is ConnectionStatus.Checking -> stringResource(R.string.status_checking)
                    is ConnectionStatus.Error -> stringResource(R.string.status_error)
                    is ConnectionStatus.NotConfigured -> "AI Chat • Web Build • Coding"
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (trailingAction != null) {
                trailingAction()
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = CircleShape,
                border = BorderStroke(1.dp, semantic.subtleBorder),
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = stringResource(R.string.theme_toggle_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SmartHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = semantic.heroCardBg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF064E3B),
                            Color(0xFF047857),
                            Color(0xFF059669)
                        )
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF6EE7B7).copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.12f),
                            radius = size.width * 0.65f
                        ),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.92f, size.height * 0.12f)
                    )
                }
        ) {
            content()
        }
    }
}

@Composable
fun FloatingPillNavBar(
    currentDestination: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f),
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            modifier = Modifier
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.14f)
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                AppDestination.entries.forEach { dest ->
                    val selected = dest == currentDestination
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        label = "nav_pill_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "nav_pill_fg"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(pillColor)
                            .clickable { onSelect(dest) }
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 10.dp)
                            .testTag("nav_${dest.routeId}")
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.labelRes),
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(dest.labelRes),
                                color = contentColor,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val semantic = LocalSemanticApiColors.current

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = semantic.subtleBorder
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun HttpMethodBadge(
    method: HttpMethod,
    onDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current
    val (bg, fg, label) = when {
        onDarkSurface && method == HttpMethod.GET ->
            Triple(Color(0xFF0C4A6E).copy(alpha = 0.7f), Color(0xFF38BDF8), "GET")
        onDarkSurface && method == HttpMethod.POST ->
            Triple(Color(0xFF78350F).copy(alpha = 0.7f), Color(0xFFFBBF24), "POST")
        onDarkSurface && method == HttpMethod.DELETE ->
            Triple(Color(0xFF881337).copy(alpha = 0.7f), Color(0xFFFB7185), "DEL")
        method == HttpMethod.GET -> Triple(semantic.getBg, semantic.getFg, "GET")
        method == HttpMethod.POST -> Triple(semantic.postBg, semantic.postFg, "POST")
        else -> Triple(semantic.deleteBg, semantic.deleteFg, "DEL")
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ConnectionStatusBadge(
    status: ConnectionStatus,
    onDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    when (status) {
        is ConnectionStatus.NotConfigured -> {
            StatusPill(
                bg = if (onDarkSurface) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                fg = if (onDarkSurface) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                text = stringResource(R.string.status_not_configured),
                leading = {
                    Icon(
                        imageVector = Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = if (onDarkSurface) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                },
                modifier = modifier
            )
        }
        is ConnectionStatus.Checking -> {
            StatusPill(
                bg = if (onDarkSurface) Color(0xFF0C4A6E).copy(alpha = 0.65f) else semantic.getBg,
                fg = if (onDarkSurface) Color(0xFF7DD3FC) else semantic.getFg,
                text = stringResource(R.string.status_checking),
                leading = {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        tint = if (onDarkSurface) Color(0xFF7DD3FC) else semantic.getFg,
                        modifier = Modifier
                            .size(14.dp)
                            .alpha(pulseAlpha)
                    )
                },
                modifier = modifier
            )
        }
        is ConnectionStatus.Connected -> {
            val fg = if (onDarkSurface) Color(0xFF34D399) else semantic.liveFg
            val bg = if (onDarkSurface) Color(0xFF064E3B).copy(alpha = 0.7f) else semantic.liveBg
            val label = if (status.isHttps) {
                stringResource(R.string.status_https_connected)
            } else {
                stringResource(R.string.status_http_connected)
            }
            StatusPill(
                bg = bg,
                fg = fg,
                text = "$label • ${stringResource(R.string.status_latency_ms, status.latencyMs)}",
                leading = {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(fg)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (status.isHttps) Icons.Filled.Lock else Icons.Filled.Public,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(13.dp)
                    )
                },
                modifier = modifier
            )
        }
        is ConnectionStatus.Error -> {
            val fg = if (onDarkSurface) Color(0xFFFB7185) else semantic.deleteFg
            val bg = if (onDarkSurface) Color(0xFF881337).copy(alpha = 0.65f) else semantic.deleteBg
            val codeSuffix = status.statusCode?.let { " ($it)" }.orEmpty()
            StatusPill(
                bg = bg,
                fg = fg,
                text = stringResource(R.string.status_error) + codeSuffix,
                leading = {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(14.dp)
                    )
                },
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StatusPill(
    bg: Color,
    fg: Color,
    text: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            leading()
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProviderTemplateChips(
    selectedUrl: String = "",
    onSelectProvider: (CloudProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        CloudProvider.entries.forEach { provider ->
            val isSelected = selectedUrl.contains(provider.domainSuffix, ignoreCase = true)
            Surface(
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectProvider(provider) }
                    .minimumInteractiveComponentSize()
                    .testTag("provider_chip_${provider.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (provider == CloudProvider.LOCAL) {
                            Icons.Outlined.Terminal
                        } else {
                            Icons.Filled.CloudQueue
                        },
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = provider.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CopyableCodeCard(
    title: String,
    languageBadge: String,
    code: String,
    onCopyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticApiColors.current

    Surface(
        color = semantic.codeSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(semantic.codeHeader)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Minimal macOS-inspired window dots
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFB7185).copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFBBF24).copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399).copy(alpha = 0.85f))
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = title,
                        color = Color(0xFFF8FAFC),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = languageBadge,
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCopyClick)
                        .minimumInteractiveComponentSize()
                        .testTag("copy_code_${title.lowercase().replace(".", "_")}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.deploy_copy_btn),
                            color = Color(0xFFE2E8F0),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    text = code,
                    color = Color(0xFFE2E8F0),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}
