package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.AppConnectHelper
import com.example.core.GitHubDeviceCodeSession
import com.example.core.GitHubDevicePollResult
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.data.DevPlatform
import com.example.data.DevPlatformConnection
import com.example.data.ExternalActionTarget
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.launch

data class DevPlatformVisual(
    val accent: Color,
    val icon: ImageVector,
    val actionTarget: ExternalActionTarget,
    val tagline: String,
)

fun devPlatformVisual(platform: DevPlatform): DevPlatformVisual = when (platform) {
    DevPlatform.GITHUB -> DevPlatformVisual(
        accent = Color(0xFFE2E8F0),
        icon = Icons.Rounded.Code,
        actionTarget = ExternalActionTarget.GITHUB,
        tagline = "Repos, Issues & PRs",
    )
    DevPlatform.SUPABASE -> DevPlatformVisual(
        accent = Color(0xFF3ECF8E),
        icon = Icons.Rounded.Storage,
        actionTarget = ExternalActionTarget.SUPABASE,
        tagline = "Postgres, Auth & SQL",
    )
    DevPlatform.VERCEL -> DevPlatformVisual(
        accent = Color(0xFFF8FAFC),
        icon = Icons.Rounded.RocketLaunch,
        actionTarget = ExternalActionTarget.VERCEL,
        tagline = "Deployments & Edge",
    )
    DevPlatform.CLOUDFLARE -> DevPlatformVisual(
        accent = Color(0xFFF6821F),
        icon = Icons.Rounded.CloudQueue,
        actionTarget = ExternalActionTarget.CLOUDFLARE,
        tagline = "DNS, Workers & WAF",
    )
    DevPlatform.FIREBASE -> DevPlatformVisual(
        accent = Color(0xFFFFCA28),
        icon = Icons.Rounded.LocalFireDepartment,
        actionTarget = ExternalActionTarget.FIREBASE,
        tagline = "Firestore, Auth & AI",
    )
}

@Composable
fun DevPlatformCard(
    connection: DevPlatformConnection,
    strings: LocalizedStrings,
    isBusy: Boolean,
    onConnectClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onDraftAiClick: (ExternalActionTarget) -> Unit,
    onAnalyzeInChatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val platform = connection.platform
    val visual = devPlatformVisual(platform)
    val accent = visual.accent

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accent.copy(alpha = if (connection.isConnected) 0.58f else 0.28f),
                    AuroraViolet.copy(alpha = 0.24f),
                )
            ),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dev_platform_card_${platform.raw}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = platform.displayName,
                        tint = accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LivePresenceDot(
                            color = if (connection.isConnected) EmeraldSuccess else MaterialTheme.colorScheme.outline,
                            isPulsing = isBusy,
                        )
                        if (connection.isBuiltIn) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldSuccess.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = strings.appsBuiltInLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = connection.statusNote.ifBlank { visual.tagline },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (connection.isConnected) accent.copy(alpha = 0.9f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isBusy) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    IconButton(
                        onClick = { ShareUtils.openSafeUrl(context, platform.dashboardUrl) },
                        modifier = Modifier.testTag("open_dashboard_${platform.raw}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = strings.appsOpenDashboard,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (connection.items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    connection.items.take(4).forEach { item ->
                        Surface(
                            onClick = {
                                if (item.url.isNotBlank()) ShareUtils.openSafeUrl(context, item.url)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (item.badge.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = item.badge.take(12),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!connection.isConnected && !connection.isBuiltIn) {
                    Button(
                        onClick = onConnectClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF06071A),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("connect_dev_${platform.raw}"),
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.appsConfigureToken, fontWeight = FontWeight.Bold)
                    }
                } else {
                    if (!connection.isBuiltIn) {
                        OutlinedButton(
                            onClick = onRefreshClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("refresh_dev_${platform.raw}"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.appsSyncResources)
                        }
                    }
                    Button(
                        onClick = onAnalyzeInChatClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraViolet.copy(alpha = 0.9f),
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("analyze_dev_${platform.raw}"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.appsSendSummaryToChat)
                    }
                }

                OutlinedButton(
                    onClick = { onDraftAiClick(visual.actionTarget) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("draft_dev_${platform.raw}"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(strings.appsDraftWithAi)
                }

                if (connection.isConnected && !connection.isBuiltIn) {
                    TextButton(
                        onClick = onDisconnectClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("disconnect_dev_${platform.raw}"),
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.appsDisconnect)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectDevPlatformSheet(
    platform: DevPlatform,
    existingSecondary: String,
    strings: LocalizedStrings,
    onSaveAndSync: (token: String, secondary: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val visual = devPlatformVisual(platform)

    var token by remember(platform) { mutableStateOf("") }
    var detectedToken by remember(platform) { mutableStateOf<String?>(null) }
    var secondary by remember(platform, existingSecondary) { mutableStateOf(existingSecondary) }
    var waitingForReturn by remember(platform) { mutableStateOf(false) }
    var showManualInput by remember(platform) { mutableStateOf(false) }
    var deviceSession by remember(platform) { mutableStateOf<GitHubDeviceCodeSession?>(null) }
    var deviceError by remember(platform) { mutableStateOf<String?>(null) }
    var isStartingDeviceFlow by remember(platform) { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val canUseGitHubDeviceFlow = platform == DevPlatform.GITHUB && AppConnectHelper.isGitHubDeviceFlowAvailable()

    val secondaryLabel = when (platform) {
        DevPlatform.GITHUB -> strings.appsSecondaryGithub
        DevPlatform.SUPABASE -> strings.appsSecondarySupabase
        DevPlatform.VERCEL -> strings.appsSecondaryVercel
        DevPlatform.CLOUDFLARE -> strings.appsSecondaryCloudflare
        DevPlatform.FIREBASE -> ""
    }

    // Automatically detect a matching token in the clipboard when returning from the browser
    DisposableEffect(lifecycleOwner, platform, waitingForReturn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForReturn && deviceSession == null) {
                val found = AppConnectHelper.readClipboardTokenIfMatching(context) { candidate ->
                    AppConnectHelper.looksLikeTokenFor(platform, candidate)
                }
                if (!found.isNullOrBlank()) {
                    detectedToken = found
                    token = found
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun launchOneTapConnect() {
        deviceError = null
        if (canUseGitHubDeviceFlow) {
            isStartingDeviceFlow = true
            scope.launch {
                AppConnectHelper.startGitHubDeviceFlow()
                    .onSuccess { session ->
                        deviceSession = session
                        isStartingDeviceFlow = false
                        waitingForReturn = true
                        ShareUtils.copyToClipboard(context, "GitHub Code", session.userCode)
                        ShareUtils.openSafeUrl(context, session.verificationUri)
                        when (val poll = AppConnectHelper.pollGitHubDeviceToken(session)) {
                            is GitHubDevicePollResult.Authorized -> {
                                deviceSession = null
                                waitingForReturn = false
                                onSaveAndSync(poll.accessToken, secondary)
                            }
                            is GitHubDevicePollResult.Expired -> {
                                deviceSession = null
                                waitingForReturn = false
                                deviceError = "Code expiré — réessayez."
                            }
                            is GitHubDevicePollResult.Failed -> {
                                deviceSession = null
                                waitingForReturn = false
                                deviceError = poll.message
                            }
                        }
                    }
                    .onFailure { e ->
                        isStartingDeviceFlow = false
                        deviceError = e.localizedMessage
                        // Seamless fallback to direct browser authorization URL
                        waitingForReturn = true
                        ShareUtils.openSafeUrl(context, AppConnectHelper.authorizeUrlFor(platform))
                    }
            }
        } else {
            waitingForReturn = true
            ShareUtils.openSafeUrl(context, AppConnectHelper.authorizeUrlFor(platform))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(visual.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(visual.icon, contentDescription = null, tint = visual.accent, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = platform.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = visual.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = visual.accent,
                    )
                }
            }

            Text(
                text = strings.appsDevConnectHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Active GitHub Device Flow code card
            val activeSession = deviceSession
            if (activeSession != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = visual.accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.appsGithubDeviceHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = activeSession.userCode,
                            style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 3.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = visual.accent,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = visual.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.appsGithubDeviceWaiting,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                ShareUtils.copyToClipboard(context, "GitHub Code", activeSession.userCode)
                                ShareUtils.openSafeUrl(context, activeSession.verificationUri)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.appsGithubDeviceCodeCopied(activeSession.userCode), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Auto-detected key ready for 1-tap connect
            val readyToken = detectedToken
            if (!readyToken.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, EmeraldSuccess.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detected_token_card_${platform.raw}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.appsTokenDetectedTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess,
                            )
                        }
                        Text(
                            text = strings.appsTokenDetectedBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(
                            onClick = { onSaveAndSync(readyToken, secondary) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccess,
                                contentColor = Color(0xFF06071A),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("auto_connect_confirm_btn"),
                        ) {
                            Text(strings.appsConnectNowBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Primary 1-tap Connect CTA
            if (activeSession == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.appsOneTapStepHint(platform.displayName),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                Button(
                    onClick = ::launchOneTapConnect,
                    enabled = !isStartingDeviceFlow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visual.accent,
                        contentColor = Color(0xFF06071A),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("one_tap_open_site_${platform.raw}"),
                ) {
                    if (isStartingDeviceFlow) {
                        CircularProgressIndicator(
                            color = Color(0xFF06071A),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.appsOpenAndConnect(platform.displayName),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (waitingForReturn && readyToken.isNullOrBlank() && activeSession == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AuroraTeal.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            color = AuroraTeal,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.appsWaitingReturn,
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraTeal,
                        )
                    }
                }
            }

            if (!deviceError.isNullOrBlank()) {
                Text(
                    text = deviceError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AuroraRose,
                )
            }

            // Collapsible manual fallback for power users
            TextButton(
                onClick = { showManualInput = !showManualInput },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("toggle_manual_connect_${platform.raw}"),
            ) {
                Text(strings.appsManualPasteToggle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (showManualInput) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (showManualInput) {
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it.trim().take(512) },
                    label = { Text(strings.appsTokenInputLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dev_token_input_${platform.raw}"),
                )

                if (secondaryLabel.isNotBlank()) {
                    OutlinedTextField(
                        value = secondary,
                        onValueChange = { secondary = it.take(200) },
                        label = { Text(secondaryLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dev_secondary_input_${platform.raw}"),
                    )
                }

                Button(
                    onClick = { onSaveAndSync(token, secondary) },
                    enabled = token.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visual.accent,
                        contentColor = Color(0xFF06071A),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("dev_save_connect_btn"),
                ) {
                    Text(strings.appsSaveConnect, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AuroraTeal.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AuroraTeal, modifier = Modifier.size(18.dp))
                    Text(
                        text = strings.appsSecurityNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraTeal,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BufferConnectSheet(
    strings: LocalizedStrings,
    onConnect: (token: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val bufferBlue = Color(0xFF2C4BFF)
    var token by remember { mutableStateOf("") }
    var detectedToken by remember { mutableStateOf<String?>(null) }
    var waitingForReturn by remember { mutableStateOf(false) }
    var showManualInput by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(lifecycleOwner, waitingForReturn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForReturn) {
                val found = AppConnectHelper.readClipboardTokenIfMatching(context) { candidate ->
                    AppConnectHelper.looksLikeBufferToken(candidate)
                }
                if (!found.isNullOrBlank()) {
                    detectedToken = found
                    token = found
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bufferBlue.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScheduleSend,
                        contentDescription = null,
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.bufferTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.bufferTokenHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93C5FD),
                    )
                }
            }

            Text(
                text = strings.appsDevConnectHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val readyToken = detectedToken
            if (!readyToken.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, EmeraldSuccess.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.appsTokenDetectedTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess,
                            )
                        }
                        Text(
                            text = strings.appsTokenDetectedBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(
                            onClick = { onConnect(readyToken) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccess,
                                contentColor = Color(0xFF06071A),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("auto_connect_buffer_btn"),
                        ) {
                            Text(strings.appsConnectNowBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = strings.appsOneTapStepHint("Buffer"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }

            Button(
                onClick = {
                    waitingForReturn = true
                    ShareUtils.openSafeUrl(context, AppConnectHelper.BUFFER_CONNECT_URL)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = bufferBlue,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("one_tap_open_site_buffer"),
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.appsOpenAndConnect("Buffer"), fontWeight = FontWeight.Bold)
            }

            if (waitingForReturn && readyToken.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AuroraTeal.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            color = AuroraTeal,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.appsWaitingReturn,
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraTeal,
                        )
                    }
                }
            }

            TextButton(
                onClick = { showManualInput = !showManualInput },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("toggle_manual_connect_buffer"),
            ) {
                Text(strings.appsManualPasteToggle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (showManualInput) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (showManualInput) {
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it.trim().take(300) },
                    label = { Text(strings.bufferTokenLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buffer_token_input"),
                )
                Button(
                    onClick = { onConnect(token) },
                    enabled = token.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = bufferBlue,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("save_buffer_button"),
                ) {
                    Text(strings.appsSaveConnect, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AuroraTeal.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AuroraTeal, modifier = Modifier.size(18.dp))
                    Text(
                        text = strings.appsSecurityNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraTeal,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
