package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.BufferConfig
import com.example.core.LocalizedStrings
import com.example.data.ExternalActionTarget
import com.example.data.PendingActionDraft
import java.io.File
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess

data class ExternalTargetMeta(
    val target: ExternalActionTarget,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
)

fun externalTargetMeta(target: ExternalActionTarget): ExternalTargetMeta = when (target) {
    ExternalActionTarget.GMAIL_API -> ExternalTargetMeta(target, "Gmail (API)", Icons.Rounded.Email, AuroraRose)
    ExternalActionTarget.CALENDAR_API -> ExternalTargetMeta(target, "Agenda (API)", Icons.Rounded.CalendarMonth, AuroraTeal)
    ExternalActionTarget.GMAIL_DRAFT -> ExternalTargetMeta(target, "E-mail", Icons.Rounded.Email, AuroraAmber)
    ExternalActionTarget.WHATSAPP -> ExternalTargetMeta(target, "WhatsApp", Icons.Rounded.Chat, EmeraldSuccess)
    ExternalActionTarget.SMS -> ExternalTargetMeta(target, "SMS", Icons.Rounded.Sms, AuroraTeal)
    ExternalActionTarget.X_POST -> ExternalTargetMeta(target, "X", Icons.Rounded.Tag, Color(0xFFE2E8F0))
    ExternalActionTarget.FACEBOOK -> ExternalTargetMeta(target, "Facebook", Icons.Rounded.Public, Color(0xFF60A5FA))
    ExternalActionTarget.INSTAGRAM -> ExternalTargetMeta(target, "Instagram", Icons.Rounded.PhotoCamera, AuroraMagenta)
    ExternalActionTarget.SHARE -> ExternalTargetMeta(target, "Partager", Icons.Rounded.Share, AuroraViolet)
    ExternalActionTarget.BUFFER -> ExternalTargetMeta(target, "Buffer", Icons.Rounded.ScheduleSend, Color(0xFF2C4BFF))
    ExternalActionTarget.WEBHOOK -> ExternalTargetMeta(target, "Webhook", Icons.Rounded.Bolt, AuroraTeal)
    ExternalActionTarget.GITHUB -> ExternalTargetMeta(target, "GitHub", Icons.Rounded.Code, Color(0xFFE2E8F0))
    ExternalActionTarget.SUPABASE -> ExternalTargetMeta(target, "Supabase", Icons.Rounded.Storage, Color(0xFF3ECF8E))
    ExternalActionTarget.VERCEL -> ExternalTargetMeta(target, "Vercel", Icons.Rounded.RocketLaunch, Color(0xFFF8FAFC))
    ExternalActionTarget.CLOUDFLARE -> ExternalTargetMeta(target, "Cloudflare", Icons.Rounded.CloudQueue, Color(0xFFF6821F))
    ExternalActionTarget.FIREBASE -> ExternalTargetMeta(target, "Firebase", Icons.Rounded.LocalFireDepartment, Color(0xFFFFCA28))
}

@Composable
fun ActionDraftApprovalCard(
    draft: PendingActionDraft,
    strings: LocalizedStrings,
    isGoogleConnected: Boolean,
    isGitHubConnected: Boolean = false,
    isWebhookConnected: Boolean = false,
    bufferConfig: BufferConfig = BufferConfig(),
    isMediaBusy: Boolean = false,
    isBusy: Boolean,
    onExecuteApi: (target: ExternalActionTarget, recipient: String, subject: String, body: String, offsetHours: Int) -> Unit,
    onExecuteBufferApi: (channelIds: List<String>, text: String, shareNow: Boolean) -> Unit = { _, _, _ -> },
    onOpenIntent: (target: ExternalActionTarget, recipient: String, subject: String, body: String, attachmentUri: String?, attachmentMime: String?) -> Unit,
    onAttachMedia: (uri: String?, mime: String?, label: String) -> Unit = { _, _, _ -> },
    onGenerateInlineImage: (prompt: String) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val meta = externalTargetMeta(draft.target)
    var recipient by remember(draft) { mutableStateOf(draft.recipient) }
    var subject by remember(draft) { mutableStateOf(draft.subject) }
    var body by remember(draft) { mutableStateOf(draft.body) }
    var offsetHours by remember(draft) { mutableIntStateOf(draft.startOffsetHours) }
    var selectedBufferChannelIds by remember(draft, bufferConfig) {
        mutableStateOf(bufferConfig.channels.take(1).map { it.id }.toSet())
    }
    var bufferShareNow by remember(draft) { mutableStateOf(false) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/*"
            onAttachMedia(uri.toString(), mime, strings.mediaReferenceAttached)
        }
    }

    val isApiTarget = draft.target == ExternalActionTarget.GMAIL_API ||
        draft.target == ExternalActionTarget.CALENDAR_API
    val isGitHubApiTarget = draft.target == ExternalActionTarget.GITHUB && isGitHubConnected
    val isWebhookApiTarget = draft.target == ExternalActionTarget.WEBHOOK && isWebhookConnected
    val isBufferApiTarget = draft.target == ExternalActionTarget.BUFFER &&
        bufferConfig.isConnected &&
        selectedBufferChannelIds.isNotEmpty()
    val canSendViaApi = (isApiTarget && isGoogleConnected) ||
        isGitHubApiTarget ||
        isWebhookApiTarget ||
        isBufferApiTarget
    val supportsMediaAttachment = draft.target in setOf(
        ExternalActionTarget.X_POST,
        ExternalActionTarget.INSTAGRAM,
        ExternalActionTarget.FACEBOOK,
        ExternalActionTarget.WHATSAPP,
        ExternalActionTarget.SHARE,
        ExternalActionTarget.BUFFER,
        ExternalActionTarget.WEBHOOK,
        ExternalActionTarget.GMAIL_DRAFT,
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(listOf(meta.accent.copy(alpha = 0.8f), AuroraViolet.copy(alpha = 0.6f))),
        ),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("action_approval_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(meta.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(meta.icon, contentDescription = null, tint = meta.accent, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.approvalCardTitle} · ${meta.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (isApiTarget && !isGoogleConnected) {
                        Text(
                            text = strings.appsNotConnected,
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraAmber,
                        )
                    }
                }
            }

            if (draft.isLoading) {
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = meta.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.loading,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Spacer(Modifier.height(12.dp))

                if (draft.target == ExternalActionTarget.GMAIL_API ||
                    draft.target == ExternalActionTarget.GMAIL_DRAFT ||
                    draft.target == ExternalActionTarget.SMS ||
                    draft.target == ExternalActionTarget.GITHUB
                ) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = {
                            Text(
                                if (draft.target == ExternalActionTarget.GITHUB) {
                                    strings.appsRepoSlugLabel
                                } else {
                                    strings.appsRecipientLabel
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("action_draft_recipient"),
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (draft.target == ExternalActionTarget.GMAIL_API ||
                    draft.target == ExternalActionTarget.GMAIL_DRAFT ||
                    draft.target == ExternalActionTarget.CALENDAR_API ||
                    draft.target == ExternalActionTarget.WEBHOOK ||
                    draft.target == ExternalActionTarget.GITHUB ||
                    draft.target == ExternalActionTarget.SUPABASE ||
                    draft.target == ExternalActionTarget.VERCEL ||
                    draft.target == ExternalActionTarget.CLOUDFLARE ||
                    draft.target == ExternalActionTarget.FIREBASE
                ) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = {
                            Text(
                                if (draft.target == ExternalActionTarget.CALENDAR_API) {
                                    strings.appsEventTitleLabel
                                } else {
                                    strings.appsSubjectLabel
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("action_draft_subject"),
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (draft.target == ExternalActionTarget.CALENDAR_API) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(1, 2, 4, 24, 48).forEach { hours ->
                            val selected = offsetHours == hours
                            Surface(
                                onClick = { offsetHours = hours },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) AuroraTeal.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AuroraTeal else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = strings.appsInHoursLabel(hours),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                    OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(strings.appsBodyLabel) },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("action_draft_body"),
                )

                if (draft.target == ExternalActionTarget.BUFFER && bufferConfig.isConnected) {
                    Spacer(Modifier.height(10.dp))
                    if (bufferConfig.channels.isEmpty()) {
                        Text(
                            text = strings.bufferChannelsEmpty,
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraAmber,
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            bufferConfig.channels.forEach { ch ->
                                val isSel = ch.id in selectedBufferChannelIds
                                Surface(
                                    onClick = {
                                        selectedBufferChannelIds = if (isSel && selectedBufferChannelIds.size > 1) {
                                            selectedBufferChannelIds - ch.id
                                        } else {
                                            selectedBufferChannelIds + ch.id
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSel) meta.accent.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSel) meta.accent else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${ch.displayName.ifBlank { ch.name }} · ${ch.service}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) Color(0xFF93C5FD) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(false to strings.bufferQueueMode, true to strings.bufferNowMode).forEach { (nowFlag, label) ->
                                val isSel = bufferShareNow == nowFlag
                                Surface(
                                    onClick = { bufferShareNow = nowFlag },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSel) AuroraTeal.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSel) AuroraTeal else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (supportsMediaAttachment) {
                    Spacer(Modifier.height(10.dp))
                    if (!draft.attachmentUri.isNullOrBlank()) {
                        val isVideoAttachment = draft.attachmentMime?.startsWith("video/") == true
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AuroraViolet.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isVideoAttachment) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AuroraMagenta.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = null,
                                            tint = AuroraMagenta,
                                        )
                                    }
                                } else {
                                    val model: Any = if (draft.attachmentUri.startsWith("content://")) {
                                        Uri.parse(draft.attachmentUri)
                                    } else {
                                        File(draft.attachmentUri)
                                    }
                                    AsyncImage(
                                        model = model,
                                        contentDescription = draft.attachmentLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.attachmentLabel.ifBlank { strings.mediaReferenceAttached },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = draft.attachmentMime.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onAttachMedia(null, null, "") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                mediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            enabled = !isBusy && !isMediaBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("action_attach_media_button"),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.mediaAttachMediaBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                onGenerateInlineImage(
                                    (subject.ifBlank { body }).ifBlank { "Modern visual for social post" }
                                )
                            },
                            enabled = !isBusy && !isMediaBusy && (body.isNotBlank() || subject.isNotBlank()),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("action_generate_image_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.mediaGenerateInlineBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (isBufferApiTarget && !draft.attachmentUri.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onOpenIntent(
                                ExternalActionTarget.BUFFER,
                                recipient,
                                subject,
                                body,
                                draft.attachmentUri,
                                draft.attachmentMime,
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text(strings.bufferOpenAppBtn, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("action_dismiss_button"),
                    ) {
                        Text(strings.approvalDismiss)
                    }
                    Button(
                        onClick = {
                            when {
                                isBufferApiTarget ->
                                    onExecuteBufferApi(selectedBufferChannelIds.toList(), body, bufferShareNow)
                                canSendViaApi ->
                                    onExecuteApi(draft.target, recipient, subject, body, offsetHours)
                                else ->
                                    onOpenIntent(
                                        draft.target,
                                        recipient,
                                        subject,
                                        body,
                                        draft.attachmentUri,
                                        draft.attachmentMime,
                                    )
                            }
                        },
                        enabled = !isBusy && (body.isNotBlank() || subject.isNotBlank()),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = meta.accent,
                            contentColor = if (draft.target == ExternalActionTarget.BUFFER) Color.White else Color(0xFF06071A),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("action_approve_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                isBufferApiTarget -> strings.bufferScheduleBtn
                                isWebhookApiTarget -> strings.webhookSendNow
                                isGitHubApiTarget -> strings.appsGithubIssueBtn
                                canSendViaApi -> strings.appsSendNow
                                else -> strings.appsApproveOpen
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseActionTargetSheet(
    strings: LocalizedStrings,
    isGoogleConnected: Boolean,
    isWebhookConnected: Boolean = false,
    isBufferConnected: Boolean = false,
    onSelectTarget: (ExternalActionTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val targets = remember(isGoogleConnected, isWebhookConnected, isBufferConnected) {
        buildList {
            if (isBufferConnected) {
                add(ExternalActionTarget.BUFFER)
            }
            if (isWebhookConnected) {
                add(ExternalActionTarget.WEBHOOK)
            }
            if (isGoogleConnected) {
                add(ExternalActionTarget.GMAIL_API)
                add(ExternalActionTarget.CALENDAR_API)
            } else {
                add(ExternalActionTarget.GMAIL_DRAFT)
            }
            add(ExternalActionTarget.INSTAGRAM)
            add(ExternalActionTarget.FACEBOOK)
            add(ExternalActionTarget.X_POST)
            add(ExternalActionTarget.WHATSAPP)
            add(ExternalActionTarget.SHARE)
            add(ExternalActionTarget.SMS)
            if (!isBufferConnected) {
                add(ExternalActionTarget.BUFFER)
            }
            if (!isWebhookConnected) {
                add(ExternalActionTarget.WEBHOOK)
            }
            add(ExternalActionTarget.GITHUB)
            add(ExternalActionTarget.SUPABASE)
            add(ExternalActionTarget.VERCEL)
            add(ExternalActionTarget.CLOUDFLARE)
            add(ExternalActionTarget.FIREBASE)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Text(
                text = strings.appsActionSheetTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(14.dp))
            targets.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { target ->
                        val meta = externalTargetMeta(target)
                        Surface(
                            onClick = {
                                onDismiss()
                                onSelectTarget(target)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, meta.accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .testTag("pick_target_${target.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = meta.label,
                                    tint = meta.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = meta.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
