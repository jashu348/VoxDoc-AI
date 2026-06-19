package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Document
import com.example.data.model.Message
import kotlinx.coroutines.launch

@Composable
fun ChatSection(
    messages: List<Message>,
    documents: List<Document>,
    selectedDocumentId: Int?,
    isGenerating: Boolean,
    onSendMessage: (String, Boolean) -> Unit, // text, whether it is a voice input
    onSpeakMessage: (String) -> Unit, // reads a text using TTS
    onStopSpeaking: () -> Unit,
    onAttachDocument: (Int?) -> Unit,
    onStartVoiceCallMode: () -> Unit, // starts full call screen
    isVoiceListening: Boolean, // is local dictation mic active
    onToggleVoiceDictation: () -> Unit, // start/stop local dictation
    dictationLiveText: String, // live voice-to-text text
    autoSpeakEnabled: Boolean,
    onToggleAutoSpeak: () -> Unit,
    modifier: Modifier = Modifier
) {
    var textInput by remember { mutableStateOf("") }
    var showDocSelectorDropdown by remember { mutableStateOf(false) }
    
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Sync input box when dictation returns a fresh result
    LaunchedEffect(dictationLiveText) {
        if (dictationLiveText.isNotBlank()) {
            textInput = dictationLiveText
        }
    }

    // Scroll to bottom when a new message arrives
    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            coroutineScope.launch {
                listState.animateScrollToItem(messages.size - 1)
            }
        }
    }

    // Find the attached document title
    val attachedDoc = documents.find { it.id == selectedDocumentId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- Top Context and Control Panel ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Attached document badge/button
            Box {
                if (attachedDoc != null) {
                    InputChip(
                        selected = true,
                        onClick = { showDocSelectorDropdown = true },
                        label = {
                            Text(
                                "Replying re: ${attachedDoc.title}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 11.sp
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove document",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onAttachDocument(null) }
                                    .testTag("detach_doc_chip")
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.widthIn(max = 200.dp).testTag("doc_link_chip")
                    )
                } else {
                    OutlinedButton(
                        onClick = { showDocSelectorDropdown = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("open_attach_dropdown_btn")
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Link Doc", fontSize = 11.sp)
                    }
                }

                // Dropdown to associate document context directly
                DropdownMenu(
                    expanded = showDocSelectorDropdown,
                    onDismissRequest = { showDocSelectorDropdown = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("None (Normal AI Chat)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        onClick = {
                            onAttachDocument(null)
                            showDocSelectorDropdown = false
                        },
                        modifier = Modifier.testTag("attach_none_dropdown_item")
                    )
                    
                    if (documents.isNotEmpty()) {
                        Divider()
                        documents.forEach { doc ->
                            DropdownMenuItem(
                                text = { Text(doc.title, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {
                                    onAttachDocument(doc.id)
                                    showDocSelectorDropdown = false
                                },
                                modifier = Modifier.testTag("attach_doc_${doc.id}_dropdown_item")
                            )
                        }
                    } else {
                        DropdownMenuItem(
                            text = { Text("No documents saved yet. Create one!", fontSize = 11.sp, color = Color.Gray) },
                            onClick = { showDocSelectorDropdown = false },
                            enabled = false
                        )
                    }
                }
            }

            // Realvoice Interactive Trigger Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Auto-speak toggle
                IconButton(
                    onClick = onToggleAutoSpeak,
                    modifier = Modifier.size(36.dp).testTag("toggle_autospeak_btn")
                ) {
                    Icon(
                        imageVector = if (autoSpeakEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = "Toggle Auto-speak Response",
                        tint = if (autoSpeakEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Fully Interactive Live Voice Call Screen trigger
                Button(
                    onClick = onStartVoiceCallMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("live_call_trigger_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneInTalk,
                        contentDescription = "Voice Call Mode",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Live Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        // --- Message list ---
        Box(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .weight(1f)
        ) {
            if (messages.isEmpty()) {
                // Large descriptive ChatGPT styled prompt card
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "ChatGPT Logo AI",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Introducing VoxDoc AI",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "A ChatGPT clone combining smart document intelligence and real-time talk sessions.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("💡 Try typing a question normally", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("📚 Link a document above to ground research in files", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("📞 Hit 'Live Call' for an immersive, fully voiced conversation", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { message ->
                        val isUser = message.role == "user"
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            // System avatar for Model response
                            if (!isUser) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "AI",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            // Speech message bubble
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 16.dp
                                ),
                                color = if (isUser) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .testTag(if (isUser) "user_msg_bubble" else "model_msg_bubble")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = message.content,
                                        color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp
                                    )

                                    // Controls inside assistant message (Speech trigger!)
                                    if (!isUser) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            IconButton(
                                                onClick = { onSpeakMessage(message.content) },
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .testTag("speak_msg_btn_${message.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.VolumeUp,
                                                    contentDescription = "Speak assistant text aloud",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // User spacer/indicator
                            if (isUser) {
                                Spacer(modifier = Modifier.width(4.dp))
                                if (message.isVoice) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardVoice,
                                        contentDescription = "Sent via voice",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .align(Alignment.Bottom)
                                    )
                                }
                            }
                        }
                    }

                    // System typing loader
                    if (isGenerating) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "AI Loading",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp).testTag("typing_indicator")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            "VoxDoc AI is processing...",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Bottom Text Input Keyboard Composer ---
        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(6.dp)
            ) {
                // Active voice listening notification (Dictation)
                if (isVoiceListening) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Listening to your speech... Speak now!",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Tap Mic to Stop",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onToggleVoiceDictation() }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Speech Dictation Microphone Toggle Button
                    IconButton(
                        onClick = onToggleVoiceDictation,
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                color = if (isVoiceListening) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                shape = CircleShape
                            )
                            .testTag("mic_dictation_btn")
                    ) {
                        Icon(
                            imageVector = if (isVoiceListening) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Voice Dictation",
                            tint = if (isVoiceListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Text Input box
                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("What did you want to ask VoxDoc AI?", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prompt_input_field"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        maxLines = 4
                    )

                    // Send text button
                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                onSendMessage(textInput, isVoiceListening)
                                textInput = "" // Clear inbox
                                if (isVoiceListening) {
                                    onToggleVoiceDictation() // Disable dictation
                                }
                            }
                        },
                        enabled = textInput.isNotBlank(),
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (textInput.isNotBlank()) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape
                            )
                            .testTag("send_msg_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Send prompt Message",
                            tint = if (textInput.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
