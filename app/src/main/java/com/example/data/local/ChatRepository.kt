package com.example.data.local

import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {

    fun observeConversations(): Flow<List<ConversationEntity>> =
        chatDao.observeConversations()

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        if (query.isBlank()) chatDao.observeConversations()
        else chatDao.searchConversations(query.trim())

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        chatDao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        chatDao.getMessagesOnce(conversationId)

    suspend fun createConversation(
        firstUserMessage: String,
        isVoiceConversation: Boolean
    ): Long {
        val now = System.currentTimeMillis()
        val title = firstUserMessage
            .trim()
            .replace("\n", " ")
            .take(48)
            .ifBlank { if (isVoiceConversation) "Voice Session" else "New Chat" }
        return chatDao.insertConversation(
            ConversationEntity(
                title = title,
                lastMessage = firstUserMessage.trim().take(120),
                updatedAt = now,
                createdAt = now,
                isVoiceConversation = isVoiceConversation
            )
        )
    }

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        isVoiceMessage: Boolean
    ): Long {
        val now = System.currentTimeMillis()
        val messageId = chatDao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                timestamp = now,
                isVoiceMessage = isVoiceMessage
            )
        )
        chatDao.updateConversationPreview(
            conversationId = conversationId,
            lastMessage = content.trim().replace("\n", " ").take(120),
            updatedAt = now
        )
        return messageId
    }

    suspend fun deleteMessage(messageId: Long) {
        chatDao.deleteMessageById(messageId)
    }

    suspend fun deleteConversation(conversationId: Long) {
        chatDao.deleteConversationById(conversationId)
    }

    suspend fun clearAllHistory() {
        chatDao.clearAllConversations()
    }
}
