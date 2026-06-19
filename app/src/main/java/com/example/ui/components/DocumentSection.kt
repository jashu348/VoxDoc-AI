package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Document

@Composable
fun DocumentSection(
    documents: List<Document>,
    onAddDocument: (String, String) -> Unit,
    onDeleteDocument: (Int) -> Unit,
    onAnalyzeDocument: (Int) -> Unit,
    isAnalyzing: Boolean,
    onAttachToChat: (Int) -> Unit, // selects doc context and navigates to Chat tab
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var expandedDocumentId by remember { mutableStateOf<Int?>(null) }

    // Standard Template Data
    val earningsTemplateTitle = "Quarterly Earnings Report (Q1 2026)"
    val earningsTemplateContent = """
        VOXTECH ENTERPRISES - Q1 FY2026 EARNINGS SPECIFICATION
        Date Period: Jan 1, 2026 - Mar 31, 2026
        
        1. FINANCIAL STATEMENTS SUMMARY:
        - Total Revenue: ${'$'}14.2M (Up 18% YoY, compared to ${'$'}12.0M in Q1 2025).
        - Gross Margin: 68.4% (Down 1.2% due to increased cloud infrastructure spends).
        - Operating Income: ${'$'}4.2M.
        - Strategic Cash Flow: ${'$'}5.8M.
        
        2. DIVISION OUTCOMES:
        - Enterprise Services SaaS: ${'$'}8.5M Revenue. Key driver: Large contracts in European Sector.
        - AI Core APIs (API-Gateway): ${'$'}3.8M Revenue (Up 115% YoY). Extreme usage in LLM embeddings integrations.
        - Hardware & Sensors: ${'$'}1.9M Revenue (Stagnated).
        
        3. CASH & CAPITAL SPENDS:
        - Research and Development (R&D): ${'$'}3.5M.
        - Sales Operations: ${'$'}2.1M.
        - Cloud Infrastructure Spends (GCP/AWS): ${'$'}1.8M (Increased significantly due to computing costs of scaling real-time engines).
        
        4. OUTLOOK & STRATEGIC RECOMMENDATIONS:
        - Projected Q2 Total Revenue: ${'$'}15M - ${'$'}15.8M.
        - Core Threat: Escalating compute budgets. Suggested optimization: Implement caching layers and edge models.
    """.trimIndent()

    val specTemplateTitle = "Software Spec v2.4 (Gateway)"
    val specTemplateContent = """
        SYSTEM ARCHITECTURE BLUEPRINT - EDGE APIS (V2.4)
        Status: APPROVED | Lead Architect: Dr. Elena Vance
        
        1. CORE GATEWAY DEFINITION:
        The Edge API-Gateway manages route interception, authentication validation, and rate balancing across all cluster networks.
        
        2. INFRASTRUCTURE INSTANCES:
        - Load Balancer: Nginx Multi-proxy with TCP level-4 routing.
        - Cluster Node Engine: Node v22.10.x running on Docker Containers within Google Kubernetes Engine (GKE).
        - Cache Storage: In-memory Redis Enterprise Cluster (3 master nodes, 3 slave backup instances).
        - Local Persistence DB: Google Cloud Spanner (Multi-region globally coordinated).
        
        3. RATE-LIMITING CONFIGURATION:
        - Level-1 Authentication Token: 120 requests/minute (RPM). Burst up to 180 RPM for 10 seconds.
        - Enterprise Tier Token: 10,000 requests/minute. No sudden limit drops during load surges.
        - IP-based anonymous gateway: 15 requests/minute.
        
        4. ERROR HANDLING AND FAULT TOLERANCE:
        - 502 Bad Gateway: Retries once; if failed, falls back to static cache from Redis memory.
        - 429 Too Many Requests: Custom JSON format stating rate quotas. Returns Retry-After headers.
    """.trimIndent()

    val dietTemplateTitle = "Nutritional & Caloric Breakdown Plan"
    val dietTemplateContent = """
        EXECUTIVE HEALTH & WELLNESS DIETARY Blueprints
        Caloric Target: 2,200 kcal/day | Focus: Muscle Synthesis & Micronutrient Saturation
        
        1. STRATEGIC NUTRITION TARGETS:
        - Protein Ratio: 160g (640 kcal, 29%)
        - Complex Carbohydrates: 220g (880 kcal, 40%)
        - Healthy Unsaturated Fats: 75g (675 kcal, 31%)
        - Insoluble Dietary Fiber Target: 35g minimum per day.
        
        2. MEAL OUTLINES & INGREDIENT INSTRUCTIONS:
        - BREAKFAST (7:30 AM):
          * 3 large eggs poached + 100g fresh Spinach wilted.
          * 70g organic Rolled Oats with 150ml unsweetened Almond Milk and 50g fresh Blueberries.
          * Calorie sum: 540 kcal. Protein: 32g.
        - LUNCH (1:00 PM):
          * 180g grilled Skinless Chicken Breast.
          * 150g baked Sweet Potato + 120g steamed Broccoli spears with 10ml Extra Virgin Olive Oil.
          * Calorie sum: 620 kcal. Protein: 52g.
        - AFTERNOON SNACK (4:30 PM):
          * 30g raw Walnuts + 1 scoop Whey Protein isolate with water.
          * Calorie sum: 310 kcal. Protein: 28g.
        - DINNER (8:00 PM):
          * 150g baked Wild Salmon fillet.
          * 100g cooked Brown Basmati Rice + 150g mixed Salad Greens.
          * Calorie sum: 730 kcal. Protein: 48g.
    """.trimIndent()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Upper Intro and Action Row
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Document Icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Document Analysis Library",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Upload custom texts or utilize our high-fidelity enterprise templates below to query specific clauses, stats, or codes in real-time.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        // Templates Header and Buttons
        Text(
            text = "FAST TEST TEMPLATES",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onAddDocument(earningsTemplateTitle, earningsTemplateContent) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).testTag("template_earnings_btn")
            ) {
                Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Earnings", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = { onAddDocument(specTemplateTitle, specTemplateContent) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).testTag("template_spec_btn")
            ) {
                Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Code Spec", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = { onAddDocument(dietTemplateTitle, dietTemplateContent) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).testTag("template_diet_btn")
            ) {
                Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Nutrition", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Actions: List Title and New Doc FAB Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "YOUR SAVED DOCUMENTS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                letterSpacing = 1.sp
            )

            Button(
                onClick = { showCreateDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.testTag("add_custom_doc_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add New", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Custom", fontSize = 11.sp)
            }
        }

        // Documents list
        if (documents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudQueue,
                        contentDescription = "Empty Library",
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "No documents loaded yet",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    Text(
                        "Click a Fast Test Template above to instantly populate complex analytical texts!",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(documents, key = { it.id }) { doc ->
                    val isExpanded = doc.id == expandedDocumentId
                    
                    ElevatedCard(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedDocumentId = if (isExpanded) null else doc.id
                            }
                            .testTag("doc_item_${doc.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Article,
                                        contentDescription = "Doc",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = doc.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand details",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Words: ${doc.content.split("\\s+".toRegex()).size}  |  Characters: ${doc.content.length}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )

                            // Summary preview if collapsed but summary exists
                            if (!isExpanded && !doc.summary.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "AI Overview: ${doc.summary}",
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .background(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .padding(6.dp)
                                )
                            }

                            // Expanded view showing content and detailed AI summary
                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 16.dp)
                                ) {
                                    Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Content Panel
                                    Text(
                                        text = "DOCUMENT RAW TEXT:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp)
                                            .padding(vertical = 6.dp)
                                    ) {
                                        LazyColumn(
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            item {
                                                Text(
                                                    text = doc.content,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    // Summary Panel
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "AI-GENERATED INTELLIGENCE SUMMARY:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp)
                                            .background(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.04f),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .padding(12.dp)
                                    ) {
                                        if (isAnalyzing && expandedDocumentId == doc.id) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Spanning Document via Gemini...", fontSize = 12.sp)
                                            }
                                        } else if (doc.summary.isNullOrBlank()) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                                            ) {
                                                Text("No AI summary generated yet.", fontSize = 12.sp, color = Color.Gray)
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Button(
                                                    onClick = { onAnalyzeDocument(doc.id) },
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                                    modifier = Modifier.testTag("analyze_btn_${doc.id}")
                                                ) {
                                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Synthesize with AI", fontSize = 11.sp)
                                                }
                                            }
                                        } else {
                                            Column {
                                                Text(
                                                    text = doc.summary,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(12.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.End,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { onAnalyzeDocument(doc.id) },
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        modifier = Modifier.testTag("reanalyze_btn_${doc.id}")
                                                    ) {
                                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Refresh Analysis", fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Actions Bottom Row
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Delete Document button
                                        TextButton(
                                            onClick = { onDeleteDocument(doc.id) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.testTag("delete_doc_${doc.id}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Delete Doc", fontSize = 12.sp)
                                        }

                                        // Attach to Chat button
                                        Button(
                                            onClick = { onAttachToChat(doc.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                            modifier = Modifier.testTag("attach_convo_doc_${doc.id}")
                                        ) {
                                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Attach", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Ask Active Chat About This", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // New Document Creation Dialogue Box
    if (showCreateDialog) {
        var docTitle by remember { mutableStateOf("") }
        var docContent by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showCreateDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Import New Document",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = docTitle,
                        onValueChange = { docTitle = it },
                        label = { Text("Document Title") },
                        placeholder = { Text("e.g. Sales Ledger June") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("dialog_doc_title"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = docContent,
                        onValueChange = { docContent = it },
                        label = { Text("Document Core Content") },
                        placeholder = { Text("Paste reports, spec sheets, dietary caloric targets, logs, or general research text files here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .padding(bottom = 16.dp)
                            .testTag("dialog_doc_content"),
                        maxLines = 10
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showCreateDialog = false }
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (docTitle.isNotBlank() && docContent.isNotBlank()) {
                                    onAddDocument(docTitle, docContent)
                                    showCreateDialog = false
                                }
                            },
                            enabled = docTitle.isNotBlank() && docContent.isNotBlank(),
                            modifier = Modifier.testTag("save_doc_dialog_btn")
                        ) {
                            Text("Save & Analyze")
                        }
                    }
                }
            }
        }
    }
}
