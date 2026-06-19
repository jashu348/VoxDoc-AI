package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Conversation
import com.example.data.model.Document
import com.example.data.model.Message
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.GeminiClient
import com.example.data.remote.Part
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VoxDocViewModel(private val repository: ChatRepository) : ViewModel() {

    // --- Active state flows observed by UI ---

    val conversations: StateFlow<List<Conversation>> = repository.conversationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<Document>> = repository.documentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<Int?>(null)
    val activeConversationId: StateFlow<Int?> = _activeConversationId.asStateFlow()

    private val _selectedDocumentId = MutableStateFlow<Int?>(null)
    val selectedDocumentId: StateFlow<Int?> = _selectedDocumentId.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isAnalyzingDoc = MutableStateFlow(false)
    val isAnalyzingDoc: StateFlow<Boolean> = _isAnalyzingDoc.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Dedicated events flow to notify UI when a message completes generation (useful for voice speak trigger!)
    private val _speakEvent = MutableSharedFlow<String>()
    val speakEvent: SharedFlow<String> = _speakEvent.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<Message>> = _activeConversationId.flatMapLatest { convoId ->
        if (convoId != null) {
            repository.getMessagesFlow(convoId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Actions ---

    fun selectConversation(id: Int?) {
        _activeConversationId.value = id
        viewModelScope.launch {
            if (id != null) {
                val convo = repository.getConversationById(id)
                _selectedDocumentId.value = convo?.linkedDocumentId
            } else {
                _selectedDocumentId.value = null
            }
        }
    }

    fun selectDocumentForActiveChat(documentId: Int?) {
        _selectedDocumentId.value = documentId
        val currId = _activeConversationId.value
        if (currId != null) {
            viewModelScope.launch {
                val convo = repository.getConversationById(currId)
                if (convo != null) {
                    repository.updateConversation(convo.copy(linkedDocumentId = documentId))
                }
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun startNewChat(title: String = "New Conversation", linkedDocId: Int? = null) {
        viewModelScope.launch {
            val nextId = repository.createConversation(title, linkedDocId)
            _activeConversationId.value = nextId.toInt()
            _selectedDocumentId.value = linkedDocId
        }
    }

    fun deleteConversation(id: Int) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_activeConversationId.value == id) {
                _activeConversationId.value = null
                _selectedDocumentId.value = null
            }
        }
    }

    // --- Document Analysis Action ---

    fun generateDocumentSummary(documentId: Int) {
        viewModelScope.launch {
            _isAnalyzingDoc.value = true
            _errorMessage.value = null
            try {
                val doc = repository.getDocumentById(documentId)
                if (doc != null) {
                    val prompt = "Analyze the following document and write a high-fidelity concise executive summary highlighting its key takeaways, structural points, and analytical insights:\n\nCONTENT:\n${doc.content}"
                    
                    val request = GenerateContentRequest(
                        contents = listOf(Content(parts = listOf(Part(text = prompt))))
                    )
                    
                    val apiKey = BuildConfig.GEMINI_API_KEY
                    val response = withContext(Dispatchers.IO) {
                        GeminiClient.apiService.generateContent(apiKey, request)
                    }
                    
                    val summaryText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (summaryText != null) {
                        repository.updateDocument(doc.copy(summary = summaryText))
                    } else {
                        _errorMessage.value = "Unable to extract summary from AI model response."
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to analyze document: ${e.localizedMessage ?: e.message}"
            } finally {
                _isAnalyzingDoc.value = false
            }
        }
    }

    fun addDocumentAndAnalyze(title: String, content: String) {
        viewModelScope.launch {
            val docId = repository.createDocument(title, content)
            generateDocumentSummary(docId.toInt())
        }
    }

    fun deleteDocument(id: Int) {
        viewModelScope.launch {
            repository.deleteDocument(id)
            if (_selectedDocumentId.value == id) {
                _selectedDocumentId.value = null
                val currConvoId = _activeConversationId.value
                if (currConvoId != null) {
                    val convo = repository.getConversationById(currConvoId)
                    if (convo != null) {
                        repository.updateConversation(convo.copy(linkedDocumentId = null))
                    }
                }
            }
        }
    }

    // --- Message Sending Workflow with Conversational Context & Document Context ---

    fun sendMessage(text: String, isVoice: Boolean = false, autoSpeakResponse: Boolean = false) {
        if (text.isBlank()) return

        viewModelScope.launch {
            var convoId = _activeConversationId.value
            val docId = _selectedDocumentId.value

            if (convoId == null) {
                // Instantly generate a clean title from first user query
                val cleanTitle = if (text.length > 24) text.take(24) + "..." else text
                val newId = repository.createConversation(cleanTitle, docId)
                convoId = newId.toInt()
                _activeConversationId.value = convoId
            }

            // Save user message block to database
            repository.addMessage(convoId, "user", text, isVoice)
            _isGenerating.value = true
            _errorMessage.value = null

            try {
                // Fetch existing message history to compose chat memory
                val historicalMessages = withContext(Dispatchers.IO) {
                    repository.getMessagesForConversation(convoId!!)
                }

                // Map database entries to Retrofit API Content array
                val requestContents = historicalMessages.map { msg ->
                    val apiRole = if (msg.role == "user") "user" else "model"
                    Content(role = apiRole, parts = listOf(Part(text = msg.content)))
                }

                // Pre-configure systemic instruction to inject documents context if linked
                var systemInstructionContent: Content? = null
                if (docId != null) {
                    val document = repository.getDocumentById(docId)
                    if (document != null) {
                        val instructionText = """
                            You are VoxDoc AI, an intelligent conversational ChatGPT clone that integrates real-time document analysis and voice interaction features.
                            You are currently analyzing the document titled: "${document.title}".
                            
                            DOCUMENT CONTENT:
                            ${document.content}
                            
                            INSTRUCTIONS:
                            1. Answer all user questions precisely referencing this document material in real-time.
                            2. Keep responses highly informative, engaging, but streamlined so that they are pleasant and flow naturally when read out loud using text-to-speech.
                            3. Avoid using heavy markdown, nested bullet lists, or large code tables unless absolutely necessary, to ensure excellent speech transcription fluidity.
                        """.trimIndent()
                        systemInstructionContent = Content(parts = listOf(Part(text = instructionText)))
                    }
                } else {
                    val fallbackInstruction = "You are VoxDoc AI, an intelligent ChatGPT clone with advanced voice interactions and document analysis features. Keep responses concise, clear, informative, and naturally suited to verbal dictation."
                    systemInstructionContent = Content(parts = listOf(Part(text = fallbackInstruction)))
                }

                // Build Request
                val request = GenerateContentRequest(
                    contents = requestContents,
                    systemInstruction = systemInstructionContent
                )

                // Call REST endpoint
                val apiKey = BuildConfig.GEMINI_API_KEY
                val response = withContext(Dispatchers.IO) {
                    GeminiClient.apiService.generateContent(apiKey, request)
                }

                val aiText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (aiText != null) {
                    // Save response
                    repository.addMessage(convoId, "model", aiText, isVoice = false)
                    
                    // Emit talk session event if autoSpeak is checked
                    if (autoSpeakResponse) {
                        _speakEvent.emit(aiText)
                    }
                } else {
                    val errorMessageDetail = "AI model completed generation with empty output. Safety configs or prompt limits might have been triggered."
                    _errorMessage.value = errorMessageDetail
                    repository.addMessage(convoId, "model", "I encountered an error analyzing your request. $errorMessageDetail", isVoice = false)
                }

            } catch (e: Exception) {
                val errorMsg = "API Connection Error: ${e.localizedMessage ?: e.message}"
                _errorMessage.value = errorMsg
                // Save an error notice in chat log for user convenience
                repository.addMessage(convoId, "model", "I couldn't contact the AI servers. Please ensure your GEMINI_API_KEY is configured in the AI Studio Secrets panel.\n\n$errorMsg", isVoice = false)
            } finally {
                _isGenerating.value = false
            }
        }
    }
}

// Simple Factory provider to connect ViewModel cleanly in MainActivity
class VoxDocViewModelFactory(private val repository: ChatRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VoxDocViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VoxDocViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class context")
    }
}
