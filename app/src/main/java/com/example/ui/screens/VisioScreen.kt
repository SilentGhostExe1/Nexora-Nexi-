package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.data.MeetingSession
import com.example.data.MeetingStatus
import com.example.ui.DataState
import com.example.ui.components.EmptyWorkspaceIllustration
import com.example.ui.components.RichMarkdownContent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RedError
import com.example.ui.theme.TealElectric

@Composable
fun VisioScreen(
    strings: LocalizedStrings,
    meetingsState: DataState<List<MeetingSession>>,
    isSummarizing: Boolean,
    onCreateMeeting: (String, (String) -> Unit) -> Unit,
    onSaveNotes: (meetingId: String, notes: String) -> Unit,
    onSummarizeAndExtract: (MeetingSession, String) -> Unit,
    onEndMeeting: (String) -> Unit,
    onDeleteMeeting: (String) -> Unit,
    onAskDuet: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true || hasCameraPermission
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] == true || hasAudioPermission
    }

    var cameraEnabled by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var micEnabled by remember { mutableStateOf(true) }
    var showNewDialog by remember { mutableStateOf(false) }
    var showProviderDialog by remember { mutableStateOf(false) }
    var selectedMeetingId by remember { mutableStateOf<String?>(null) }

    val meetings = (meetingsState as? DataState.Success)?.data.orEmpty()
    val activeMeeting = remember(meetings, selectedMeetingId) {
        meetings.firstOrNull { it.id == selectedMeetingId }
            ?: meetings.firstOrNull { it.status == MeetingStatus.ACTIVE.raw }
            ?: meetings.firstOrNull()
    }

    var notesDraft by remember(activeMeeting?.id) {
        mutableStateOf(activeMeeting?.notes.orEmpty())
    }
    var customLinkDraft by remember(activeMeeting?.id) {
        mutableStateOf(
            activeMeeting?.id?.let { ShareUtils.loadMeetingLink(context, it) }.orEmpty()
        )
    }
    LaunchedEffect(activeMeeting?.notes) {
        if (activeMeeting != null && notesDraft.isBlank() && activeMeeting.notes.isNotBlank()) {
            notesDraft = activeMeeting.notes
        }
    }

    // Optional on-device speech dictation into meeting notes (lazy & safely guarded)
    var isListening by remember { mutableStateOf(false) }
    var activeRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            try {
                activeRecognizer?.destroy()
            } catch (_: Throwable) {}
            activeRecognizer = null
        }
    }

    fun startDictation() {
        if (!hasAudioPermission) {
            permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            return
        }
        if (isListening) {
            try {
                activeRecognizer?.stopListening()
            } catch (_: Throwable) {}
            isListening = false
            return
        }
        val recognizer = activeRecognizer ?: try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context).also { activeRecognizer = it }
            } else null
        } catch (t: Throwable) {
            Log.w("VisioScreen", "SpeechRecognizer unavailable", t)
            null
        }
        if (recognizer == null) {
            onShowMessage(strings.speechUnavailable)
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrEmpty()) {
                    notesDraft = if (notesDraft.isBlank()) spoken else "$notesDraft\n• $spoken"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, strings.language.speechLocale)
        }
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.w("VisioScreen", "Speech recognizer start failed", e)
            isListening = false
            onShowMessage(strings.speechUnavailable)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Camera Studio Card
            item(key = "camera_preview") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0A0F1A),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hasCameraPermission && cameraEnabled) {
                                AndroidView(
                                    factory = { ctx ->
                                        PreviewView(ctx).apply {
                                            scaleType = PreviewView.ScaleType.FILL_CENTER
                                        }
                                    },
                                    update = { previewView ->
                                        val future = ProcessCameraProvider.getInstance(context)
                                        future.addListener({
                                            try {
                                                val provider = future.get()
                                                val preview = Preview.Builder().build().also {
                                                    it.surfaceProvider = previewView.surfaceProvider
                                                }
                                                val selector = if (useFrontCamera) {
                                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                                } else {
                                                    CameraSelector.DEFAULT_BACK_CAMERA
                                                }
                                                provider.unbindAll()
                                                provider.bindToLifecycle(lifecycleOwner, selector, preview)
                                            } catch (e: Exception) {
                                                Log.w("VisioScreen", "CameraX bind error", e)
                                            }
                                        }, ContextCompat.getMainExecutor(context))
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (!hasCameraPermission) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(20.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = TealElectric,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = strings.permissionNeededTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = strings.permissionNeededBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF94A3B8),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.CAMERA,
                                                    Manifest.permission.RECORD_AUDIO,
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("grant_camera_permissions_button"),
                                    ) {
                                        Text(strings.grantPermissions)
                                    }
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideocamOff,
                                        contentDescription = null,
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = strings.cameraOff,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF94A3B8),
                                    )
                                }
                            }

                            // Room code overlay pill if meeting active (tap to copy)
                            if (activeMeeting != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xAA0B0E14),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                        .clickable {
                                            ShareUtils.copyToClipboard(context, activeMeeting.title, activeMeeting.roomCode)
                                            onShowMessage(strings.roomCodeCopied)
                                        }
                                        .testTag("copy_room_code_pill"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (activeMeeting.status == MeetingStatus.ACTIVE.raw) EmeraldSuccess
                                                    else Color(0xFF64748B)
                                                )
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = activeMeeting.roomCode,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy),
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Camera/Mic Controls Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (!hasCameraPermission) {
                                        permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                                    } else {
                                        cameraEnabled = !cameraEnabled
                                    }
                                },
                                modifier = Modifier.testTag("toggle_camera_button"),
                            ) {
                                Icon(
                                    imageVector = if (cameraEnabled && hasCameraPermission) Icons.Rounded.Videocam
                                    else Icons.Rounded.VideocamOff,
                                    contentDescription = stringResource(R.string.cd_toggle_camera),
                                    tint = if (cameraEnabled && hasCameraPermission) TealElectric else Color(0xFF94A3B8),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (!hasAudioPermission) {
                                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    } else {
                                        micEnabled = !micEnabled
                                    }
                                },
                                modifier = Modifier.testTag("toggle_mic_button"),
                            ) {
                                Icon(
                                    imageVector = if (micEnabled && hasAudioPermission) Icons.Rounded.Mic
                                    else Icons.Rounded.MicOff,
                                    contentDescription = stringResource(R.string.cd_toggle_mic),
                                    tint = if (micEnabled && hasAudioPermission) TealElectric else RedError,
                                )
                            }
                            IconButton(
                                onClick = { useFrontCamera = !useFrontCamera },
                                modifier = Modifier.testTag("flip_camera_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = stringResource(R.string.cd_flip_camera),
                                    tint = Color.White,
                                )
                            }
                            if (activeMeeting != null) {
                                IconButton(
                                    onClick = {
                                        val validLink = ShareUtils.normalizeHttpsUrl(customLinkDraft)
                                        ShareUtils.shareText(
                                            context,
                                            activeMeeting.title,
                                            strings.inviteTemplate(activeMeeting.title, activeMeeting.roomCode, validLink),
                                        )
                                    },
                                    modifier = Modifier.testTag("share_meeting_invite_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = strings.shareInvite,
                                        tint = IndigoSoft,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active meeting copilot card
            if (activeMeeting != null) {
                item(key = "active_meeting_${activeMeeting.id}") {
                    val isActive = activeMeeting.status == MeetingStatus.ACTIVE.raw
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeMeeting.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${strings.roomCodeLabel}: ${activeMeeting.roomCode} · ${
                                            if (isActive) strings.meetingActive else strings.meetingEnded
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isActive) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isActive) {
                                    IconButton(
                                        onClick = { onEndMeeting(activeMeeting.id) },
                                        modifier = Modifier.testTag("end_meeting_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CallEnd,
                                            contentDescription = strings.endMeeting,
                                            tint = RedError,
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customLinkDraft,
                                onValueChange = { updated ->
                                    customLinkDraft = updated.take(500)
                                    ShareUtils.saveMeetingLink(context, activeMeeting.id, customLinkDraft)
                                },
                                label = { Text(strings.meetingLinkLabel) },
                                placeholder = { Text(strings.meetingLinkPlaceholder) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("meeting_link_input"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (customLinkDraft.isNotBlank()) {
                                            val opened = ShareUtils.openSafeUrl(context, customLinkDraft)
                                            if (!opened) {
                                                onShowMessage(strings.invalidLinkError)
                                            }
                                        } else {
                                            showProviderDialog = true
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("launch_external_room_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (customLinkDraft.isNotBlank()) strings.openMeetingLink
                                        else strings.launchExternalRoom,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (customLinkDraft.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { showProviderDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("change_video_provider_button"),
                                    ) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = strings.chooseProviderTitle, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = notesDraft,
                                onValueChange = { if (isActive) notesDraft = it.take(16000) },
                                readOnly = !isActive,
                                label = { Text(strings.meetingNotesLabel) },
                                placeholder = { Text(strings.meetingNotesHint) },
                                minLines = 3,
                                maxLines = 7,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("meeting_notes_input"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isActive) {
                                    OutlinedButton(
                                        onClick = { startDictation() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("dictate_note_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = if (isListening) RedError else TealElectric,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isListening) strings.listeningStatus else strings.dictateNote,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onSaveNotes(activeMeeting.id, notesDraft) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("save_meeting_notes_button"),
                                    ) {
                                        Text(strings.saveNotes, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            Button(
                                onClick = { onSummarizeAndExtract(activeMeeting, notesDraft) },
                                enabled = !isSummarizing && notesDraft.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("summarize_meeting_button"),
                            ) {
                                if (isSummarizing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                    )
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(strings.summarizeWithAi)
                            }

                            if (activeMeeting.aiSummary.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, IndigoSoft.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = strings.aiSummaryTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = IndigoSoft,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        RichMarkdownContent(
                                            markdown = activeMeeting.aiSummary,
                                            accentColor = IndigoSoft,
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val base = activeMeeting.title
                                    onAskDuet("Prepare a crisp collaborative agenda and talking points for \"$base\".")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("ask_duet_from_visio_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealElectric, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.askDuetAboutThis)
                            }
                        }
                    }
                }
            } else if (meetingsState is DataState.Success) {
                item(key = "empty_visio") {
                    EmptyWorkspaceIllustration(
                        title = strings.visioEmptyTitle,
                        subtitle = strings.visioEmptySubtitle,
                        actionLabel = strings.newMeeting,
                        onAction = { showNewDialog = true },
                    )
                }
            }

            // History list of sessions
            if (meetings.size > 1) {
                items(meetings, key = { it.id }) { session ->
                    val selected = session.id == activeMeeting?.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMeetingId = session.id },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${session.roomCode} · ${
                                        if (session.status == MeetingStatus.ACTIVE.raw) strings.meetingActive
                                        else strings.meetingEnded
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteMeeting(session.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("new_meeting_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.newMeeting)
        }
    }

    if (showNewDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text(strings.newMeeting) },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text(strings.meetingTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_title_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateMeeting(title) { id ->
                                selectedMeetingId = id
                            }
                            showNewDialog = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("confirm_create_meeting_button"),
                ) {
                    Text(strings.create)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showProviderDialog && activeMeeting != null) {
        AlertDialog(
            onDismissRequest = { showProviderDialog = false },
            title = { Text(strings.chooseProviderTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.providerHintNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Button(
                        onClick = {
                            showProviderDialog = false
                            ShareUtils.openGoogleMeet(context)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("provider_google_meet_button"),
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.openGoogleMeet)
                    }

                    OutlinedButton(
                        onClick = {
                            showProviderDialog = false
                            ShareUtils.openWhereby(context)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("provider_whereby_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Whereby")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProviderDialog = false }) {
                    Text(strings.close)
                }
            },
        )
    }
}
