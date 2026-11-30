package com.example.data.model

import androidx.annotation.StringRes

enum class CloudProvider(
    val displayName: String,
    val templateUrl: String,
    val domainSuffix: String
) {
    RENDER("Render", "https://your-app.onrender.com", ".onrender.com"),
    FLY_IO("Fly.io", "https://your-app.fly.dev", ".fly.dev"),
    RAILWAY("Railway", "https://your-app.up.railway.app", ".up.railway.app"),
    LOCAL("Local", "http://10.0.2.2:8080", "10.0.2.2")
}

data class ApiConfig(
    val baseUrl: String = "",
    val itemsPath: String = "/items",
    val authToken: String = "",
    val autoSyncEnabled: Boolean = false
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank()

    val normalizedBaseUrl: String
        get() = baseUrl.trim().trimEnd('/')

    val normalizedItemsPath: String
        get() {
            val cleaned = itemsPath.trim()
            if (cleaned.isEmpty()) return "/items"
            return if (cleaned.startsWith("/")) cleaned else "/$cleaned"
        }

    val fullItemsUrl: String
        get() = if (normalizedBaseUrl.isEmpty()) "" else "$normalizedBaseUrl$normalizedItemsPath"

    val isHttps: Boolean
        get() = normalizedBaseUrl.startsWith("https://", ignoreCase = true)

    val hostLabel: String
        get() = normalizedBaseUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
}

data class ApiItem(
    val id: String,
    val name: String,
    val description: String = "",
    val createdAt: String = "",
    val rawJson: String = ""
)

enum class HttpMethod {
    GET, POST, DELETE
}

data class HttpLogEntry(
    val id: Long,
    val method: HttpMethod,
    val url: String,
    val statusCode: Int?,
    val latencyMs: Long,
    val isSuccess: Boolean,
    val requestBody: String? = null,
    val responseBody: String = "",
    val errorMessage: String? = null,
    val timestampLabel: String
)

sealed interface ConnectionStatus {
    data object NotConfigured : ConnectionStatus
    data object Checking : ConnectionStatus
    data class Connected(
        val statusCode: Int,
        val latencyMs: Long,
        val isHttps: Boolean,
        val itemCount: Int
    ) : ConnectionStatus

    data class Error(
        val message: String,
        val statusCode: Int? = null,
        val latencyMs: Long = 0L
    ) : ConnectionStatus
}

sealed interface ItemsUiState {
    data object NotConfigured : ItemsUiState
    data object Loading : ItemsUiState
    data class Success(
        val items: List<ApiItem>,
        val lastUpdatedLabel: String
    ) : ItemsUiState

    data class Error(
        val message: String,
        val statusCode: Int? = null
    ) : ItemsUiState
}

data class ProbeResult(
    val isSuccess: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val isHttps: Boolean,
    val formattedBody: String,
    val itemCount: Int?,
    val errorMessage: String? = null
)

data class DeployStep(
    val id: String,
    val code: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val commandHint: String,
    val badge: String
)

enum class ContainerStatus(val stageIndex: Int, val shortLabel: String) {
    SOURCE(0, "Source"),
    DOCKERFILE(1, "Dockerfile"),
    BUILDING(2, "Building"),
    IMAGE_BUILT(3, "Image Built"),
    DEPLOYED(4, "Deployed"),
    FAILED(5, "Failed");

    val isContainerized: Boolean
        get() = this == IMAGE_BUILT || this == DEPLOYED

    companion object {
        val pipelineStages: List<ContainerStatus> = listOf(
            SOURCE,
            DOCKERFILE,
            BUILDING,
            IMAGE_BUILT,
            DEPLOYED,
            FAILED
        )

        fun fromNameOrDefault(raw: String?): ContainerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SOURCE
    }
}

enum class ProjectVisualStatus(val label: String) {
    DEPLOYED("Deployed"),
    BUILDING("Building"),
    FAILED("Failed"),
    READY("Image Ready"),
    PENDING("Pending")
}

enum class ProjectFilter {
    ALL,
    DEPLOYED,
    BUILDING,
    FAILED,
    CONTAINERIZED,
    NEEDS_DOCKER
}

data class GoBackendProject(
    val id: String,
    val name: String,
    val goVersion: String = "1.23",
    val dockerImage: String = "",
    val provider: CloudProvider = CloudProvider.RENDER,
    val baseUrl: String = "",
    val itemsPath: String = "/items",
    val containerStatus: ContainerStatus = ContainerStatus.SOURCE,
    val lastPingSuccess: Boolean? = null,
    val lastPingStatusCode: Int? = null,
    val lastPingLatencyMs: Long? = null,
    val updatedAt: String = ""
) {
    val hostLabel: String
        get() = baseUrl.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')

    val visualStatus: ProjectVisualStatus
        get() = when {
            containerStatus == ContainerStatus.FAILED || lastPingSuccess == false ->
                ProjectVisualStatus.FAILED
            containerStatus == ContainerStatus.DEPLOYED ->
                ProjectVisualStatus.DEPLOYED
            containerStatus == ContainerStatus.BUILDING || containerStatus == ContainerStatus.DOCKERFILE ->
                ProjectVisualStatus.BUILDING
            containerStatus == ContainerStatus.IMAGE_BUILT ->
                ProjectVisualStatus.READY
            else ->
                ProjectVisualStatus.PENDING
        }
}

enum class DeployPlatform(
    val displayName: String,
    val apiHostLabel: String,
    val targetLabel: String,
    val targetPlaceholder: String,
    val tokenPlaceholder: String
) {
    RENDER(
        displayName = "Render",
        apiHostLabel = "api.render.com/v1",
        targetLabel = "Service ID (srv-...)",
        targetPlaceholder = "srv-c123456789abcdef",
        tokenPlaceholder = "rnd_xxxxxxxxxxxxxxxxxxxx"
    ),
    FLY_IO(
        displayName = "Fly.io",
        apiHostLabel = "api.machines.dev/v1",
        targetLabel = "Fly App Name",
        targetPlaceholder = "my-go-items-api",
        tokenPlaceholder = "FlyV1 fm2_xxxxxxxxxxxxxxxx"
    ),
    RAILWAY(
        displayName = "Railway",
        apiHostLabel = "backboard.railway.com/graphql/v2",
        targetLabel = "Service ID or Hook URL",
        targetPlaceholder = "service-uuid or https://backboard.railway.com/deploy/...",
        tokenPlaceholder = "rw_xxxxxxxxxxxxxxxxxxxx"
    )
}

data class CloudDeploymentConfig(
    val selectedPlatform: DeployPlatform = DeployPlatform.RENDER,
    val renderApiToken: String = "",
    val renderServiceId: String = "",
    val flyApiToken: String = "",
    val flyAppName: String = "",
    val railwayApiToken: String = "",
    val railwayServiceId: String = "",
    val dockerImage: String = "ghcr.io/user/go-items-api:latest"
) {
    fun tokenFor(platform: DeployPlatform): String = when (platform) {
        DeployPlatform.RENDER -> renderApiToken
        DeployPlatform.FLY_IO -> flyApiToken
        DeployPlatform.RAILWAY -> railwayApiToken
    }

    fun targetFor(platform: DeployPlatform): String = when (platform) {
        DeployPlatform.RENDER -> renderServiceId
        DeployPlatform.FLY_IO -> flyAppName
        DeployPlatform.RAILWAY -> railwayServiceId
    }
}

data class DeployExecutionResult(
    val platform: DeployPlatform,
    val isSuccess: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val endpointUrl: String,
    val responseSummary: String,
    val timestampLabel: String
)

enum class ChatPresetProvider(
    val displayName: String,
    val defaultUrl: String,
    val defaultModel: String,
    val keyHint: String,
    val defaultFreeToken: String = "",
    val isBuiltInFree: Boolean = false,
    val popularModels: List<String> = emptyList()
) {
    FREE_INSTANT(
        displayName = "Free AI (Built-in)",
        defaultUrl = "https://text.pollinations.ai/openai",
        defaultModel = "openai",
        keyHint = "free_cloud_token_active (Built-in)",
        defaultFreeToken = "free_cloud_token_v1_instant",
        isBuiltInFree = true,
        popularModels = listOf(
            "openai",
            "qwen-coder",
            "deepseek-reasoning",
            "llama",
            "mistral"
        )
    ),
    CUSTOM_AI(
        displayName = "Custom AI / Free Token",
        defaultUrl = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "deepseek/deepseek-chat-v3-0324:free",
        keyHint = "Paste any AI Free Token or API Key (or leave blank for public free URL)",
        popularModels = listOf(
            "deepseek/deepseek-chat-v3-0324:free",
            "deepseek/deepseek-r1:free",
            "qwen/qwen-2.5-coder-32b-instruct:free",
            "llama-3.3-70b-versatile",
            "gpt-4o-mini"
        )
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultUrl = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "deepseek/deepseek-chat-v3-0324:free",
        keyHint = "sk-or-v1-... (openrouter.ai/keys)",
        popularModels = listOf(
            "deepseek/deepseek-chat-v3-0324:free",
            "deepseek/deepseek-r1:free",
            "qwen/qwen-2.5-coder-32b-instruct:free",
            "google/gemini-2.0-flash-exp:free",
            "meta-llama/llama-3.3-70b-instruct:free",
            "anthropic/claude-3.7-sonnet"
        )
    ),
    GROQ(
        displayName = "Groq",
        defaultUrl = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.3-70b-versatile",
        keyHint = "gsk_... (console.groq.com)",
        popularModels = listOf(
            "llama-3.3-70b-versatile",
            "deepseek-r1-distill-llama-70b",
            "qwen-2.5-coder-32b",
            "llama-3.1-8b-instant"
        )
    ),
    GITHUB_MODELS(
        displayName = "GitHub Models",
        defaultUrl = "https://models.inference.ai.azure.com/chat/completions",
        defaultModel = "gpt-4o-mini",
        keyHint = "ghp_... or github_pat_... (Free GitHub Token)",
        popularModels = listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "DeepSeek-R1",
            "Llama-3.3-70B-Instruct"
        )
    ),
    HUGGINGFACE(
        displayName = "HuggingFace",
        defaultUrl = "https://router.huggingface.co/hf-inference/v1/chat/completions",
        defaultModel = "Qwen/Qwen2.5-Coder-32B-Instruct",
        keyHint = "hf_... (huggingface.co/settings/tokens)",
        popularModels = listOf(
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "deepseek-ai/DeepSeek-R1-Distill-Qwen-32B",
            "meta-llama/Llama-3.3-70B-Instruct"
        )
    ),
    CEREBRAS(
        displayName = "Cerebras Free",
        defaultUrl = "https://api.cerebras.ai/v1/chat/completions",
        defaultModel = "llama-3.3-70b",
        keyHint = "csk-... (cloud.cerebras.ai)",
        popularModels = listOf(
            "llama-3.3-70b",
            "llama3.1-8b",
            "deepseek-r1-distill-llama-70b"
        )
    ),
    GEMINI(
        displayName = "Gemini API",
        defaultUrl = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
        defaultModel = "gemini-2.5-flash",
        keyHint = "AIza... (aistudio.google.com)",
        popularModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash"
        )
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        defaultUrl = "https://api.deepseek.com/chat/completions",
        defaultModel = "deepseek-chat",
        keyHint = "sk-... (platform.deepseek.com)",
        popularModels = listOf(
            "deepseek-chat",
            "deepseek-reasoner"
        )
    ),
    TOGETHER(
        displayName = "Together AI",
        defaultUrl = "https://api.together.xyz/v1/chat/completions",
        defaultModel = "Qwen/Qwen2.5-Coder-32B-Instruct",
        keyHint = "tgp_v1_... (api.together.ai)",
        popularModels = listOf(
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            "deepseek-ai/DeepSeek-R1"
        )
    ),
    MISTRAL(
        displayName = "Mistral AI",
        defaultUrl = "https://api.mistral.ai/v1/chat/completions",
        defaultModel = "codestral-latest",
        keyHint = "Mistral API Key (console.mistral.ai)",
        popularModels = listOf(
            "codestral-latest",
            "mistral-small-latest",
            "mistral-large-latest"
        )
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultUrl = "https://api.openai.com/v1/chat/completions",
        defaultModel = "gpt-4o-mini",
        keyHint = "sk-proj-...",
        popularModels = listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "o3-mini"
        )
    ),
    CUSTOM_GO(
        displayName = "Custom Go API",
        defaultUrl = "https://your-app.onrender.com/chat",
        defaultModel = "go-backend",
        keyHint = "Optional Bearer Token",
        popularModels = listOf("go-backend")
    )
}

data class CustomAiProviderEntry(
    val id: String,
    val providerName: String,
    val modelId: String,
    val endpointUrl: String,
    val apiToken: String,
    val isFreeToken: Boolean = true
) {
    val maskedTokenPreview: String
        get() = when {
            apiToken.isBlank() -> "No Key (Public Free URL)"
            apiToken.length <= 8 -> "••••••••"
            else -> "${apiToken.take(5)}••••${apiToken.takeLast(4)}"
        }
}

data class AiModelOption(
    val id: String,
    val displayName: String,
    val badge: String,
    val preset: ChatPresetProvider,
    val modelId: String,
    val description: String
)

object AiModelCatalog {
    val models: List<AiModelOption> = listOf(
        AiModelOption(
            id = "free_gpt4o_mini",
            displayName = "GPT-4o Mini",
            badge = "FREE TOKEN",
            preset = ChatPresetProvider.FREE_INSTANT,
            modelId = "openai",
            description = "Fast full-stack web builder, HTML/CSS/JS & general coding"
        ),
        AiModelOption(
            id = "free_qwen_coder",
            displayName = "Qwen 2.5 Coder 32B",
            badge = "FREE TOKEN",
            preset = ChatPresetProvider.FREE_INSTANT,
            modelId = "qwen-coder",
            description = "Specialized for coding file analysis, Go, React & web builds"
        ),
        AiModelOption(
            id = "free_deepseek_r1",
            displayName = "DeepSeek R1",
            badge = "FREE TOKEN",
            preset = ChatPresetProvider.FREE_INSTANT,
            modelId = "deepseek-reasoning",
            description = "Deep reasoning for architecture, debugging & complex algorithms"
        ),
        AiModelOption(
            id = "free_llama_70b",
            displayName = "Llama 3.3 70B",
            badge = "FREE TOKEN",
            preset = ChatPresetProvider.FREE_INSTANT,
            modelId = "llama",
            description = "Balanced open-weights model for live chat & web apps"
        ),
        AiModelOption(
            id = "free_mistral",
            displayName = "Mistral Small 3",
            badge = "FREE TOKEN",
            preset = ChatPresetProvider.FREE_INSTANT,
            modelId = "mistral",
            description = "Lightweight, ultra-low latency code & chat assistant"
        ),
        AiModelOption(
            id = "openrouter_deepseek_v3_free",
            displayName = "OpenRouter • DeepSeek V3",
            badge = "OPENROUTER FREE",
            preset = ChatPresetProvider.OPENROUTER,
            modelId = "deepseek/deepseek-chat-v3-0324:free",
            description = "Free-tier DeepSeek V3 via OpenRouter API key"
        ),
        AiModelOption(
            id = "openrouter_deepseek_r1_free",
            displayName = "OpenRouter • DeepSeek R1",
            badge = "OPENROUTER FREE",
            preset = ChatPresetProvider.OPENROUTER,
            modelId = "deepseek/deepseek-r1:free",
            description = "Free-tier DeepSeek R1 reasoning via OpenRouter"
        ),
        AiModelOption(
            id = "openrouter_qwen_coder_free",
            displayName = "OpenRouter • Qwen 2.5 Coder",
            badge = "OPENROUTER FREE",
            preset = ChatPresetProvider.OPENROUTER,
            modelId = "qwen/qwen-2.5-coder-32b-instruct:free",
            description = "Free-tier Qwen 2.5 Coder 32B via OpenRouter"
        ),
        AiModelOption(
            id = "groq_llama_70b",
            displayName = "Groq • Llama 3.3 70B",
            badge = "GROQ KEY",
            preset = ChatPresetProvider.GROQ,
            modelId = "llama-3.3-70b-versatile",
            description = "Ultra-fast LPU inference with your free Groq API key"
        ),
        AiModelOption(
            id = "github_gpt4o_mini",
            displayName = "GitHub • GPT-4o Mini",
            badge = "GITHUB FREE",
            preset = ChatPresetProvider.GITHUB_MODELS,
            modelId = "gpt-4o-mini",
            description = "Free GPT-4o Mini using your GitHub Personal Access Token"
        ),
        AiModelOption(
            id = "hf_qwen_coder",
            displayName = "HuggingFace • Qwen Coder",
            badge = "HF FREE TOKEN",
            preset = ChatPresetProvider.HUGGINGFACE,
            modelId = "Qwen/Qwen2.5-Coder-32B-Instruct",
            description = "Free HuggingFace Inference token coding model"
        ),
        AiModelOption(
            id = "cerebras_llama_70b",
            displayName = "Cerebras • Llama 3.3 70B",
            badge = "CEREBRAS FREE",
            preset = ChatPresetProvider.CEREBRAS,
            modelId = "llama-3.3-70b",
            description = "High-speed free tier inference on Cerebras Cloud"
        ),
        AiModelOption(
            id = "gemini_2_5_flash",
            displayName = "Gemini 2.5 Flash",
            badge = "GEMINI KEY",
            preset = ChatPresetProvider.GEMINI,
            modelId = "gemini-2.5-flash",
            description = "Google Gemini 2.5 Flash via AI Studio free API key"
        ),
        AiModelOption(
            id = "deepseek_official",
            displayName = "DeepSeek Official V3",
            badge = "DEEPSEEK",
            preset = ChatPresetProvider.DEEPSEEK,
            modelId = "deepseek-chat",
            description = "Official DeepSeek API chat & coding completion"
        ),
        AiModelOption(
            id = "together_qwen_coder",
            displayName = "Together • Qwen Coder 32B",
            badge = "TOGETHER AI",
            preset = ChatPresetProvider.TOGETHER,
            modelId = "Qwen/Qwen2.5-Coder-32B-Instruct",
            description = "Together AI hosted Qwen 2.5 Coder 32B"
        ),
        AiModelOption(
            id = "mistral_codestral",
            displayName = "Mistral • Codestral",
            badge = "MISTRAL AI",
            preset = ChatPresetProvider.MISTRAL,
            modelId = "codestral-latest",
            description = "Mistral's specialized code generation model"
        )
    )

    fun labelForModel(modelId: String, preset: ChatPresetProvider): String {
        val match = models.firstOrNull {
            it.modelId.equals(modelId, ignoreCase = true) && it.preset == preset
        } ?: models.firstOrNull {
            it.modelId.equals(modelId, ignoreCase = true)
        }
        return match?.displayName ?: modelId.substringAfterLast("/")
    }
}

data class UploadedCodeFile(
    val id: String,
    val fileName: String,
    val content: String,
    val lineCount: Int,
    val sizeLabel: String
)

data class ChatSession(
    val id: String,
    val title: String,
    val providerName: String,
    val modelName: String,
    val updatedAtLabel: String,
    val messages: List<ChatMessage>
)

data class ChatProviderConfig(
    val preset: ChatPresetProvider = ChatPresetProvider.FREE_INSTANT,
    val endpointUrl: String = ChatPresetProvider.FREE_INSTANT.defaultUrl,
    val apiKey: String = ChatPresetProvider.FREE_INSTANT.defaultFreeToken,
    val modelName: String = ChatPresetProvider.FREE_INSTANT.defaultModel,
    val customProviderName: String = "",
    val systemPrompt: String = "You are an expert Full-Stack Web Builder and Coding Assistant. When asked to build a web app or UI, output a complete, self-contained HTML5 document with embedded CSS and JavaScript inside an ```html code block so the user can preview it live. When analyzing uploaded code files, provide clear explanations and production-ready code."
) {
    val isConfigured: Boolean
        get() = endpointUrl.isNotBlank() &&
            (preset.isBuiltInFree ||
                preset == ChatPresetProvider.CUSTOM_GO ||
                preset == ChatPresetProvider.CUSTOM_AI ||
                apiKey.isNotBlank())

    val activeProviderDisplayName: String
        get() = customProviderName.ifBlank { preset.displayName }

    val activeModelDisplayName: String
        get() = if (customProviderName.isNotBlank()) {
            "$customProviderName • ${modelName.substringAfterLast("/")}"
        } else {
            AiModelCatalog.labelForModel(modelName, preset)
        }
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val latencyMs: Long? = null,
    val isError: Boolean = false,
    val modelBadge: String = "",
    val attachedFiles: List<UploadedCodeFile> = emptyList()
) {
    val extractedHtmlPreview: String?
        get() {
            if (isUser) return null
            val fencedRegex = Regex("```(?:html|HTML)\\s*([\\s\\S]*?)```")
            val match = fencedRegex.find(text)
            if (match != null) {
                val candidate = match.groupValues[1].trim()
                if (candidate.contains("<") && candidate.contains(">")) {
                    return candidate
                }
            }
            if (text.contains("<!DOCTYPE html", ignoreCase = true) ||
                text.contains("<html", ignoreCase = true)
            ) {
                val startIdx = text.indexOf("<!DOCTYPE html", ignoreCase = true)
                    .takeIf { it >= 0 }
                    ?: text.indexOf("<html", ignoreCase = true)
                val endIdx = text.lastIndexOf("</html>", ignoreCase = true)
                if (startIdx >= 0 && endIdx > startIdx) {
                    return text.substring(startIdx, endIdx + 7).trim()
                }
            }
            return null
        }
}
