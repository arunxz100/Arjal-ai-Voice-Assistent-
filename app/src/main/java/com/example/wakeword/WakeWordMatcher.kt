package com.example.wakeword

import kotlin.math.min

/**
 * Pure Kotlin on-device phonetic & fuzzy keyword matcher for the "Hey ARJAL" wake phrase.
 * Handles English, Indian-English ASR phonetic variants, and Hindi Devanagari transcriptions
 * without making any cloud or Gemini API requests.
 */
object WakeWordMatcher {

    data class MatchResult(
        val matched: Boolean,
        val detectedPhrase: String = "",
        val trailingCommand: String = ""
    )

    private val exactPhrases = listOf(
        "hey arjal",
        "hey arjel",
        "hey arjul",
        "hey arjaal",
        "hey arjall",
        "hey arjun",
        "hey argel",
        "hey arzal",
        "hey angel",
        "ok arjal",
        "okay arjal",
        "hi arjal",
        "hello arjal",
        "a arjal",
        "हे अरजल",
        "हे अर्जल",
        "हे अर्जुन",
        "अर्जल",
        "अरजल"
    )

    private val wakePrefixes = setOf("hey", "hi", "ok", "okay", "hello", "a", "he", "hay", "हे")
    private val targetNames = listOf("arjal", "arjel", "arjul", "arjaal", "arzal")

    fun match(transcript: String): MatchResult {
        val normalized = transcript
            .lowercase()
            .replace(Regex("[^\\p{L}\\p{M}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (normalized.isEmpty()) return MatchResult(matched = false)

        // 1. Direct exact / substring match
        for (phrase in exactPhrases) {
            val idx = normalized.indexOf(phrase)
            if (idx >= 0) {
                val trailing = normalized
                    .substring(idx + phrase.length)
                    .trim()
                return MatchResult(
                    matched = true,
                    detectedPhrase = phrase,
                    trailingCommand = trailing
                )
            }
        }

        // 2. Fuzzy token-pair check: "<prefix> <~arjal>" with Levenshtein distance <= 2
        val tokens = normalized.split(" ")
        for (i in 0 until tokens.size - 1) {
            if (tokens[i] in wakePrefixes) {
                val candidate = tokens[i + 1]
                val isCloseMatch = targetNames.any { target ->
                    levenshtein(candidate, target) <= 2 && candidate.length >= 4
                }
                if (isCloseMatch) {
                    val trailing = tokens.drop(i + 2).joinToString(" ").trim()
                    return MatchResult(
                        matched = true,
                        detectedPhrase = "${tokens[i]} $candidate",
                        trailingCommand = trailing
                    )
                }
            }
        }

        // 3. Standalone clear mention of "arjal"
        val arjalIdx = tokens.indexOfFirst { it == "arjal" || it == "arjaal" }
        if (arjalIdx >= 0) {
            val trailing = tokens.drop(arjalIdx + 1).joinToString(" ").trim()
            return MatchResult(
                matched = true,
                detectedPhrase = tokens[arjalIdx],
                trailingCommand = trailing
            )
        }

        return MatchResult(matched = false)
    }

    internal fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
