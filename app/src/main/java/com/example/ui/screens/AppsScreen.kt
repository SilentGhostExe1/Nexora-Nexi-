package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.BufferConfig
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.core.WebhookConfig
import com.example.core.WebhookService
import com.example.data.DevPlatform
import com.example.data.DevPlatformConnection
import com.example.data.ExternalActionTarget
import com.example.ui.components.BufferConnectSheet
import com.example.ui.components.ConnectDevPlatformSheet
import com.example.ui.components.DevPlatformCard
import com.example.ui.components.LivePresenceDot
import com.example.ui.components.externalTargetMeta
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess

@Composable
fun AppsScreen(
    strings: LocalizedStrings,
    devConnections: Map<DevPlatform, DevPlatformConnection> = emptyMap(),
    busyDevPlatform: DevPlatform? = null,
    webhookConfig: WebhookConfig = WebhookConfig(),
    isWebhookBusy: Boolean = false,
    bufferConfig: BufferConfig = BufferConfig(),
    isBufferBusy: Boolean = false,
    onConnectDevPlatform: (DevPlatform, token: String, secondary: String) -> Unit = { _, _, _ -> },
    onRefreshDevPlatform: (DevPlatform) -> Unit = {},
    onDisconnectDevPlatform: (DevPlatform) -> Unit = {},
    onSummarizeDevPlatform: (DevPlatform) -> Unit = {},
    onSaveWebhook: (url: String, secret: String, label: String) -> Unit = { _, _, _ -> },
    onTestWebhook: () -> Unit = {},
    onDisconnectWebhook: () -> Unit = {},
    onConnectBuffer: (token: String) -> Unit = {},
    onRefreshBuffer: () -> Unit = {},
    onDisconnectBuffer: () -> Unit = {},
    onOpenMediaStudio: () -> Unit = {},
    onAskBotAboutApps: () -> Unit = {},
    onDraftActionForTarget: (prompt: String, target: ExternalActionTarget) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var promptTarget by remember { mutableStateOf<ExternalActionTarget?>(null) }
    var promptText by remember { mutableStateOf("") }
    var connectingPlatform by remember { mutableStateOf<DevPlatform?>(null) }
    var showWebhookDialog by remember { mutableStateOf(false) }
    var showBufferDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Live Bot Awareness Hub: shows every connected service the bot can inspect & use
        item(key = "bot_connected_hub") {
            val activeChips = remember(devConnections, bufferConfig, webhookConfig) {
                buildList {
                    devConnections.values.filter { it.isConnected }.forEach { conn ->
                        val suffix = if (conn.items.isNotEmpty()) " · ${conn.items.size}" else ""
                        add(conn.platform.displayName + suffix)
                    }
                    if (bufferConfig.isConnected) {
                        val suffix = if (bufferConfig.channels.isNotEmpty()) " · ${bufferConfig.channels.size}" else ""
                        add("Buffer$suffix")
                    }
                    if (webhookConfig.isConnected) {
                        add(webhookConfig.label.ifBlank { "Webhook" })
                    }
                    add("Gmail & Agenda")
                    add("WhatsApp / Social")
                }
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(AuroraViolet.copy(alpha = 0.65f), AuroraTeal.copy(alpha = 0.55f))),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bot_connected_hub_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(AuroraViolet.copy(alpha = 0.25f), AuroraTeal.copy(alpha = 0.25f)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hub,
                                contentDescription = null,
                                tint = AuroraTeal,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appsHubTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.appsHubSubtitle(activeChips.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        activeChips.forEach { chip ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldSuccess.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    LivePresenceDot(color = EmeraldSuccess, isPulsing = false)
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onAskBotAboutApps,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraViolet,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("apps_hub_ask_bot_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.appsHubAskBotBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section 1: Launch-ready native Gmail & Google Calendar intents (zero restricted OAuth scopes)
        item(key = "google_header") {
            Text(
                text = strings.appsGoogleSection,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AuroraTeal,
            )
        }

        item(key = "google_connection_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(EmeraldSuccess.copy(alpha = 0.55f), AuroraTeal.copy(alpha = 0.45f))),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(EmeraldSuccess.copy(alpha = 0.22f), AuroraTeal.copy(alpha = 0.22f)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gmail & Google Agenda",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LivePresenceDot(
                                    color = EmeraldSuccess,
                                    isPulsing = false,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.appsNativeReady,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = strings.appsNativeGoogleNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { promptTarget = ExternalActionTarget.GMAIL_DRAFT },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraTeal,
                                contentColor = Color(0xFF06071A),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("apps_draft_gmail_button"),
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.appsDraftEmail, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { promptTarget = ExternalActionTarget.CALENDAR_API },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("apps_new_event_button"),
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.appsNewEvent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Section 2: Cloud & DevOps (GitHub, Supabase, Vercel, Cloudflare, Firebase)
        item(key = "dev_cloud_header") {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = strings.appsDevSection,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AuroraTeal,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.appsDevSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        DevPlatform.entries.forEach { platform ->
            item(key = "dev_platform_${platform.raw}") {
                val conn = devConnections[platform] ?: DevPlatformConnection(platform = platform)
                DevPlatformCard(
                    connection = conn,
                    strings = strings,
                    isBusy = busyDevPlatform == platform,
                    onConnectClick = { connectingPlatform = platform },
                    onRefreshClick = { onRefreshDevPlatform(platform) },
                    onDisconnectClick = { onDisconnectDevPlatform(platform) },
                    onDraftAiClick = { target -> promptTarget = target },
                    onAnalyzeInChatClick = { onSummarizeDevPlatform(platform) },
                )
            }
        }

        // Section 2b: Automation & HTTPS Webhooks (n8n, Make, Zapier) + Studio Média shortcut
        item(key = "webhook_header") {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = strings.webhookSection,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AuroraTeal,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.webhookSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "webhook_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    if (webhookConfig.isConnected) AuroraTeal.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("webhook_automation_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AuroraTeal.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = AuroraTeal,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = webhookConfig.label.ifBlank { strings.webhookTitle },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (webhookConfig.isConnected) {
                                        "${strings.appsConnected} · ${webhookConfig.hostPreview}"
                                    } else {
                                        strings.appsNotConnected
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (webhookConfig.isConnected) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isWebhookBusy) {
                            CircularProgressIndicator(
                                color = AuroraTeal,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (!webhookConfig.isConnected) {
                        Button(
                            onClick = { showWebhookDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraTeal,
                                contentColor = Color(0xFF06071A),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("configure_webhook_button"),
                        ) {
                            Text(strings.appsConfigureToken, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onTestWebhook,
                                enabled = !isWebhookBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("test_webhook_button"),
                            ) {
                                Text(strings.webhookTestBtn, maxLines = 1)
                            }
                            Button(
                                onClick = { promptTarget = ExternalActionTarget.WEBHOOK },
                                enabled = !isWebhookBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraTeal,
                                    contentColor = Color(0xFF06071A),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("draft_webhook_button"),
                            ) {
                                Text(strings.appsDraftWithAi, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = { showWebhookDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.appsConfigureToken, color = AuroraTeal)
                            }
                            TextButton(
                                onClick = onDisconnectWebhook,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.appsDisconnect, color = AuroraRose)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenMediaStudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("apps_open_media_studio_button"),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.mediaOpenStudio, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item(key = "buffer_card") {
            val bufferBlue = Color(0xFF2C4BFF)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    if (bufferConfig.isConnected) bufferBlue.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buffer_automation_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bufferBlue.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ScheduleSend,
                                    contentDescription = null,
                                    tint = Color(0xFF93C5FD),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.bufferTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (bufferConfig.isConnected) {
                                        "${strings.appsConnected} · ${bufferConfig.channels.size}"
                                    } else {
                                        strings.bufferSubtitle
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bufferConfig.isConnected) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isBufferBusy) {
                            CircularProgressIndicator(
                                color = Color(0xFF93C5FD),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (bufferConfig.isConnected && bufferConfig.channels.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        bufferConfig.channels.take(4).forEach { ch ->
                            Text(
                                text = "• ${ch.displayName.ifBlank { ch.name }} (${ch.service})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (!bufferConfig.isConnected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { promptTarget = ExternalActionTarget.BUFFER },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("buffer_quick_draft_button"),
                            ) {
                                Text(strings.appsDraftWithAi, maxLines = 1)
                            }
                            Button(
                                onClick = { showBufferDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = bufferBlue,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("configure_buffer_button"),
                            ) {
                                Text(strings.appsConfigureToken, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onRefreshBuffer,
                                enabled = !isBufferBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_buffer_button"),
                            ) {
                                Text(strings.bufferSyncBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { promptTarget = ExternalActionTarget.BUFFER },
                                enabled = !isBufferBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = bufferBlue,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("draft_buffer_button"),
                            ) {
                                Text(strings.appsDraftWithAi, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = { showBufferDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.appsConfigureToken, color = Color(0xFF93C5FD))
                            }
                            TextButton(
                                onClick = onDisconnectBuffer,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.appsDisconnect, color = AuroraRose)
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Level 1 — Approved Instant Launch Apps (Buffer, X, Facebook, Instagram, WhatsApp, SMS, Email)
        item(key = "instant_header") {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = strings.appsInstantSection,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AuroraViolet,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.appsInstantNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val instantTargets = listOf(
            ExternalActionTarget.BUFFER,
            ExternalActionTarget.INSTAGRAM,
            ExternalActionTarget.X_POST,
            ExternalActionTarget.FACEBOOK,
            ExternalActionTarget.WHATSAPP,
            ExternalActionTarget.SMS,
            ExternalActionTarget.GMAIL_DRAFT,
        )

        item(key = "instant_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                instantTargets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { target ->
                            val meta = externalTargetMeta(target)
                            Surface(
                                onClick = { promptTarget = target },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, meta.accent.copy(alpha = 0.42f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 82.dp)
                                    .testTag("instant_app_${target.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(
                                            Brush.linearGradient(
                                                listOf(meta.accent.copy(alpha = 0.14f), Color.Transparent)
                                            )
                                        )
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Icon(
                                        imageVector = meta.icon,
                                        contentDescription = meta.label,
                                        tint = meta.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = meta.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeTarget = promptTarget
    if (activeTarget != null) {
        val meta = externalTargetMeta(activeTarget)
        AlertDialog(
            onDismissRequest = { promptTarget = null },
            title = { Text(strings.appsPromptTitle(meta.label)) },
            text = {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it.take(1200) },
                    placeholder = { Text(strings.appsPromptHint) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_ai_prompt_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val content = promptText.trim()
                        promptText = ""
                        promptTarget = null
                        if (content.isNotEmpty()) {
                            onDraftActionForTarget(content, activeTarget)
                        }
                    },
                    enabled = promptText.isNotBlank(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("apps_generate_draft_button"),
                ) {
                    Text(strings.appsGenerateDraft)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { promptTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(strings.cancel)
                }
            },
        )
    }

    val activeConnectPlatform = connectingPlatform
    if (activeConnectPlatform != null) {
        ConnectDevPlatformSheet(
            platform = activeConnectPlatform,
            existingSecondary = devConnections[activeConnectPlatform]?.secondaryValue.orEmpty(),
            strings = strings,
            onSaveAndSync = { token, secondary ->
                connectingPlatform = null
                onConnectDevPlatform(activeConnectPlatform, token, secondary)
            },
            onDismiss = { connectingPlatform = null },
        )
    }

    if (showWebhookDialog) {
        var urlInput by remember { mutableStateOf("") }
        var secretInput by remember { mutableStateOf("") }
        var labelInput by remember { mutableStateOf(webhookConfig.label) }
        val isUrlValid = urlInput.isBlank() || WebhookService.validateWebhookUrl(urlInput) != null

        AlertDialog(
            onDismissRequest = { showWebhookDialog = false },
            title = { Text(strings.webhookTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it.take(50) },
                        label = { Text(strings.webhookLabelHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it.trim().take(400) },
                        label = { Text(strings.webhookUrlLabel) },
                        isError = !isUrlValid,
                        supportingText = if (!isUrlValid) {
                            { Text(strings.webhookUrlError, color = AuroraRose) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("webhook_url_input"),
                    )
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = { secretInput = it.take(250) },
                        label = { Text(strings.webhookSecretLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = strings.appsSecurityNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWebhookDialog = false
                        onSaveWebhook(urlInput, secretInput, labelInput)
                    },
                    enabled = WebhookService.validateWebhookUrl(urlInput) != null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_webhook_button"),
                ) {
                    Text(strings.appsSaveConnect)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWebhookDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showBufferDialog) {
        BufferConnectSheet(
            strings = strings,
            onConnect = { token ->
                showBufferDialog = false
                onConnectBuffer(token)
            },
            onDismiss = { showBufferDialog = false },
        )
    }
}
