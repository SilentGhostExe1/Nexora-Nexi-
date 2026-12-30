package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.LocalizedStrings
import com.example.data.MissionStepEntry
import com.example.data.MissionStepState
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RedError
import kotlinx.coroutines.delay

fun formatDurationExact(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    if (totalSec < 60L) return "${totalSec}s"
    val totalMin = totalSec / 60L
    val remSec = totalSec % 60L
    if (totalMin < 60L) {
        return if (remSec == 0L) "${totalMin}min" else "${totalMin}min ${remSec}s"
    }
    val hours = totalMin / 60L
    val remMin = totalMin % 60L
    return if (remMin == 0L) "${hours}h" else "${hours}h ${remMin}min"
}

@Composable
fun rememberLiveElapsedMs(
    isRunning: Boolean,
    startedAtMs: Long,
    finishedAtMs: Long,
    fallbackDurationMs: Long = 0L,
): Long {
    var nowMs by remember(startedAtMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isRunning, startedAtMs) {
        if (!isRunning || startedAtMs <= 0L) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    return when {
        startedAtMs <= 0L -> fallbackDurationMs.coerceAtLeast(0L)
        isRunning -> (nowMs - startedAtMs).coerceAtLeast(0L)
        finishedAtMs > startedAtMs -> (finishedAtMs - startedAtMs).coerceAtLeast(0L)
        fallbackDurationMs > 0L -> fallbackDurationMs
        else -> (nowMs - startedAtMs).coerceAtLeast(0L)
    }
}

@Composable
fun AgentExecutionTraceBox(
    agentName: String,
    isRunning: Boolean,
    elapsedMs: Long,
    thoughtDurationMs: Long,
    steps: List<MissionStepEntry>,
    strings: LocalizedStrings,
    accent: Color = AuroraTeal,
    cycleLabel: String? = null,
    defaultExpanded: Boolean = isRunning,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(agentName, defaultExpanded) { mutableStateOf(defaultExpanded) }
    val timeText = formatDurationExact(elapsedMs)
    val headerText = if (isRunning) {
        strings.durationRunningFor(agentName, timeText)
    } else {
        strings.durationRanFor(agentName, timeText)
    }
    val activeStep = steps.firstOrNull { it.state == MissionStepState.RUNNING }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header row matching screenshot 1 & 2 ("Agent • Running for 1min 45s" / "Ran for 3min 28s")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("agent_trace_header"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isRunning) {
                ArcSpinnerIndicator(color = accent, sizeDp = 16)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = headerText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.SemiBold,
                color = if (isRunning) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!cycleLabel.isNullOrBlank()) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AuroraMagenta.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AuroraMagenta.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = cycleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AuroraMagenta,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Active step banner + Thought timing row (Screenshot 1 layout)
                if (activeStep != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    ) {
                        ArcSpinnerIndicator(color = accent, sizeDp = 14)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = activeStep.label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (thoughtDurationMs > 0L || isRunning) {
                    val thoughtText = if (thoughtDurationMs > 0L) {
                        strings.thoughtForLabel(formatDurationExact(thoughtDurationMs))
                    } else {
                        strings.stepThinking
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = AuroraViolet,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = thoughtText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Rounded bordered Step Checklist Card matching Screenshot 2
                if (steps.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
                        border = BorderStroke(
                            1.dp,
                            if (isRunning) accent.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_checklist_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            steps.forEach { step ->
                                StepChecklistRow(step = step, accent = accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepChecklistRow(
    step: MissionStepEntry,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (step.state) {
            MissionStepState.DONE -> {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(EmeraldSuccess.copy(alpha = 0.2f))
                        .border(1.dp, EmeraldSuccess.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            MissionStepState.RUNNING -> {
                ArcSpinnerIndicator(color = accent, sizeDp = 18)
            }
            MissionStepState.FAILED -> {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = RedError,
                    modifier = Modifier.size(18.dp),
                )
            }
            MissionStepState.PENDING -> {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(
                            1.2.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f),
                            CircleShape,
                        ),
                )
            }
        }

        Spacer(Modifier.width(10.dp))
        Text(
            text = step.label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (step.state == MissionStepState.RUNNING) FontWeight.SemiBold else FontWeight.Normal,
            color = when (step.state) {
                MissionStepState.DONE -> MaterialTheme.colorScheme.onSurface
                MissionStepState.RUNNING -> accent
                MissionStepState.FAILED -> RedError
                MissionStepState.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (step.durationSec > 0L) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatDurationExact(step.durationSec * 1000L),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ArcSpinnerIndicator(
    color: Color,
    sizeDp: Int,
) {
    val transition = rememberInfiniteTransition(label = "arc_spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "arc_angle",
    )
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val strokeWidth = 2.dp.toPx()
        drawArc(
            color = color.copy(alpha = 0.2f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 210f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}
