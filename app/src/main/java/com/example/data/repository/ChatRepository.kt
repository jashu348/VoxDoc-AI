package com.example.data.repository

import com.example.data.local.ChatDao
import com.example.data.model.Conversation
import com.example.data.model.Document
import com.example.data.model.Message
import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {

    // --- Conversations ---
    val conversationsFlow: Flow<List<Conversation>> = chatDao.getConversationsFlow()

    suspend fun getConversationById(id: Int): Conversation? {
        return chatDao.getConversationById(id)
    }

    suspend fun getLatestConversation(): Conversation? {
        return chatDao.getLatestConversation()
    }

    suspend fun createConversation(title: String, linkedDocumentId: Int? = null): Long {
        val conversation = Conversation(title = title, linkedDocumentId = linkedDocumentId)
        return chatDao.insertConversation(conversation)
    }

    suspend fun updateConversation(conversation: Conversation) {
        chatDao.updateConversation(conversation)
    }

    suspend fun deleteConversation(id: Int) {
        chatDao.deleteConversationWithMessages(id)
    }

    // --- Messages ---
    fun getMessagesFlow(conversationId: Int): Flow<List<Message>> {
        return chatDao.getMessagesForConversationFlow(conversationId)
    }

    suspend fun getMessagesForConversation(conversationId: Int): List<Message> {
        return chatDao.getMessagesForConversation(conversationId)
    }

    suspend fun addMessage(conversationId: Int, role: String, content: String, isVoice: Boolean = false): Long {
        val message = Message(
            conversationId = conversationId,
            role = role,
            content = content,
            isVoice = isVoice
        )
        return chatDao.insertMessage(message)
    }

    // --- Documents ---
    val documentsFlow: Flow<List<Document>> = chatDao.getDocumentsFlow()

    suspend fun getDocumentById(id: Int): Document? {
        return chatDao.getDocumentById(id)
    }

    suspend fun createDocument(title: String, content: String, summary: String? = null): Long {
        val document = Document(title = title, content = content, summary = summary)
        return chatDao.insertDocument(document)
    }

    suspend fun updateDocument(document: Document) {
        chatDao.updateDocument(document)
    }

    suspend fun deleteDocument(id: Int) {
        chatDao.deleteDocumentById(id)
    }
}
