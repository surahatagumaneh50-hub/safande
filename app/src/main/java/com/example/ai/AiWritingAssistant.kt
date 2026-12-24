package com.example.ai

import com.example.models.WritingLanguage

enum class AiTask(val label: String, val description: String) {
    GRAMMAR("Grammar", "Check and correct grammar"),
    SPELLING("Spelling", "Fix spelling mistakes"),
    IMPROVE("Improve", "Enhance clarity and tone"),
    SUMMARIZE("Summarize", "Produce a concise summary"),
    REWRITE("Rewrite", "Rewrite sentence cleanly"),
    GENERATE_TITLE("Title", "Suggest a document title"),
    EXPLAIN("Explain", "Explain a selected word or phrase"),
    TRANSLATE("Translate", "Translate into target language"),
    GENERATE_DOC("Draft", "Generate a structured draft")
}

data class AiRequest(
    val task: AiTask,
    val sourceText: String,
    val sourceLanguage: WritingLanguage,
    val targetLanguage: WritingLanguage = WritingLanguage.ENGLISH,
    val promptNote: String = ""
)

data class AiSuggestionResult(
    val proposedText: String,
    val explanation: String,
    val isPlaceholder: Boolean,
    val providerLabel: String
)

interface AiWritingProvider {
    val providerName: String
    val isLiveConfigured: Boolean
    suspend fun execute(request: AiRequest): Result<AiSuggestionResult>
}

/**
 * Fallback placeholder provider used when Firebase AI Logic / a secure backend provider
 * has not been enabled. Never embeds API keys, never calls external servers, and never
 * fabricates validated Soninke grammar or translations.
 */
class UnconfiguredAiWritingProvider : AiWritingProvider {
    override val providerName: String = "Backend Not Connected"
    override val isLiveConfigured: Boolean = false

    override suspend fun execute(request: AiRequest): Result<AiSuggestionResult> = runCatching {
        val sampleText = request.sourceText.trim()
        val soninkeWarning = if (request.sourceLanguage == WritingLanguage.SONINKE || request.targetLanguage == WritingLanguage.SONINKE) {
            "\n\nNote: Reliable Soninke grammar correction and translation require verified Soninke language data and testing before relying on AI output."
        } else {
            ""
        }

        val placeholderBody = when (request.task) {
            AiTask.GENERATE_TITLE -> "[Placeholder Preview] Suggested Title"
            AiTask.SUMMARIZE -> "[Placeholder Preview] Summary will appear here once AI backend is enabled for: \"${sampleText.take(80)}\""
            AiTask.EXPLAIN -> "[Placeholder Preview] Explanation requires an active AI provider for: \"${sampleText.take(60)}\""
            AiTask.TRANSLATE -> "[Placeholder Preview — ${request.sourceLanguage.shortBadge} → ${request.targetLanguage.shortBadge}] ${sampleText.ifEmpty { "Enter text to translate." }}"
            AiTask.GENERATE_DOC -> "[Placeholder Preview] Document draft for: \"${request.promptNote.ifBlank { sampleText.take(80) }}\""
            else -> sampleText.ifEmpty { "[Placeholder Preview] Select or enter text first." }
        }

        AiSuggestionResult(
            proposedText = placeholderBody,
            explanation = "AI features require enabling Firebase AI Logic (or connecting a secure backend provider with server-side keys). Your original document has NOT been changed.$soninkeWarning",
            isPlaceholder = true,
            providerLabel = providerName
        )
    }
}
