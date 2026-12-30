package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.data.ExternalActionTarget
import com.example.data.GeneratedMediaAsset
import com.example.data.MediaAspectRatio
import com.example.data.MediaAssetType
import com.example.data.SubAgent
import com.example.ui.MediaCreationState
import com.example.ui.components.ChooseActionTargetSheet
import com.example.ui.components.agentAccentColor
import com.example.ui.components.agentRoleIcon
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess
import java.io.File

@Composable
fun MediaStudioScreen(
    strings: LocalizedStrings,
    assets: List<GeneratedMediaAsset>,
    creationState: MediaCreationState,
    agents: List<SubAgent>,
    isGoogleConnected: Boolean,
    isWebhookConnected: Boolean,
    isBufferConnected: Boolean = false,
    onGenerateMedia: (
        type: MediaAssetType,
        title: String,
        prompt: String,
        aspectRatio: MediaAspectRatio,
        agentId: String,
        referenceUri: String?,
    ) -> Unit,
    onDeleteAsset: (String) -> Unit,
    onPublishAsset: (GeneratedMediaAsset, ExternalActionTarget) -> Unit,
    onDismissError: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(MediaAssetType.IMAGE) }
    var selectedRatio by remember { mutableStateOf(MediaAspectRatio.SQUARE) }
    var selectedAgentId by remember { mutableStateOf("") }
    var promptText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var referenceUri by remember { mutableStateOf<String?>(null) }

    var previewAsset by remember { mutableStateOf<GeneratedMediaAsset?>(null) }
    var publishAsset by remember { mutableStateOf<GeneratedMediaAsset?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            referenceUri = uri.toString()
        }
    }

    val isGenerating = creationState is MediaCreationState.Generating
    val accent = if (selectedType == MediaAssetType.VIDEO) AuroraMagenta else AuroraTeal

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Creator Studio Header & Generator Card
        item(key = "media_creator_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.55f), AuroraMagenta.copy(alpha = 0.55f))),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("media_studio_creator_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(AuroraTeal.copy(alpha = 0.25f), AuroraMagenta.copy(alpha = 0.25f))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.mediaTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.mediaSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Mode toggle: Image IA vs Vidéo Reel MP4
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MediaTypeChip(
                            label = strings.mediaTypeImage,
                            icon = Icons.Rounded.Image,
                            selected = selectedType == MediaAssetType.IMAGE,
                            accent = AuroraTeal,
                            onClick = { selectedType = MediaAssetType.IMAGE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("media_type_image"),
                        )
                        MediaTypeChip(
                            label = strings.mediaTypeVideo,
                            icon = Icons.Rounded.MovieCreation,
                            selected = selectedType == MediaAssetType.VIDEO,
                            accent = AuroraMagenta,
                            onClick = {
                                selectedType = MediaAssetType.VIDEO
                                if (selectedRatio == MediaAspectRatio.SQUARE) {
                                    selectedRatio = MediaAspectRatio.PORTRAIT
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("media_type_video"),
                        )
                    }

                    // Agent director selector strip
                    Text(
                        text = strings.mediaAgentStyleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MediaSelectablePill(
                            label = "Nexora Nexi",
                            icon = Icons.Rounded.AutoAwesome,
                            selected = selectedAgentId.isBlank(),
                            accent = AuroraTeal,
                            onClick = { selectedAgentId = "" },
                        )
                        agents.forEach { ag ->
                            MediaSelectablePill(
                                label = ag.name,
                                icon = agentRoleIcon(ag.role),
                                selected = selectedAgentId == ag.id,
                                accent = agentAccentColor(ag.accentKey),
                                onClick = { selectedAgentId = ag.id },
                            )
                        }
                    }

                    // Aspect Ratio Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MediaAspectRatio.entries.forEach { ratio ->
                            val isSelected = selectedRatio == ratio
                            Surface(
                                onClick = { selectedRatio = ratio },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) accent.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("media_ratio_${ratio.raw}"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = ratio.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Optional reference photo picker (Zero-permission Photo Picker)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isGenerating,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("media_pick_reference_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.mediaReferencePick, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        if (!referenceUri.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AuroraViolet.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AsyncImage(
                                        model = Uri.parse(referenceUri),
                                        contentDescription = strings.mediaReferenceAttached,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.mediaReferenceAttached,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { referenceUri = null }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.close,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it.take(80) },
                        label = { Text(strings.missionTitleLabel) },
                        singleLine = true,
                        enabled = !isGenerating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_title_input"),
                    )

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it.take(1000) },
                        label = { Text(strings.mediaPromptLabel) },
                        placeholder = { Text(strings.mediaPromptHint) },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !isGenerating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_prompt_input"),
                    )

                    Button(
                        onClick = {
                            val cleanPrompt = promptText.trim()
                            if (cleanPrompt.isNotEmpty()) {
                                val resolvedTitle = titleText.trim().ifBlank { cleanPrompt.take(42) }
                                onGenerateMedia(
                                    selectedType,
                                    resolvedTitle,
                                    cleanPrompt,
                                    selectedRatio,
                                    selectedAgentId,
                                    referenceUri,
                                )
                            }
                        },
                        enabled = !isGenerating && promptText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF06071A),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("media_generate_button"),
                    ) {
                        Icon(
                            imageVector = if (selectedType == MediaAssetType.VIDEO) {
                                Icons.Rounded.Videocam
                            } else {
                                Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.mediaGenerateCta, fontWeight = FontWeight.Bold)
                    }

                    if (creationState is MediaCreationState.Generating) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = creationState.stepText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${(creationState.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { creationState.progress.coerceIn(0f, 1f) },
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                            )
                        }
                    }

                    if (creationState is MediaCreationState.Error) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = creationState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = onDismissError,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(strings.close, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gallery Empty State or Asset Cards
        if (assets.isEmpty()) {
            item(key = "media_empty") {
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
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            tint = AuroraViolet,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = strings.mediaEmptyTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.mediaEmptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(assets, key = { it.id }) { asset ->
                MediaAssetCard(
                    asset = asset,
                    strings = strings,
                    onPreviewClick = { previewAsset = asset },
                    onPublishClick = { publishAsset = asset },
                    onShareClick = {
                        val shareUri = ShareUtils.resolveShareableUri(context, asset.filePath)
                        if (shareUri != null) {
                            ShareUtils.shareMediaWithApp(
                                context = context,
                                packageName = null,
                                mimeType = asset.mimeType,
                                mediaUri = shareUri,
                                captionText = "${asset.title}\n\n${asset.prompt}".trim(),
                                chooserTitle = asset.title,
                            )
                        } else {
                            onShowMessage("Media file unavailable.")
                        }
                    },
                    onDeleteClick = { onDeleteAsset(asset.id) },
                )
            }
        }
    }

    val activePreview = previewAsset
    if (activePreview != null) {
        MediaPreviewDialog(
            asset = activePreview,
            strings = strings,
            onPublish = {
                previewAsset = null
                publishAsset = activePreview
            },
            onDismiss = { previewAsset = null },
        )
    }

    val activePublish = publishAsset
    if (activePublish != null) {
        ChooseActionTargetSheet(
            strings = strings,
            isGoogleConnected = isGoogleConnected,
            isWebhookConnected = isWebhookConnected,
            isBufferConnected = isBufferConnected,
            onSelectTarget = { target ->
                publishAsset = null
                onPublishAsset(activePublish, target)
            },
            onDismiss = { publishAsset = null },
        )
    }
}

@Composable
private fun MediaTypeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MediaSelectablePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MediaAssetCard(
    asset: GeneratedMediaAsset,
    strings: LocalizedStrings,
    onPreviewClick: () -> Unit,
    onPublishClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val isVideo = asset.type == MediaAssetType.VIDEO
    val accent = if (isVideo) AuroraMagenta else AuroraTeal
    val ratioValue = when (asset.aspectRatio) {
        MediaAspectRatio.PORTRAIT -> 9f / 16f
        MediaAspectRatio.LANDSCAPE -> 16f / 9f
        MediaAspectRatio.SQUARE -> 1f
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("media_asset_card_${asset.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = if (isVideo) "MP4 · ${asset.durationSec}s" else asset.aspectRatio.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = asset.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = asset.agentName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("media_delete_${asset.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = AuroraRose,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .aspectRatio(ratioValue, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0D20))
                    .clickable(onClick = onPreviewClick),
                contentAlignment = Alignment.Center,
            ) {
                if (isVideo) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(AuroraMagenta.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = asset.title,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Text(
                            text = "${asset.sceneCount} scenes · ${asset.durationSec}s MP4",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                } else {
                    AsyncImage(
                        model = File(asset.filePath),
                        contentDescription = asset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = asset.prompt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("media_share_${asset.id}"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.share, maxLines = 1)
                }
                Button(
                    onClick = onPublishClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF06071A),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("media_publish_${asset.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.mediaPublishAction, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MediaPreviewDialog(
    asset: GeneratedMediaAsset,
    strings: LocalizedStrings,
    onPublish: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = asset.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (asset.type == MediaAssetType.VIDEO) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.fromFile(File(asset.filePath)))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    AsyncImage(
                        model = File(asset.filePath),
                        contentDescription = asset.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
                Text(
                    text = asset.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onPublish,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSuccess,
                    contentColor = Color(0xFF06071A),
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.mediaPublishAction, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.close)
            }
        },
    )
}
