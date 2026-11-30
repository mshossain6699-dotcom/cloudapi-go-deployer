package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AiModelCatalog
import com.example.data.model.AiModelOption
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPresetProvider
import com.example.data.model.ChatProviderConfig
import com.example.data.model.ChatSession
import com.example.data.model.CustomAiProviderEntry
import com.example.data.model.UploadedCodeFile
import com.example.ui.CloudApiUiState
import com.example.ui.components.SmartBrandTopBar
import com.example.ui.components.SmartTextField
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSemanticApiColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun ChatScreen(
    uiState: CloudApiUiState,
    onToggleTheme: () -> Unit,
    onSelectModelOption: (AiModelOption) -> Unit,
    onSaveChatConfig: (
        preset: ChatPresetProvider,
        endpointUrl: String,
        apiKey: String,
        modelName: String,
        systemPrompt: String
    ) -> Boolean,
    onSaveCustomAiProvider: (
        existingId: String?,
        providerName: String,
        modelId: String,
        endpointUrl: String,
        apiToken: String,
        isFreeToken: Boolean
    ) -> Boolean = { _, _, _, _, _, _ -> false },
    onActivateCustomAiProvider: (CustomAiProviderEntry) -> Unit = {},
    onDeleteCustomAiProvider: (String) -> Unit = {},
    onAttachCodeFile: (fileName: String, content: String) -> Unit,
    onRemoveAttachedFile: (fileId: String) -> Unit,
    onSendMessage: (String) -> Unit,
    onStartNewChat: () -> Unit,
    onLoadChatSession: (ChatSession) -> Unit,
    onDeleteChatSession: (String) -> Unit,
    onCopyCode: (String) -> Unit = {},
    openModelSheetTrigger: Boolean = false,
    openProviderTabTrigger: Boolean = false,
    openHistoryTrigger: Boolean = false,
    onConsumeSheetTriggers: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val chatConfig = uiState.chatConfig
    var showModelPickerDialog by rememberSaveable { mutableStateOf(false) }
    var initialDialogTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Models, 1 = Custom Free Token, 2 = Presets
    var showFileUploadDialog by rememberSaveable { mutableStateOf(false) }
    var showHistoryDialog by rememberSaveable { mutableStateOf(false) }
    var livePreviewHtml by remember { mutableStateOf<String?>(null) }
    var messageInput by rememberSaveable { mutableStateOf("") }

    val listState = rememberLazyListState()
    val semantic = LocalSemanticApiColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val clipboardManager = LocalClipboardManager.current

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottomPx > 0

    LaunchedEffect(openModelSheetTrigger, openProviderTabTrigger, openHistoryTrigger) {
        if (openProviderTabTrigger) {
            initialDialogTab = 1
            showModelPickerDialog = true
            onConsumeSheetTriggers()
        } else if (openModelSheetTrigger) {
            initialDialogTab = 0
            showModelPickerDialog = true
            onConsumeSheetTriggers()
        } else if (openHistoryTrigger) {
            showHistoryDialog = true
            onConsumeSheetTriggers()
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val (name, textContent) = readCodeFileFromUri(context, uri)
            onAttachCodeFile(name, textContent)
            showFileUploadDialog = false
        }
    }

    val totalChatItems = uiState.chatMessages.size + if (uiState.isChatSending) 1 else 0
    LaunchedEffect(totalChatItems, imeBottomPx) {
        if (totalChatItems > 0) {
            listState.animateScrollToItem(index = totalChatItems - 1, scrollOffset = 0)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Bar with Top-Left 3-Dot Sliding Drawer Trigger + History & New Chat buttons
        SmartBrandTopBar(
            isDarkTheme = uiState.isDarkTheme,
            connectionStatus = uiState.connectionStatus,
            onToggleTheme = onToggleTheme,
            trailingAction = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Chat History Button
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(
                            onClick = { showHistoryDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Chat History",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // New Chat Session Button
                    if (uiState.chatMessages.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, semantic.subtleBorder),
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(
                                onClick = onStartNewChat,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("new_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddComment,
                                    contentDescription = "New Chat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        )

        // Main Chat & Web Build Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.chatMessages.isEmpty()) {
                EmptyChatWebBuildWorkspace(
                    activeProviderName = chatConfig.activeProviderDisplayName,
                    activeModelName = chatConfig.activeModelDisplayName,
                    isFreeTokenActive = chatConfig.preset.isBuiltInFree || chatConfig.preset == ChatPresetProvider.CUSTOM_AI,
                    historyCount = uiState.chatSessions.size,
                    customProvidersCount = uiState.customAiProviders.size,
                    onQuickPrompt = { prompt ->
                        onSendMessage(prompt)
                    },
                    onOpenFileUpload = {
                        showFileUploadDialog = true
                    },
                    onOpenAddProvider = {
                        initialDialogTab = 1
                        showModelPickerDialog = true
                    },
                    onOpenHistory = {
                        showHistoryDialog = true
                    }
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.chatMessages,
                        key = { it.id }
                    ) { msg ->
                        ChatBubbleItem(
                            message = msg,
                            onPreviewHtml = { html ->
                                livePreviewHtml = html
                            },
                            onCopyText = { textToCopy ->
                                clipboardManager.setText(AnnotatedString(textToCopy))
                                onCopyCode("Code")
                            }
                        )
                    }

                    if (uiState.isChatSending) {
                        item(key = "ai_thinking_indicator") {
                            AiThinkingBubble(modelName = chatConfig.activeModelDisplayName)
                        }
                    }
                }
            }
        }

        // BOTTOM DOCK: ONLY Chat Box, Change Model, Customize Provider, and File Upload Option
        BottomChatComposerDock(
            messageInput = messageInput,
            onMessageChange = { messageInput = it },
            activeModelLabel = chatConfig.activeModelDisplayName,
            activeProviderLabel = chatConfig.activeProviderDisplayName,
            isFreeToken = chatConfig.preset.isBuiltInFree || chatConfig.preset == ChatPresetProvider.CUSTOM_AI,
            uploadedFiles = uiState.uploadedFiles,
            isChatSending = uiState.isChatSending,
            isKeyboardOpen = isKeyboardOpen,
            onOpenFileUpload = { showFileUploadDialog = true },
            onOpenChangeModel = {
                initialDialogTab = 0
                showModelPickerDialog = true
            },
            onOpenAddProvider = {
                initialDialogTab = 1
                showModelPickerDialog = true
            },
            onRemoveFile = onRemoveAttachedFile,
            onQuickWebBuildPrefix = {
                val prefix = "Build a complete, responsive HTML/CSS/JS web app for: "
                if (!messageInput.startsWith("Build a complete")) {
                    messageInput = prefix + messageInput
                }
            },
            onSend = {
                val canSend = (messageInput.isNotBlank() || uiState.uploadedFiles.isNotEmpty()) && !uiState.isChatSending
                if (canSend) {
                    val prompt = messageInput
                    messageInput = ""
                    onSendMessage(prompt)
                }
            }
        )
    }

    // Change Model, Custom AI Free Token & Add Provider Dialog
    if (showModelPickerDialog) {
        ChangeModelAndProviderDialog(
            initialTab = initialDialogTab,
            chatConfig = chatConfig,
            savedProviderKeys = uiState.providerKeys,
            customAiProviders = uiState.customAiProviders,
            activeGoServerUrl = uiState.config.normalizedBaseUrl,
            onSelectModel = { option ->
                onSelectModelOption(option)
                val hasKeyForPreset = option.preset.isBuiltInFree ||
                    !uiState.providerKeys[option.preset.name].isNullOrBlank() ||
                    (chatConfig.preset == option.preset && chatConfig.apiKey.isNotBlank())
                if (hasKeyForPreset) {
                    showModelPickerDialog = false
                }
            },
            onSaveCustomAiProvider = { existingId, providerName, modelId, endpointUrl, apiToken, isFreeToken ->
                val ok = onSaveCustomAiProvider(
                    existingId,
                    providerName,
                    modelId,
                    endpointUrl,
                    apiToken,
                    isFreeToken
                )
                if (ok) showModelPickerDialog = false
                ok
            },
            onActivateCustomAiProvider = { entry ->
                onActivateCustomAiProvider(entry)
                showModelPickerDialog = false
            },
            onDeleteCustomAiProvider = onDeleteCustomAiProvider,
            onSaveCustomConfig = { preset, url, key, model, sysPrompt ->
                val ok = onSaveChatConfig(preset, url, key, model, sysPrompt)
                if (ok) showModelPickerDialog = false
            },
            onDismiss = { showModelPickerDialog = false }
        )
    }

    // Chat History Dialog
    if (showHistoryDialog) {
        ChatHistoryDialog(
            sessions = uiState.chatSessions,
            activeSessionId = uiState.activeSessionId,
            onStartNewChat = {
                onStartNewChat()
                showHistoryDialog = false
            },
            onSelectSession = { session ->
                onLoadChatSession(session)
                showHistoryDialog = false
            },
            onDeleteSession = onDeleteChatSession,
            onDismiss = { showHistoryDialog = false }
        )
    }

    // Coding File Upload Dialog (Device Picker + Sample Coding Files)
    if (showFileUploadDialog) {
        CodingFileUploadDialog(
            onPickFromDevice = {
                documentPickerLauncher.launch(arrayOf("*/*"))
            },
            onAttachSampleFile = { fileName, content ->
                onAttachCodeFile(fileName, content)
                showFileUploadDialog = false
            },
            onPreviewUploadedHtml = { htmlContent ->
                showFileUploadDialog = false
                livePreviewHtml = htmlContent
            },
            onDismiss = { showFileUploadDialog = false }
        )
    }

    // Live Interactive Web Build Preview Dialog
    livePreviewHtml?.let { htmlSource ->
        LiveWebBuildPreviewDialog(
            htmlContent = htmlSource,
            onCopyHtml = {
                clipboardManager.setText(AnnotatedString(htmlSource))
                onCopyCode("HTML Web Build")
            },
            onDismiss = { livePreviewHtml = null }
        )
    }
}

@Composable
private fun AiThinkingBubble(modelName: String) {
    val semantic = LocalSemanticApiColors.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            shadowElevation = 1.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$modelName is writing answer...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BottomChatComposerDock(
    messageInput: String,
    onMessageChange: (String) -> Unit,
    activeModelLabel: String,
    activeProviderLabel: String,
    isFreeToken: Boolean,
    uploadedFiles: List<UploadedCodeFile>,
    isChatSending: Boolean,
    isKeyboardOpen: Boolean,
    onOpenFileUpload: () -> Unit,
    onOpenChangeModel: () -> Unit,
    onOpenAddProvider: () -> Unit,
    onRemoveFile: (String) -> Unit,
    onQuickWebBuildPrefix: () -> Unit,
    onSend: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val canSend = (messageInput.isNotBlank() || uploadedFiles.isNotEmpty()) && !isChatSending

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.subtleBorder),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (isKeyboardOpen) 6.dp else 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 14.dp,
                    vertical = if (isKeyboardOpen) 7.dp else 10.dp
                )
        ) {
            // Attached Coding Files Chips Row
            AnimatedVisibility(
                visible = uploadedFiles.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 2.dp)
                ) {
                    uploadedFiles.forEach { file ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Column {
                                    Text(
                                        text = file.fileName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${file.lineCount} lines • ${file.sizeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveFile(file.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove file",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Control Row: File Upload + Change Model + Add Provider (OpenRouter, etc.) + Web Build
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                // 1. File Upload Button
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenFileUpload)
                        .minimumInteractiveComponentSize()
                        .testTag("file_upload_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Upload coding file",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (uploadedFiles.isEmpty()) "File Upload" else "Files (${uploadedFiles.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 2. Change Model Selector Pill
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenChangeModel)
                        .minimumInteractiveComponentSize()
                        .testTag("change_model_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Change AI Model",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = activeModelLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isFreeToken) "FREE" else activeProviderLabel.uppercase().take(10),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 3. Add Provider (OpenRouter, Groq, etc.) Quick Pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenAddProvider)
                        .minimumInteractiveComponentSize()
                        .testTag("add_provider_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "Add Provider OpenRouter etc.",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Providers",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4. Quick Web Build Mode Chip
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, semantic.subtleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onQuickWebBuildPrefix)
                        .minimumInteractiveComponentSize()
                        .testTag("web_build_mode_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Web,
                            contentDescription = "Web Build Mode",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Web Build",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Chat Box Input + Send Button
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, semantic.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = onMessageChange,
                        placeholder = {
                            Text(
                                text = "Ask AI to build a web app, write code, or analyze uploaded files...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSend() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        color = if (canSend) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(46.dp)
                    ) {
                        IconButton(
                            onClick = onSend,
                            enabled = canSend,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_send_button")
                        ) {
                            if (isChatSending) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.chat_send_cd),
                                    tint = if (canSend) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatWebBuildWorkspace(
    activeProviderName: String,
    activeModelName: String,
    isFreeTokenActive: Boolean,
    historyCount: Int,
    customProvidersCount: Int = 0,
    onQuickPrompt: (String) -> Unit,
    onOpenFileUpload: () -> Unit,
    onOpenAddProvider: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val starterPrompts = listOf(
        "Build a complete modern Portfolio & Web App Builder landing page in HTML/CSS/JS with interactive cards" to "LIVE WEB BUILD",
        "Build a responsive Finance & Expense Tracker web app in a single HTML file with charts and dark mode" to "WEB APP",
        "Write a production Go REST API with /chat, /items, and Docker deployment configuration" to "GO BACKEND"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = semantic.liveBg,
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = semantic.liveFg,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (isFreeTokenActive) {
                        "Free AI Token Active • $activeModelName"
                    } else {
                        "$activeProviderName • $activeModelName"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = semantic.liveFg
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Live AI Chat, Web Build & Code Studio",
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Add any custom AI Free Token (OpenRouter, Groq, HuggingFace, GitHub, Cerebras, or custom URL). All chats save to History.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Action Row: Custom AI Free Token, Upload Code, & Chat History
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, semantic.subtleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenAddProvider)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Custom AI",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (customProvidersCount > 0) {
                            "$customProvidersCount custom tokens"
                        } else {
                            "Add any Free Token"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, semantic.subtleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenFileUpload)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Upload Code",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ".html .js .go .py",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, semantic.subtleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenHistory)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Chat History",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$historyCount saved chats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        starterPrompts.forEach { (prompt, badge) ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, semantic.subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onQuickPrompt(prompt) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onPreviewHtml: (String) -> Unit,
    onCopyText: (String) -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val htmlPreview = remember(message.text) { message.extractedHtmlPreview }

    val bubbleBg = when {
        message.isUser -> MaterialTheme.colorScheme.primary
        message.isError -> semantic.deleteBg
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val bubbleFg = when {
        message.isUser -> MaterialTheme.colorScheme.onPrimary
        message.isError -> semantic.deleteFg
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderStroke = when {
        message.isUser -> null
        message.isError -> BorderStroke(1.dp, semantic.deleteFg.copy(alpha = 0.5f))
        else -> BorderStroke(1.dp, semantic.subtleBorder)
    }

    Box(
        contentAlignment = alignment,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = bubbleBg,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.isUser) 20.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 20.dp
            ),
            border = borderStroke,
            shadowElevation = if (message.isUser) 2.dp else 1.dp,
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.attachedFiles.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        message.attachedFiles.forEach { file ->
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = bubbleFg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${file.fileName} (${file.lineCount} lines)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = bubbleFg
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bubbleFg
                )

                if (!message.isUser && !message.isError) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (htmlPreview != null) {
                            Button(
                                onClick = { onPreviewHtml(htmlPreview) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("preview_web_build_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Live Web Preview",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onCopyText(htmlPreview ?: message.text) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (htmlPreview != null) "Copy HTML" else "Copy",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (message.modelBadge.isNotBlank() && !message.isUser) {
                        Text(
                            text = message.modelBadge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = bubbleFg.copy(alpha = 0.7f)
                        )
                    }
                    message.latencyMs?.let { ms ->
                        Text(
                            text = "${ms}ms",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = bubbleFg.copy(alpha = 0.75f)
                        )
                    }
                    Text(
                        text = message.timestampLabel,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = bubbleFg.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

private data class QuickCustomEndpointTemplate(
    val label: String,
    val defaultProviderName: String,
    val endpointUrl: String,
    val defaultModel: String,
    val tokenHint: String,
    val requiresKey: Boolean = true
)

private val QuickCustomTemplates = listOf(
    QuickCustomEndpointTemplate(
        label = "OpenRouter Free",
        defaultProviderName = "My OpenRouter Free",
        endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "deepseek/deepseek-chat-v3-0324:free",
        tokenHint = "sk-or-v1-... (openrouter.ai/keys)"
    ),
    QuickCustomEndpointTemplate(
        label = "Groq Free",
        defaultProviderName = "My Groq Free",
        endpointUrl = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.3-70b-versatile",
        tokenHint = "gsk_... (console.groq.com)"
    ),
    QuickCustomEndpointTemplate(
        label = "GitHub Models",
        defaultProviderName = "GitHub Free AI",
        endpointUrl = "https://models.inference.ai.azure.com/chat/completions",
        defaultModel = "gpt-4o-mini",
        tokenHint = "ghp_... or github_pat_..."
    ),
    QuickCustomEndpointTemplate(
        label = "HuggingFace Free",
        defaultProviderName = "HuggingFace Free",
        endpointUrl = "https://router.huggingface.co/hf-inference/v1/chat/completions",
        defaultModel = "Qwen/Qwen2.5-Coder-32B-Instruct",
        tokenHint = "hf_... (huggingface.co/settings/tokens)"
    ),
    QuickCustomEndpointTemplate(
        label = "Cerebras Free",
        defaultProviderName = "Cerebras Free",
        endpointUrl = "https://api.cerebras.ai/v1/chat/completions",
        defaultModel = "llama-3.3-70b",
        tokenHint = "csk-... (cloud.cerebras.ai)"
    ),
    QuickCustomEndpointTemplate(
        label = "SambaNova Free",
        defaultProviderName = "SambaNova Free",
        endpointUrl = "https://api.sambanova.ai/v1/chat/completions",
        defaultModel = "Meta-Llama-3.3-70B-Instruct",
        tokenHint = "SambaNova API Key (cloud.sambanova.ai)"
    ),
    QuickCustomEndpointTemplate(
        label = "No-Key Free Endpoint",
        defaultProviderName = "Public Free AI",
        endpointUrl = "https://text.pollinations.ai/openai",
        defaultModel = "qwen-coder",
        tokenHint = "No token needed (or optional custom token)",
        requiresKey = false
    )
)

@Composable
private fun ChangeModelAndProviderDialog(
    initialTab: Int,
    chatConfig: ChatProviderConfig,
    savedProviderKeys: Map<String, String>,
    customAiProviders: List<CustomAiProviderEntry>,
    activeGoServerUrl: String,
    onSelectModel: (AiModelOption) -> Unit,
    onSaveCustomAiProvider: (
        existingId: String?,
        providerName: String,
        modelId: String,
        endpointUrl: String,
        apiToken: String,
        isFreeToken: Boolean
    ) -> Boolean,
    onActivateCustomAiProvider: (CustomAiProviderEntry) -> Unit,
    onDeleteCustomAiProvider: (String) -> Unit,
    onSaveCustomConfig: (
        preset: ChatPresetProvider,
        endpointUrl: String,
        apiKey: String,
        modelName: String,
        systemPrompt: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    // 0 = Models, 1 = Custom Free Token Builder, 2 = Preset Providers
    var activeTab by rememberSaveable { mutableIntStateOf(initialTab) }

    // State for Tab 1 (Custom AI Provider & Free Token Builder)
    var editingCustomId by rememberSaveable { mutableStateOf<String?>(null) }
    var customProviderName by rememberSaveable {
        mutableStateOf(chatConfig.customProviderName.ifBlank { "My Custom Free AI" })
    }
    var customEndpointUrl by rememberSaveable {
        mutableStateOf(
            if (chatConfig.preset == ChatPresetProvider.CUSTOM_AI) {
                chatConfig.endpointUrl
            } else {
                "https://openrouter.ai/api/v1/chat/completions"
            }
        )
    }
    var customModelId by rememberSaveable {
        mutableStateOf(
            if (chatConfig.preset == ChatPresetProvider.CUSTOM_AI) {
                chatConfig.modelName
            } else {
                "deepseek/deepseek-chat-v3-0324:free"
            }
        )
    }
    var customApiToken by rememberSaveable {
        mutableStateOf(
            if (chatConfig.preset == ChatPresetProvider.CUSTOM_AI) {
                chatConfig.apiKey
            } else {
                ""
            }
        )
    }
    var customIsFreeToken by rememberSaveable { mutableStateOf(true) }
    var showCustomToken by rememberSaveable { mutableStateOf(false) }

    // State for Tab 2 (Preset Providers)
    var selectedPreset by rememberSaveable { mutableStateOf(chatConfig.preset) }
    var endpointUrl by rememberSaveable { mutableStateOf(chatConfig.endpointUrl) }
    var apiKey by rememberSaveable { mutableStateOf(chatConfig.apiKey) }
    var modelName by rememberSaveable { mutableStateOf(chatConfig.modelName) }
    var systemPrompt by rememberSaveable { mutableStateOf(chatConfig.systemPrompt) }
    var showKey by rememberSaveable { mutableStateOf(false) }

    val semantic = LocalSemanticApiColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (activeTab) {
                                0 -> "Select AI Model & Free Tokens"
                                1 -> "Customize AI Provider & Free Token"
                                else -> "Preset AI Providers"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add any custom AI free token, endpoint URL, or model ID you want",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close"
                        )
                    }
                }

                // 3-Tab Segmented Switcher: [Models] | [+ Custom Token] | [Presets]
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val tabs = listOf(
                        Triple(0, "Models (${AiModelCatalog.models.size + customAiProviders.size})", Icons.Filled.AutoAwesome),
                        Triple(1, "Custom Token", Icons.Filled.Tune),
                        Triple(2, "Presets", Icons.Filled.Key)
                    )
                    tabs.forEach { (tabIdx, tabTitle, tabIcon) ->
                        val isSelected = activeTab == tabIdx
                        Surface(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = if (isSelected) null else BorderStroke(1.dp, semantic.subtleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeTab = tabIdx }
                                .testTag("provider_dialog_tab_$tabIdx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = tabTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        // TAB 0: Quick-Select Models + User's Saved Custom Free Tokens
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, semantic.subtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    editingCustomId = null
                                    activeTab = 1
                                }
                                .testTag("open_custom_free_token_builder_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Tune,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "+ Add Any AI Free Token / Custom Provider",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Customize provider name, free token, endpoint URL & model",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (customAiProviders.isNotEmpty()) {
                            Text(
                                text = "YOUR CUSTOM AI & FREE TOKENS (${customAiProviders.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            customAiProviders.forEach { customEntry ->
                                val isCurrentCustom = chatConfig.preset == ChatPresetProvider.CUSTOM_AI &&
                                    chatConfig.customProviderName.equals(customEntry.providerName, ignoreCase = true) &&
                                    chatConfig.modelName.equals(customEntry.modelId, ignoreCase = true)

                                Surface(
                                    color = if (isCurrentCustom) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isCurrentCustom) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onActivateCustomAiProvider(customEntry) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "${customEntry.providerName} • ${customEntry.modelId.substringAfterLast("/")}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Surface(
                                                    color = semantic.liveBg,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (customEntry.isFreeToken) "CUSTOM FREE" else "CUSTOM KEY",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JetBrainsMonoFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp
                                                        ),
                                                        color = semantic.liveFg,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${customEntry.endpointUrl} • ${customEntry.maskedTokenPreview}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    editingCustomId = customEntry.id
                                                    customProviderName = customEntry.providerName
                                                    customModelId = customEntry.modelId
                                                    customEndpointUrl = customEntry.endpointUrl
                                                    customApiToken = customEntry.apiToken
                                                    customIsFreeToken = customEntry.isFreeToken
                                                    activeTab = 1
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Tune,
                                                    contentDescription = "Edit custom provider",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCustomAiProvider(customEntry.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete custom provider",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "BUILT-IN FREE & PRESET MODELS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        AiModelCatalog.models.forEach { option ->
                            val isCurrent = chatConfig.customProviderName.isBlank() &&
                                chatConfig.modelName.equals(option.modelId, ignoreCase = true) &&
                                chatConfig.preset == option.preset
                            val hasKeyForPreset = option.preset.isBuiltInFree ||
                                !savedProviderKeys[option.preset.name].isNullOrBlank() ||
                                (chatConfig.preset == option.preset && chatConfig.apiKey.isNotBlank())

                            Surface(
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedPreset = option.preset
                                        endpointUrl = option.preset.defaultUrl
                                        modelName = option.modelId
                                        apiKey = when {
                                            option.preset.isBuiltInFree -> option.preset.defaultFreeToken
                                            !savedProviderKeys[option.preset.name].isNullOrBlank() ->
                                                savedProviderKeys[option.preset.name].orEmpty()
                                            chatConfig.preset == option.preset -> chatConfig.apiKey
                                            else -> ""
                                        }
                                        onSelectModel(option)
                                        if (!hasKeyForPreset) {
                                            activeTab = 2
                                        }
                                    }
                                    .testTag("model_option_${option.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = option.displayName,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                color = if (option.preset.isBuiltInFree || hasKeyForPreset) {
                                                    semantic.liveBg
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (!option.preset.isBuiltInFree && hasKeyForPreset) {
                                                        "${option.preset.displayName} • KEY READY"
                                                    } else {
                                                        option.badge
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp
                                                    ),
                                                    color = if (option.preset.isBuiltInFree || hasKeyForPreset) {
                                                        semantic.liveFg
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = option.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // TAB 1: Custom AI Provider & Free Token Builder
                        Text(
                            text = "1. Quick Template (or customize all fields below):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            QuickCustomTemplates.forEach { tpl ->
                                val isMatched = customEndpointUrl.equals(tpl.endpointUrl, ignoreCase = true)
                                Surface(
                                    color = if (isMatched) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (isMatched) null else BorderStroke(1.dp, semantic.subtleBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            customProviderName = tpl.defaultProviderName
                                            customEndpointUrl = tpl.endpointUrl
                                            customModelId = tpl.defaultModel
                                            customIsFreeToken = true
                                        }
                                ) {
                                    Text(
                                        text = tpl.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isMatched) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isMatched) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        SmartTextField(
                            value = customProviderName,
                            onValueChange = { customProviderName = it },
                            label = "Custom AI Provider Name",
                            placeholder = "e.g., My OpenRouter Free, HuggingFace, Custom AI",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            modifier = Modifier.testTag("custom_ai_provider_name_input")
                        )

                        SmartTextField(
                            value = customApiToken,
                            onValueChange = { customApiToken = it },
                            label = "AI Free Token / API Key (Optional for public URLs)",
                            placeholder = "Paste any free token (sk-..., gsk_..., hf_..., ghp_...) or leave blank",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { showCustomToken = !showCustomToken }) {
                                    Icon(
                                        imageVector = if (showCustomToken) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = null
                                    )
                                }
                            },
                            visualTransformation = if (showCustomToken) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            modifier = Modifier.testTag("custom_ai_token_input")
                        )

                        SmartTextField(
                            value = customModelId,
                            onValueChange = { customModelId = it },
                            label = "Model ID / Name",
                            placeholder = "e.g., deepseek/deepseek-r1:free, gpt-4o-mini, qwen-coder",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            modifier = Modifier.testTag("custom_ai_model_input")
                        )

                        // Quick Free Model ID Suggestions
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            val quickFreeModels = listOf(
                                "deepseek/deepseek-chat-v3-0324:free",
                                "deepseek/deepseek-r1:free",
                                "qwen/qwen-2.5-coder-32b-instruct:free",
                                "llama-3.3-70b-versatile",
                                "gpt-4o-mini",
                                "qwen-coder"
                            )
                            quickFreeModels.forEach { suggestedModel ->
                                Surface(
                                    color = if (customModelId == suggestedModel) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, semantic.subtleBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { customModelId = suggestedModel }
                                ) {
                                    Text(
                                        text = suggestedModel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        SmartTextField(
                            value = customEndpointUrl,
                            onValueChange = { customEndpointUrl = it },
                            label = "API Endpoint URL (OpenAI / Custom Compatible)",
                            placeholder = "https://openrouter.ai/api/v1/chat/completions",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.testTag("custom_ai_endpoint_input")
                        )

                        Button(
                            onClick = {
                                onSaveCustomAiProvider(
                                    editingCustomId,
                                    customProviderName,
                                    customModelId,
                                    customEndpointUrl,
                                    customApiToken,
                                    customIsFreeToken
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_custom_ai_provider_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (editingCustomId != null) {
                                    "Update & Activate Custom AI Token"
                                } else {
                                    "Save & Activate Custom Free Token"
                                }
                            )
                        }

                        if (customAiProviders.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Saved Custom AI Providers (${customAiProviders.size}):",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            customAiProviders.forEach { saved ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, semantic.subtleBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onActivateCustomAiProvider(saved) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${saved.providerName} • ${saved.modelId}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${saved.maskedTokenPreview} • ${saved.endpointUrl}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteCustomAiProvider(saved.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // TAB 2: Preset Providers (OpenRouter, Groq, GitHub Models, HuggingFace, Cerebras, Gemini, DeepSeek, etc.)
                        Text(
                            text = "1. Select Preset AI Provider:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            ChatPresetProvider.entries.forEach { preset ->
                                val isSelected = preset == selectedPreset
                                val hasSavedKey = preset.isBuiltInFree || !savedProviderKeys[preset.name].isNullOrBlank()
                                Surface(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = if (isSelected) null else BorderStroke(1.dp, semantic.subtleBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedPreset = preset
                                            endpointUrl = if (preset == ChatPresetProvider.CUSTOM_GO && activeGoServerUrl.isNotBlank()) {
                                                "$activeGoServerUrl/chat"
                                            } else {
                                                preset.defaultUrl
                                            }
                                            modelName = preset.defaultModel
                                            apiKey = when {
                                                preset.isBuiltInFree -> preset.defaultFreeToken
                                                !savedProviderKeys[preset.name].isNullOrBlank() ->
                                                    savedProviderKeys[preset.name].orEmpty()
                                                else -> ""
                                            }
                                        }
                                        .testTag("chat_preset_${preset.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (hasSavedKey) {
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

                        if (selectedPreset.popularModels.isNotEmpty()) {
                            Text(
                                text = "2. Popular Models for ${selectedPreset.displayName}:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                selectedPreset.popularModels.forEach { popularModel ->
                                    val isModelSelected = modelName.equals(popularModel, ignoreCase = true)
                                    Surface(
                                        color = if (isModelSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isModelSelected) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { modelName = popularModel }
                                    ) {
                                        Text(
                                            text = popularModel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = if (isModelSelected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isModelSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        SmartTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = "${selectedPreset.displayName} API Key / Free Token",
                            placeholder = selectedPreset.keyHint,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            visualTransformation = if (showKey) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            modifier = Modifier.testTag("chat_api_key_input")
                        )

                        SmartTextField(
                            value = modelName,
                            onValueChange = { modelName = it },
                            label = stringResource(R.string.chat_model_label),
                            placeholder = selectedPreset.defaultModel,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            modifier = Modifier.testTag("chat_model_input")
                        )

                        SmartTextField(
                            value = endpointUrl,
                            onValueChange = { endpointUrl = it },
                            label = stringResource(R.string.chat_endpoint_label),
                            placeholder = selectedPreset.defaultUrl,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.testTag("chat_endpoint_url_input")
                        )

                        Button(
                            onClick = {
                                onSaveCustomConfig(
                                    selectedPreset,
                                    endpointUrl,
                                    apiKey,
                                    modelName,
                                    systemPrompt
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_chat_config_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save & Activate ${selectedPreset.displayName}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatHistoryDialog(
    sessions: List<ChatSession>,
    activeSessionId: String?,
    onStartNewChat: () -> Unit,
    onSelectSession: (ChatSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Chat History (${sessions.size})",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Resume past AI conversations or start a new chat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Button(
                    onClick = onStartNewChat,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("start_new_chat_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddComment,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start New Chat Session")
                }

                if (sessions.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No saved chat history yet",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your conversations will automatically appear here as you chat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    sessions.forEach { session ->
                        val isActive = session.id == activeSessionId
                        Surface(
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isActive) MaterialTheme.colorScheme.primary else semantic.subtleBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSession(session) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${session.providerName} • ${session.modelName} • ${session.messages.size} msgs • ${session.updatedAtLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSession(session.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete chat session",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodingFileUploadDialog(
    onPickFromDevice: () -> Unit,
    onAttachSampleFile: (fileName: String, content: String) -> Unit,
    onPreviewUploadedHtml: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current
    val sampleFiles = remember {
        listOf(
            Triple(
                "index.html",
                "HTML5 Live Web Build Template",
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>Emerald SaaS Dashboard</title>
                  <style>
                    body { font-family: system-ui, sans-serif; margin: 0; background: #F4FBF7; color: #062C1E; padding: 20px; }
                    .hero { background: linear-gradient(135deg, #064E3B, #059669); color: white; padding: 24px; border-radius: 18px; }
                    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 12px; margin-top: 16px; }
                    .card { background: white; padding: 16px; border-radius: 14px; border: 1px solid #D1E7DD; }
                    .btn { background: #10B981; color: white; border: none; padding: 10px 16px; border-radius: 10px; font-weight: bold; cursor: pointer; }
                  </style>
                </head>
                <body>
                  <div class="hero">
                    <h2>Emerald Cloud Workspace</h2>
                    <p>Live Web Build generated inside CloudAPI Studio</p>
                    <button class="btn" onclick="alert('Deployment Triggered!')">Deploy Live</button>
                  </div>
                  <div class="grid">
                    <div class="card"><strong>99.98%</strong><p>API Uptime</p></div>
                    <div class="card"><strong>42ms</strong><p>Edge Latency</p></div>
                  </div>
                </body>
                </html>
                """.trimIndent()
            ),
            Triple(
                "main.go",
                "Go HTTP REST + Chat Handler",
                """
                package main

                import (
                    "encoding/json"
                    "net/http"
                    "os"
                )

                func main() {
                    mux := http.NewServeMux()
                    mux.HandleFunc("/items", func(w http.ResponseWriter, r *http.Request) {
                        w.Header().Set("Content-Type", "application/json")
                        json.NewEncoder(w).Encode(map[string]any{"status": "live", "items": []string{"CloudAPI", "Docker"}})
                    })
                    port := os.Getenv("PORT")
                    if port == "" { port = "8080" }
                    http.ListenAndServe(":"+port, mux)
                }
                """.trimIndent()
            ),
            Triple(
                "app.js",
                "Frontend Fetch & Web Component Script",
                """
                async function fetchCloudItems(apiUrl) {
                  const res = await fetch(apiUrl + '/items');
                  const data = await res.json();
                  console.log('Loaded items:', data);
                  return data;
                }
                """.trimIndent()
            ),
            Triple(
                "Dockerfile",
                "Multi-stage Go Alpine Container",
                """
                FROM golang:1.23-alpine AS builder
                WORKDIR /app
                COPY . .
                RUN CGO_ENABLED=0 GOOS=linux go build -o server .

                FROM alpine:3.20
                WORKDIR /app
                COPY --from=builder /app/server .
                EXPOSE 8080
                CMD ["./server"]
                """.trimIndent()
            )
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Upload Coding File",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Attach code from device or load a starter file",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Button(
                    onClick = onPickFromDevice,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_device_code_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Coding File from Device")
                }

                Text(
                    text = "Or Quick-Attach Starter Code File:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                sampleFiles.forEach { (fileName, subtitle, code) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, semantic.subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onAttachSampleFile(fileName, code) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = fileName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (fileName.endsWith(".html")) {
                                OutlinedButton(
                                    onClick = { onPreviewUploadedHtml(code) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Preview", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveWebBuildPreviewDialog(
    htmlContent: String,
    onCopyHtml: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalSemanticApiColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, semantic.subtleBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Web,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Live Web Build Preview",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "HTML5 • CSS3 • JavaScript Sandbox",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCopyHtml) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy HTML",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Preview"
                            )
                        }
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(
                            "https://localhost/",
                            htmlContent,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

private fun readCodeFileFromUri(context: Context, uri: Uri): Pair<String, String> {
    var displayName = "uploaded_code.txt"
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                val found = cursor.getString(nameIdx)
                if (!found.isNullOrBlank()) {
                    displayName = found
                }
            }
        }
    } catch (_: Exception) {
    }

    val content = try {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
            reader.readText().take(25_000)
        }.orEmpty()
    } catch (e: Exception) {
        "// Error reading file: ${e.localizedMessage}"
    }

    return displayName to content
}
