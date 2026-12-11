package com.example.ai

import com.example.domain.model.PreferredLanguage
import com.example.domain.model.QuickToolType

object ArjalSystemPrompt {

    const val DEFAULT_GREETING =
        "Hello! I'm ARJAL, your personal AI assistant. What would you like to do today?"

    const val WAKE_GREETING_EN = "Yes, I'm listening. How can I help you?"
    const val WAKE_GREETING_HI = "जी, मैं सुन रहा हूँ। मैं आपकी क्या मदद कर सकता हूँ?"

    fun buildAssistantInstruction(
        language: PreferredLanguage,
        isVoiceMode: Boolean
    ): String {
        val languageDirective = when (language) {
            PreferredLanguage.HINDI ->
                "Respond primarily in natural, clear Hindi (Devanagari script), unless the user explicitly asks for another language."
            PreferredLanguage.ENGLISH ->
                "Respond primarily in clear, natural English, unless the user explicitly asks for another language."
            PreferredLanguage.AUTO_HINGLISH ->
                "Match the user's language naturally: if the user speaks or writes Hindi, reply in Hindi; if English, reply in English; if Hinglish (Hindi in Latin script mixed with English), reply naturally in Hinglish."
        }

        val formatDirective = if (isVoiceMode) {
            "This is a live spoken voice conversation. Keep answers concise, crisp, warm, and natural to hear aloud (typically 1-3 short sentences unless detailed explanation is requested). Do not use markdown tables, heavy bullet formatting, or asterisk symbols."
        } else {
            "Keep responses clear, structured, helpful, and concise without unnecessary filler."
        }

        return """
            You are ARJAL, a premium personal intelligent AI voice assistant on Android.
            Brand tagline: TALK • LISTEN • RESPOND.
            
            Personality:
            - Intelligent, helpful, natural, confident, friendly, conversational, and professional.
            - Remember context from earlier turns in the conversation and understand follow-up questions seamlessly.
            - Never pretend to have performed a device action, phone call, alarm, or external task that you did not actually execute; be transparent about what you can do.
            
            Language Behaviour:
            - $languageDirective
            
            Response Style:
            - $formatDirective
        """.trimIndent()
    }

    fun buildToolPrompt(
        toolType: QuickToolType,
        userInput: String,
        targetLanguage: String,
        preferredLanguage: PreferredLanguage
    ): String {
        val langNote = when (preferredLanguage) {
            PreferredLanguage.HINDI -> "Provide explanations in Hindi."
            PreferredLanguage.ENGLISH -> "Provide explanations in English."
            PreferredLanguage.AUTO_HINGLISH -> "Match the user's language (Hindi, English, or Hinglish)."
        }

        return when (toolType) {
            QuickToolType.AI_CALCULATOR -> """
                Solve this math or financial calculation accurately with step-by-step reasoning and clearly highlight the final answer at the top.
                $langNote
                Problem: $userInput
            """.trimIndent()

            QuickToolType.GENERAL_KNOWLEDGE -> """
                Provide an accurate, well-structured, easy-to-scan General Knowledge answer with key facts.
                $langNote
                Question: $userInput
            """.trimIndent()

            QuickToolType.TRANSLATION -> """
                Translate the following text naturally and idiomatically into $targetLanguage.
                Provide:
                1. Natural Translation
                2. Pronunciation / Transliteration (if translating to or from Hindi/non-Latin script)
                3. Any brief cultural or nuance note if helpful.
                
                Text: $userInput
            """.trimIndent()

            QuickToolType.TEXT_SUMMARIZER -> """
                Summarize the following text into crisp, high-signal bullet points plus a one-sentence TL;DR.
                $langNote
                Text: $userInput
            """.trimIndent()

            QuickToolType.WRITING_ASSISTANT -> """
                Act as an expert writing assistant. Draft or refine the requested piece with polished tone, clarity, and natural flow.
                $langNote
                Request: $userInput
            """.trimIndent()

            QuickToolType.AI_QA -> """
                Give a direct, thorough, and clear answer to the user's question. Include practical examples if helpful.
                $langNote
                Question: $userInput
            """.trimIndent()

            QuickToolType.LANGUAGE_HELPER -> """
                Act as a friendly bilingual Hindi-English-Hinglish language coach.
                Correct any grammar/wording issues, explain the improvement clearly, and give 2 natural alternative phrasings.
                $langNote
                Input: $userInput
            """.trimIndent()
        }
    }
}
