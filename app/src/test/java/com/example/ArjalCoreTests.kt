package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ArjalSystemPrompt
import com.example.data.local.AppDatabase
import com.example.data.local.ChatRepository
import com.example.domain.model.MathEvaluator
import com.example.domain.model.PreferredLanguage
import com.example.wakeword.WakeWordMatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArjalCoreTests {

    @Test
    fun appNameMatchesBranding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Arjal AI Voice", context.getString(R.string.app_name))
    }

    @Test
    fun wakeWordMatcherDetectsExactAndPhoneticVariants() {
        val exact = WakeWordMatcher.match("Hey ARJAL")
        assertTrue(exact.matched)
        assertEquals("", exact.trailingCommand)

        val inline = WakeWordMatcher.match("Hey Arjal what is the capital of India")
        assertTrue(inline.matched)
        assertEquals("what is the capital of india", inline.trailingCommand)

        val phonetic = WakeWordMatcher.match("hey arjel tell me a joke")
        assertTrue(phonetic.matched)
        assertEquals("tell me a joke", phonetic.trailingCommand)

        val hindi = WakeWordMatcher.match("हे अरजल आज का मौसम कैसा है")
        assertTrue(hindi.matched)
        assertTrue(hindi.trailingCommand.contains("मौसम"))

        val unrelated = WakeWordMatcher.match("Good morning how is the weather today")
        assertFalse(unrelated.matched)
    }

    @Test
    fun mathEvaluatorHandlesExpressionsAndDelegatesWordProblems() {
        val arithmetic = MathEvaluator.evaluateOrNull("(1250 * 18) / 100 + sqrt(144)")
        assertNotNull(arithmetic)
        assertEquals("237", arithmetic?.formatted)

        val power = MathEvaluator.evaluateOrNull("2 ^ 10")
        assertEquals("1024", power?.formatted)

        val divByZero = MathEvaluator.evaluateOrNull("42 / 0")
        assertNull(divByZero)

        val wordProblem = MathEvaluator.evaluateOrNull("What is 15% compound interest on 50000 for 3 years?")
        assertNull(wordProblem)
    }

    @Test
    fun systemPromptRespectsLanguageAndVoiceMode() {
        val hiVoice = ArjalSystemPrompt.buildAssistantInstruction(PreferredLanguage.HINDI, isVoiceMode = true)
        assertTrue(hiVoice.contains("Hindi"))
        assertTrue(hiVoice.contains("live spoken voice conversation"))

        val autoChat = ArjalSystemPrompt.buildAssistantInstruction(PreferredLanguage.AUTO_HINGLISH, isVoiceMode = false)
        assertTrue(autoChat.contains("Hinglish"))
    }

    @Test
    fun roomChatRepositoryPersistsSearchesAndClearsConversations() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ChatRepository(db.chatDao())
            val convId = repo.createConversation("Bharat ki rajdhani kya hai?", isVoiceConversation = true)
            repo.addMessage(convId, "user", "Bharat ki rajdhani kya hai?", isVoiceMessage = true)
            repo.addMessage(convId, "model", "Bharat ki rajdhani New Delhi hai.", isVoiceMessage = true)

            val all = repo.observeConversations().first()
            assertEquals(1, all.size)
            assertTrue(all.first().isVoiceConversation)

            val messages = repo.getMessagesOnce(convId)
            assertEquals(2, messages.size)
            assertEquals("Bharat ki rajdhani New Delhi hai.", messages[1].content)

            val searchHit = repo.searchConversations("rajdhani").first()
            assertEquals(1, searchHit.size)

            val searchMiss = repo.searchConversations("quantum").first()
            assertTrue(searchMiss.isEmpty())

            repo.clearAllHistory()
            assertTrue(repo.observeConversations().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
