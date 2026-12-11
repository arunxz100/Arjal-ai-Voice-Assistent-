package com.example.domain.model

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

enum class PreferredLanguage(
    val code: String,
    val displayLabel: String,
    val shortLabel: String,
    val speechLocale: String
) {
    AUTO_HINGLISH(
        code = "auto",
        displayLabel = "Hinglish / Auto",
        shortLabel = "Hinglish",
        speechLocale = "en-IN"
    ),
    HINDI(
        code = "hi",
        displayLabel = "हिंदी (Hindi)",
        shortLabel = "हिंदी",
        speechLocale = "hi-IN"
    ),
    ENGLISH(
        code = "en",
        displayLabel = "English",
        shortLabel = "English",
        speechLocale = "en-US"
    );

    companion object {
        fun fromCode(code: String?): PreferredLanguage =
            entries.firstOrNull { it.code == code } ?: AUTO_HINGLISH
    }
}

enum class QuickToolType(
    val id: String,
    val title: String,
    val subtitle: String,
    val inputHint: String,
    val samplePrompt: String
) {
    AI_CALCULATOR(
        id = "calculator",
        title = "AI Calculator",
        subtitle = "Instant native math + AI word-problem solver",
        inputHint = "e.g. (245 * 18) / 4 or '15% compound interest on 50,000 for 3 years'",
        samplePrompt = "(1250 * 18) / 100 + sqrt(144)"
    ),
    GENERAL_KNOWLEDGE(
        id = "gk",
        title = "General Knowledge",
        subtitle = "Facts, history, science & current concepts",
        inputHint = "Ask any GK question in English, Hindi, or Hinglish...",
        samplePrompt = "Explain ISRO's Chandrayaan-3 mission in 3 crisp bullet points"
    ),
    TRANSLATION(
        id = "translation",
        title = "Translation",
        subtitle = "Natural Hindi, English, Hinglish & global translation",
        inputHint = "Enter text to translate accurately...",
        samplePrompt = "Main aaj ek naya AI project shuru kar raha hoon."
    ),
    TEXT_SUMMARIZER(
        id = "summarizer",
        title = "Text Summarizer",
        subtitle = "Distill long paragraphs into clear takeaways",
        inputHint = "Paste an article, note, or paragraph to summarize...",
        samplePrompt = "Artificial intelligence voice assistants combine speech recognition, large language models, and speech synthesis to help users complete everyday tasks hands-free while maintaining conversational context."
    ),
    WRITING_ASSISTANT(
        id = "writing",
        title = "Writing Assistant",
        subtitle = "Emails, messages, captions & polished drafts",
        inputHint = "Describe what you want ARJAL to draft or polish...",
        samplePrompt = "Write a polite, concise leave application email for tomorrow"
    ),
    AI_QA(
        id = "qa",
        title = "AI Question Answering",
        subtitle = "Direct, accurate answers to complex questions",
        inputHint = "Ask a technical, study, or everyday question...",
        samplePrompt = "How does battery optimization affect background Android services?"
    ),
    LANGUAGE_HELPER(
        id = "language_helper",
        title = "Language Helper",
        subtitle = "Grammar checks, pronunciation & Hindi-English coaching",
        inputHint = "Enter a sentence to improve or phrase to learn...",
        samplePrompt = "Improve this sentence and explain why: 'He don't knows where is the office.'"
    )
}

data class UserSettings(
    val wakeWordEnabled: Boolean = false,
    val autoStartEnabled: Boolean = false,
    val voiceResponseEnabled: Boolean = true,
    val continuousConversationEnabled: Boolean = true,
    val preferredLanguage: PreferredLanguage = PreferredLanguage.AUTO_HINGLISH,
    val privacyConsentAccepted: Boolean = false
)

sealed interface ApiConnectionStatus {
    data object Checking : ApiConnectionStatus
    data class Connected(val modelLabel: String, val appCheckLabel: String) : ApiConnectionStatus
    data class Disconnected(val reason: String) : ApiConnectionStatus
}
