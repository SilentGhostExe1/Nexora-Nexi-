package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalizedStrings
import com.example.data.AgentAccentKey
import com.example.data.AgentRole
import com.example.data.AgentStatus
import com.example.data.SubAgent
import com.example.ui.DataState
import com.example.ui.components.LivePresenceDot
import com.example.ui.components.agentAccentColor
import com.example.ui.components.agentRoleIcon
import com.example.ui.components.agentRoleLabel
import com.example.ui.components.agentStatusColor
import com.example.ui.components.agentStatusLabel
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet

@Composable
fun AgentsScreen(
    strings: LocalizedStrings,
    agentsState: DataState<List<SubAgent>>,
    isSpawningAgents: Boolean,
    openCreateInitially: Boolean,
    autoSpawnEnabled: Boolean = true,
    onToggleAutoSpawn: (Boolean) -> Unit = {},
    onClearOpenCreate: () -> Unit,
    onCreateAgent: (name: String, role: AgentRole, roleTitle: String, instructions: String, accent: AgentAccentKey) -> Unit,
    onUpdateAgent: (id: String, name: String, role: AgentRole, roleTitle: String, instructions: String, accent: AgentAccentKey) -> Unit,
    onToggleAgentPause: (SubAgent) -> Unit,
    onDeleteAgent: (String) -> Unit,
    onSpawnTeamWithAi: (goal: String) -> Unit,
    onAssignMissionToAgent: (SubAgent) -> Unit,
    onChatWithAgent: (SubAgent) -> Unit,
    onOpenGroupChat: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var editingAgent by remember { mutableStateOf<SubAgent?>(null) }
    var showCreateSheet by remember(openCreateInitially) { mutableStateOf(openCreateInitially) }
    var showSpawnSheet by remember { mutableStateOf(false) }

    val agents = (agentsState as? DataState.Success)?.data.orEmpty()
    val mascotPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_syncmuse_mascot_1798649109121)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Main Orchestrator Banner
        item(key = "agents_orchestrator") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(AuroraViolet.copy(alpha = 0.7f), AuroraTeal.copy(alpha = 0.6f))),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = R.drawable.img_syncmuse_mascot_1798649109121,
                            contentDescription = "Nexora Nexi",
                            placeholder = mascotPreview,
                            error = mascotPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, Brush.linearGradient(listOf(AuroraTeal, AuroraViolet)), CircleShape),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nexora Nexi",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.agentsOrchestratorSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { showSpawnSheet = true },
                            enabled = !isSpawningAgents,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraViolet,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("auto_spawn_agents_btn"),
                        ) {
                            if (isSpawningAgents) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(strings.agentsSpawnAi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showCreateSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_agent_manual_btn"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.agentsAddManual, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Autonomous Self-Creation toggle card
        item(key = "agents_auto_spawn_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                border = BorderStroke(
                    1.dp,
                    if (autoSpawnEnabled) AuroraTeal.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (autoSpawnEnabled) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.autoSpawnTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.autoSpawnSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = autoSpawnEnabled,
                        onCheckedChange = onToggleAutoSpawn,
                        modifier = Modifier.testTag("toggle_auto_spawn_agents"),
                    )
                }
            }
        }

        // Group Chat CTA card
        item(key = "agents_group_chat_cta") {
            Surface(
                onClick = onOpenGroupChat,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(AuroraMagenta.copy(alpha = 0.65f), AuroraViolet.copy(alpha = 0.55f))),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .testTag("agents_open_group_chat_btn"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AuroraMagenta.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = strings.chatGroupCtaTitle,
                            tint = AuroraMagenta,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.chatGroupCtaTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${strings.chatGroupCtaSubtitle} · ${strings.chatGroupMembersCount(agents.size + 1)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = null,
                        tint = AuroraMagenta,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (agents.isEmpty()) {
            item(key = "agents_empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AuroraViolet,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = strings.agentsEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.agentsEmptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(agents, key = { it.id }) { agent ->
                SubAgentCard(
                    agent = agent,
                    strings = strings,
                    onAssignMission = { onAssignMissionToAgent(agent) },
                    onChat = { onChatWithAgent(agent) },
                    onTogglePause = { onToggleAgentPause(agent) },
                    onEdit = { editingAgent = agent },
                    onDelete = { onDeleteAgent(agent.id) },
                )
            }
        }
    }

    if (showCreateSheet || editingAgent != null) {
        AgentEditorSheet(
            strings = strings,
            existing = editingAgent,
            onSave = { name, role, roleTitle, instructions, accent ->
                val current = editingAgent
                if (current == null) {
                    onCreateAgent(name, role, roleTitle, instructions, accent)
                } else {
                    onUpdateAgent(current.id, name, role, roleTitle, instructions, accent)
                }
                showCreateSheet = false
                editingAgent = null
                onClearOpenCreate()
            },
            onDismiss = {
                showCreateSheet = false
                editingAgent = null
                onClearOpenCreate()
            },
        )
    }

    if (showSpawnSheet) {
        SpawnTeamSheet(
            strings = strings,
            onSpawn = { goal ->
                onSpawnTeamWithAi(goal)
                showSpawnSheet = false
            },
            onDismiss = { showSpawnSheet = false },
        )
    }
}

@Composable
private fun SubAgentCard(
    agent: SubAgent,
    strings: LocalizedStrings,
    onAssignMission: () -> Unit,
    onChat: () -> Unit,
    onTogglePause: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = agentAccentColor(agent.accentKey)
    val status = AgentStatus.fromRaw(agent.status)
    val statusColor = agentStatusColor(status)
    val isPaused = status == AgentStatus.PAUSED

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_card_${agent.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.5.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = agentRoleIcon(agent.role),
                        contentDescription = agent.name,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = agent.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LivePresenceDot(color = statusColor, isPulsing = status == AgentStatus.WORKING)
                    }
                    Text(
                        text = "${agent.roleTitle} · ${agentStatusLabel(status, strings)} · ${strings.agentCompletedRuns(agent.completedCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }

            if (agent.instructions.isNotBlank()) {
                Text(
                    text = agent.instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (agent.currentTask.isNotBlank() && status == AgentStatus.WORKING) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = agent.currentTask,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Button(
                    onClick = onAssignMission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF06071A),
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("assign_mission_${agent.id}"),
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(strings.agentAssignMission, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onChat,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.ChatBubble, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(strings.agentChatAction)
                }
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPaused) strings.agentToggleActivate else strings.agentTogglePause)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentEditorSheet(
    strings: LocalizedStrings,
    existing: SubAgent?,
    onSave: (String, AgentRole, String, String, AgentAccentKey) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var role by remember(existing) { mutableStateOf(AgentRole.fromRaw(existing?.role)) }
    var roleTitle by remember(existing) { mutableStateOf(existing?.roleTitle.orEmpty()) }
    var instructions by remember(existing) { mutableStateOf(existing?.instructions.orEmpty()) }
    var accent by remember(existing) { mutableStateOf(AgentAccentKey.fromKey(existing?.accentKey)) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) strings.agentCreateTitle else strings.agentEditTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text(strings.agentNameLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_name_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AgentRole.entries.forEach { r ->
                    val selected = r == role
                    Surface(
                        onClick = {
                            role = r
                            if (roleTitle.isBlank()) roleTitle = agentRoleLabel(r, strings)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) AuroraViolet.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (selected) AuroraViolet else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = agentRoleLabel(r, strings),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AuroraViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = roleTitle,
                onValueChange = { roleTitle = it.take(80) },
                label = { Text(strings.agentRoleTitleLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it.take(2000) },
                label = { Text(strings.agentInstructionsLabel) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_instructions_input"),
            )

            Text(
                text = strings.agentAccentLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AgentAccentKey.entries.forEach { key ->
                    val c = agentAccentColor(key.key)
                    val selected = key == accent
                    Surface(
                        onClick = { accent = key },
                        shape = CircleShape,
                        color = c.copy(alpha = if (selected) 1f else 0.45f),
                        border = BorderStroke(if (selected) 2.5.dp else 0.dp, Color.White),
                        modifier = Modifier.size(48.dp),
                    ) {}
                }
            }

            Button(
                onClick = {
                    val safeRoleTitle = roleTitle.trim().ifBlank { agentRoleLabel(role, strings) }
                    onSave(name.trim(), role, safeRoleTitle, instructions.trim(), accent)
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraTeal,
                    contentColor = Color(0xFF06071A),
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_agent_confirm_btn"),
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpawnTeamSheet(
    strings: LocalizedStrings,
    onSpawn: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var goal by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.agentsSpawnDialogTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it.take(1500) },
                placeholder = { Text(strings.agentsSpawnDialogHint) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spawn_team_goal_input"),
            )
            Button(
                onClick = { onSpawn(goal.trim()) },
                enabled = goal.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraViolet,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("spawn_team_confirm_btn"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.agentsSpawnCta, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
