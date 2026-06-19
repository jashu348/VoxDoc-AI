package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.VoxDocViewModel
import com.example.data.model.Conversation
import com.example.data.model.Document
import com.example.ui.components.ChatSection
import com.example.ui.components.DocumentSection
import com.example.ui.components.VoiceCallPanel
import com.example.utils.VoiceController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: VoxDocViewModel,
    voiceController: VoiceController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Retrieve global states
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val selectedDocumentId by viewModel.selectedDocumentId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val isAnalyzingDoc by viewModel.isAnalyzingDoc.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    // Selected navigation tab (0 = Text Conversation, 1 = Documents Vault)
    var selectedTab by remember { mutableStateOf(0) }

    // Immersive voice call states
    var isVoiceCallModeActive by remember { mutableStateOf(false) }
    var voiceCallStatusText by remember { mutableStateOf("Connecting...") }
    var micSignalVolume by remember { mutableStateOf(0f) }
    var userSpeechSubtitleText by remember { mutableStateOf("") }
    var aiSpeechSubtitleText by remember { mutableStateOf("") }
    var isMicMuted by remember { mutableStateOf(false) }

    // Text field dictation states
    var isLocalDictationActive by remember { mutableStateOf(false) }
    var liveDictationText by remember { mutableStateOf("") }

    // Auto speech readout
    var isAutoSpeakEnabled by remember { mutableStateOf(false) }

    // Audio recording micro-permission assertion
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasMicPermission = granted
            if (!granted) {
                Toast.makeText(context, "Microphone permission is required to operate voice features", Toast.LENGTH_SHORT).show()
            }
        }
    )

    fun checkAndRequestPermission(onGranted: () -> Unit) {
        if (hasMicPermission) {
            onGranted()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Hands-free calling engine initiator
    fun triggerVoiceCallLoop() {
        if (!isVoiceCallModeActive) return
        
        micSignalVolume = 0f
        voiceCallStatusText = "Listening..."
        
        voiceController.startListening(
            onResult = { speech ->
                if (speech.isNotBlank()) {
                    userSpeechSubtitleText = speech
                    voiceController.stopListening()
                    voiceCallStatusText = "Thinking..."
                    
                    // Route spoken voice to chat stream prompting autoSpeak completion callback
                    viewModel.sendMessage(speech, isVoice = true, autoSpeakResponse = true)
                }
            },
            onError = { err ->
                if (isVoiceCallModeActive) {
                    userSpeechSubtitleText = "[Signal: $err]"
                    // Auto-retry or wait instruction
                    scope.launch {
                        delay(2000)
                        if (isVoiceCallModeActive && voiceCallStatusText == "Listening...") {
                            triggerVoiceCallLoop()
                        }
                    }
                }
            },
            onVolumeChanged = { vol ->
                if (!isMicMuted) {
                    micSignalVolume = vol
                } else {
                    micSignalVolume = 0f
                }
            }
        )
    }

    fun startVoiceCallMode() {
        voiceController.stopSpeaking()
        isVoiceCallModeActive = true
        voiceCallStatusText = "Connecting..."
        userSpeechSubtitleText = ""
        aiSpeechSubtitleText = ""
        
        checkAndRequestPermission {
            triggerVoiceCallLoop()
        }
    }

    fun endVoiceCallMode() {
        isVoiceCallModeActive = false
        voiceController.stopSpeaking()
        voiceController.stopListening()
    }

    // Local Text Dictation trigger (Click microphone in normal composer)
    fun toggleLocalDictation() {
        if (isLocalDictationActive) {
            voiceController.stopListening()
            isLocalDictationActive = false
        } else {
            checkAndRequestPermission {
                isLocalDictationActive = true
                liveDictationText = ""
                voiceController.startListening(
                    onResult = { text ->
                        liveDictationText = text
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        isLocalDictationActive = false
                    }
                )
            }
        }
    }

    // Launch speech events collector to hook into ViewModel prompt replies
    LaunchedEffect(Unit) {
        viewModel.speakEvent.collectLatest { responseText ->
            if (isVoiceCallModeActive) {
                // Switch Live Call view to Speech Outflow
                voiceController.stopListening()
                aiSpeechSubtitleText = responseText
                voiceCallStatusText = "Speaking..."
                
                voiceController.speak(responseText, onComplete = {
                    if (isVoiceCallModeActive) {
                        // Re-trigger user listening recursively (hands-free call!)
                        triggerVoiceCallLoop()
                    }
                })
            } else if (isAutoSpeakEnabled) {
                // Speak out in traditional text chat automatically
                voiceController.speak(responseText)
            }
        }
    }

    // Global Error notification alerts
    LaunchedEffect(errorMessage) {
        errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    // Immersive screen override
    if (isVoiceCallModeActive) {
        VoiceCallPanel(
            statusText = voiceCallStatusText,
            volume = micSignalVolume,
            isMuted = isMicMuted,
            onMuteToggle = {
                isMicMuted = !isMicMuted
                if (isMicMuted) {
                    voiceController.stopListening()
                } else {
                    triggerVoiceCallLoop()
                }
            },
            onEndCall = { endVoiceCallMode() },
            userSpeechSnippet = userSpeechSubtitleText,
            aiSpeechSnippet = aiSpeechSubtitleText
        )
    } else {
        // --- Traditional Drawer Scaffold App Shell ---
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(300.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Drawer Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Logo",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "VoxDoc Chat AI",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "GPT Intelligent Desk",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        // Start New Conversation Button
                        NavigationDrawerItem(
                            label = { Text("New Conversation", fontWeight = FontWeight.Bold) },
                            selected = false,
                            onClick = {
                                viewModel.startNewChat()
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = "New") },
                            modifier = Modifier.padding(bottom = 16.dp).testTag("drawer_new_chat_btn")
                        )

                        Text(
                            "CHATS ARCHIVE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Scrollable Chats History List
                        if (conversations.isEmpty()) {
                            Text(
                                "No active chat logs.",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(conversations, key = { it.id }) { convo ->
                                    val isSelected = convo.id == activeConversationId
                                    
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                            )
                                            .clickable {
                                                viewModel.selectConversation(convo.id)
                                                scope.launch { drawerState.close() }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("drawer_convo_${convo.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        
                                        Text(
                                            text = convo.title,
                                            fontSize = 13.sp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(
                                            onClick = { viewModel.deleteConversation(convo.id) },
                                            modifier = Modifier.size(24.dp).testTag("drawer_delete_convo_${convo.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(16.dp))

                        // Documents Quick stats at bottom of drawer
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTab = 1 // Navigate to docs
                                    scope.launch { drawerState.close() }
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "Files",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Document Bank (${documents.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                val activeTitle = conversations.find { it.id == activeConversationId }?.title ?: "VoxDoc AI Chat"
                                Text(
                                    text = if (selectedTab == 0) activeTitle else "Documents vault",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Status: Online",
                                    fontSize = 10.sp,
                                    color = Color(0xFFB6EA8E) // live green indicator
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_menu_btn")
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Open Drawer")
                            }
                        },
                        actions = {
                            if (selectedTab == 0) {
                                IconButton(
                                    onClick = { viewModel.startNewChat() },
                                    modifier = Modifier.testTag("new_chat_top_bar_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "New chat")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        )
                    )
                },
                bottomBar = {
                    NavigationBar(
                        tonalElevation = 3.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.ChatBubble, contentDescription = null) },
                            label = { Text("GPT Chat", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("nav_tab_chat")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Description, contentDescription = null) },
                            label = { Text("Documents Hub", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("nav_tab_docs")
                        )
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    if (selectedTab == 0) {
                        ChatSection(
                            messages = messages,
                            documents = documents,
                            selectedDocumentId = selectedDocumentId,
                            isGenerating = isGenerating,
                            onSendMessage = { text, voice ->
                                viewModel.sendMessage(text, isVoice = voice, autoSpeakResponse = isAutoSpeakEnabled)
                            },
                            onSpeakMessage = { content ->
                                voiceController.stopSpeaking()
                                voiceController.speak(content)
                            },
                            onStopSpeaking = { voiceController.stopSpeaking() },
                            onAttachDocument = { docId ->
                                viewModel.selectDocumentForActiveChat(docId)
                            },
                            onStartVoiceCallMode = { startVoiceCallMode() },
                            isVoiceListening = isLocalDictationActive,
                            onToggleVoiceDictation = { toggleLocalDictation() },
                            dictationLiveText = liveDictationText,
                            autoSpeakEnabled = isAutoSpeakEnabled,
                            onToggleAutoSpeak = { isAutoSpeakEnabled = !isAutoSpeakEnabled }
                        )
                    } else {
                        DocumentSection(
                            documents = documents,
                            onAddDocument = { title, body ->
                                viewModel.addDocumentAndAnalyze(title, body)
                            },
                            onDeleteDocument = { id ->
                                viewModel.deleteDocument(id)
                            },
                            onAnalyzeDocument = { id ->
                                viewModel.generateDocumentSummary(id)
                            },
                            isAnalyzing = isAnalyzingDoc,
                            onAttachToChat = { id ->
                                viewModel.selectDocumentForActiveChat(id)
                                selectedTab = 0 // shift to chat screen
                            }
                        )
                    }
                }
            }
        }
    }
}
