package github.ponyhuang.gimi.domain.modelcatalog.model

const val OPENAI_CHATBOT_SEARCH_MODEL = "gpt-5-search-api"
const val DEEPSEEK_CHATBOT_SEARCH_MODEL = "deepseek-flash"

/**
 * Chatbot 模式可用的接口协议。
 *
 * 与 `AgentLLMModelFactory.createModel` 的分派保持一致：Anthropic 走 Claude / DeepSeek 适配器，
 * OpenAI 兼容走通用 Chat Completions（任意模板、任意 base URL），Gemini 走 ADK 原生实现。
 *
 * 早先只放行 openai 模板的 Chat Completions，于是其他厂商的 OpenAI 兼容服务（含自建中转）
 * 在 Chatbot 模式下会被整条过滤掉：候选为空 → 界面显示「请先配置模型」并跳到模型服务，
 * 而助手形态用同一批服务完全正常。
 *
 * 放开协议不会把官方工具绑到不支持的后端：工具另有
 * `OfficialToolSupport.supportedToolIds(templateId, protocol)` 按协议门控，
 * 请求期由 `availableSpecsFor` 再过滤一次。
 *
 * [templateId] 保留在签名里，供将来按厂商收窄（例如某厂商的兼容端点不支持 Chatbot 扩展字段）。
 */
fun supportsChatbotProtocol(templateId: String?, protocol: ApiProtocol): Boolean =
    protocol == ApiProtocol.Anthropic ||
        protocol == ApiProtocol.OpenaiChatcompletions ||
        protocol == ApiProtocol.Gemini

/**
 * Chatbot 在该选择下是否具备厂商原生联网检索。
 *
 * 与运行时（`ChatbotOfficialToolset` + `AgentLLMModelFactory`）的两条来源保持一致：
 * 1. 模板声明了 Chatbot 检索工具（[CHATBOT_WEB_SEARCH_TOOL_IDS]）且协议门控通过
 *    （`supportedToolIds`）——典型是 Anthropic Messages；
 * 2. openai 模板 + Chat Completions + [OPENAI_CHATBOT_SEARCH_MODEL] 这个 always-on search 专有模型
 *    （`AgentLLMModelFactory` 会为它装配 `webSearch = true`，不走工具声明）。
 *
 * 其余组合（例如自建中转的 OpenAI 兼容服务）下 Chatbot 没有联网搜索，只是普通对话。
 * 放开协议白名单后这类组合能进 Chatbot，界面必须**明确告知**这个代价，而不是静默降级。
 */
fun OfficialToolSupport.chatbotWebSearchAvailable(
    templateId: String?,
    protocol: ApiProtocol,
    modelId: String,
): Boolean {
    val template = templateId ?: return false
    if (template == "openai" && protocol == ApiProtocol.OpenaiChatcompletions) {
        return modelId == OPENAI_CHATBOT_SEARCH_MODEL
    }
    val declared = CHATBOT_WEB_SEARCH_TOOL_IDS[template].orEmpty()
    if (declared.isEmpty()) return false
    return (declared intersect supportedToolIds(template, protocol)).isNotEmpty()
}
