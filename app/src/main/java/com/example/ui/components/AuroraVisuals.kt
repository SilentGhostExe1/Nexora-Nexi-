package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet

/**
 * Breathing luminous Aurora orb evoking an intelligent live companion (Muse / Claude Duet).
 */
@Composable
fun AgentAuroraOrb(
    primaryColor: Color = AuroraTeal,
    secondaryColor: Color = AuroraViolet,
    isActive: Boolean = false,
    size: Dp = 128.dp,
    modifier: Modifier = Modifier,
) {
    val pulse: Float
    val drift: Float
    if (isActive) {
        val transition = rememberInfiniteTransition(label = "aurora_orb")
        val animatedPulse by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.10f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orb_pulse",
        )
        val animatedDrift by transition.animateFloat(
            initialValue = -0.14f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orb_drift",
        )
        pulse = animatedPulse
        drift = animatedDrift
    } else {
        pulse = 1f
        drift = 0f
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (isActive) 0.42f else 0.24f),
                    Color.Transparent,
                ),
                center = Offset(center.x + w * drift * 0.6f, center.y - h * 0.08f),
                radius = w * 0.56f * pulse,
            ),
            radius = w * 0.62f,
            center = center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = if (isActive) 0.36f else 0.20f),
                    Color.Transparent,
                ),
                center = Offset(center.x - w * drift * 0.7f, center.y + h * 0.12f),
                radius = w * 0.52f * (2f - pulse),
            ),
            radius = w * 0.58f,
            center = center,
        )
    }
}

data class DockNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val accent: Color,
)

/**
 * Floating translucent pill dock with spring active pill indicator and navigationBars safe insets.
 */
@Composable
fun FloatingNavDock(
    items: List<DockNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            tonalElevation = 10.dp,
            shadowElevation = 14.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val selected = item.id == selectedId
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) item.accent.copy(alpha = 0.18f) else Color.Transparent,
                        animationSpec = spring(),
                        label = "dock_pill_${item.id}",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) item.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(),
                        label = "dock_tint_${item.id}",
                    )

                    Surface(
                        onClick = { onSelect(item.id) },
                        shape = RoundedCornerShape(999.dp),
                        color = pillColor,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("nav_tab_${item.id.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp),
                            )
                            if (selected) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LivePresenceDot(
    color: Color,
    isPulsing: Boolean,
    modifier: Modifier = Modifier,
) {
    val alpha: Float
    if (isPulsing) {
        val transition = rememberInfiniteTransition(label = "presence_dot")
        val animatedAlpha by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot_alpha",
        )
        alpha = animatedAlpha
    } else {
        alpha = 0.95f
    }
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

/**
 * Animated equalizer bars displayed inside the composer when voice dictation is active.
 */
@Composable
fun VoiceEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "voice_eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_3",
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 310, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_4",
    )
    Row(
        modifier = modifier.size(22.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(bar1, bar2, bar3, bar4).forEach { level ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .heightIn(min = 5.dp)
                    .size(width = 3.dp, height = (18f * level).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}

