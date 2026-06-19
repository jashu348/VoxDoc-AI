package com.example.data.local

import androidx.room.*
import com.example.data.model.Conversation
import com.example.data.model.Document
import com.example.data.model.Message
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

    // --- Conversations ---
    @Query("SELECT * FROM conversations ORDER BY createdAt DESC")
    fun getConversationsFlow(): Flow<List<Conversation>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getConversationById(id: Int): Conversation?

    @Query("SELECT * FROM conversations ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestConversation(): Conversation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: Conversation): Long

    @Update
    suspend fun updateConversation(conversation: Conversation)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversationById(id: Int)

    @Query("DELETE FROM messages WHERE conversationId = :convoId")
    suspend fun deleteMessagesForConversation(convoId: Int)

    @Transaction
    suspend fun deleteConversationWithMessages(convoId: Int) {
        deleteMessagesForConversation(convoId)
        deleteConversationById(convoId)
    }

    // --- Messages ---
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesForConversationFlow(conversationId: Int): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    suspend fun getMessagesForConversation(conversationId: Int): List<Message>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message): Long

    // --- Documents ---
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun getDocumentsFlow(): Flow<List<Document>>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getDocumentById(id: Int): Document?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: Document): Long

    @Update
    suspend fun updateDocument(document: Document)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Int)
}
