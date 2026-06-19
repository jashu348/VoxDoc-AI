package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun VoiceCallPanel(
    statusText: String, // "Connecting...", "Listening...", "Thinking...", "Speaking..."
    volume: Float, // 0.0 to 1.0 representing microphone signal strength
    isMuted: Boolean,
    onMuteToggle: () -> Unit,
    onEndCall: () -> Unit,
    userSpeechSnippet: String, // live speech transcription preview
    aiSpeechSnippet: String, // live ai response preview
    modifier: Modifier = Modifier
) {
    // Elegant theme-colors for the glowing voice elements matching Sophisticated Dark
    val ringColor1 = Color(0xFFD0BCFF) // Sophisticated Lavender
    val ringColor2 = Color(0xFFB6EA8E) // Mint Green (representing green voice data flow)
    
    // Infinite animation setup for baseline breath pulse
    val infiniteTransition = rememberInfiniteTransition(label = "voice_ring_pulse")
    val baselineScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    // Derived scaling factors reacting in real-time to active vocal volume levels
    val voiceScaleFactor = (1.0f + (volume * 1.5f)) * baselineScale
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1C1B1F), // Sophisticated Dark Charcoal
                        Color(0xFF2B2930), // Dark Purple/Carbon
                        Color(0xFF1C1B1F)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Starry backdrop/particles or subtle gradients
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            // Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 32.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "VOXDOC LIVE CALL",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Interactive Vocal Mode",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Central Glowing Call Interface of Concentric Pulsing Rings
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(280.dp)
                    .weight(1f)
            ) {
                // Outer ring
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .scale(voiceScaleFactor * 0.9f)
                        .background(
                            color = (if (statusText.contains("Speak")) ringColor2 else ringColor1).copy(alpha = 0.08f),
                            shape = CircleShape
                        )
                )

                // Middle ring
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(voiceScaleFactor * 1.0f)
                        .background(
                            color = (if (statusText.contains("Speak")) ringColor2 else ringColor1).copy(alpha = 0.15f),
                            shape = CircleShape
                        )
                )

                // Core Sphere
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(if (statusText.contains("Listen")) voiceScaleFactor else 1.0f)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (statusText.contains("Speak")) ringColor2 else ringColor1,
                                    (if (statusText.contains("Speak")) ringColor2 else ringColor1).copy(alpha = 0.7f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Voice State Icon",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Transcript Subtitles (Highly requested for real-time validation!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status Information Text
                Text(
                    text = statusText.uppercase(),
                    color = if (statusText.contains("Listen")) ringColor2 else ringColor1,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Surface(
                    shape = CardDefaults.shape,
                    color = Color.White.copy(alpha = 0.05f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (statusText.contains("Listen") || statusText.contains("Ready")) {
                            Text(
                                text = userSpeechSnippet.ifBlank { "Speak to VoxDoc AI now..." },
                                color = Color.White.copy(alpha = 0.9f),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = aiSpeechSnippet.ifBlank { "[Generating response...]" },
                                color = MaterialTheme.colorScheme.primaryContainer,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mute microphone
                IconButton(
                    onClick = onMuteToggle,
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            color = if (isMuted) Color.Red.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f),
                            shape = CircleShape
                        )
                        .testTag("mute_call_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Toggle Mute",
                        tint = if (isMuted) Color.Red else Color.White
                    )
                }

                // End call button (red, circular)
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            color = Color(0xFFEF4444),
                            shape = CircleShape
                        )
                        .testTag("end_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Live Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Audio configuration indicator
                IconButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Speaker Volume Indicative Status Only",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
