package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.LocalizedStrings
import com.example.data.AgentAccentKey
import com.example.data.AgentRole
import com.example.data.AgentStatus
import com.example.data.MissionStatus
import com.example.data.SpeedProfile
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RedError

fun agentAccentColor(accentKey: String?): Color = when (AgentAccentKey.fromKey(accentKey)) {
    AgentAccentKey.CYAN -> AuroraTeal
    AgentAccentKey.VIOLET -> AuroraViolet
    AgentAccentKey.MAGENTA -> AuroraMagenta
    AgentAccentKey.AMBER -> AuroraAmber
    AgentAccentKey.ROSE -> AuroraRose
    AgentAccentKey.EMERALD -> EmeraldSuccess
}

fun agentRoleIcon(roleRaw: String?): ImageVector = when (AgentRole.fromRaw(roleRaw)) {
    AgentRole.RESEARCH -> Icons.Rounded.Search
    AgentRole.CODE -> Icons.Rounded.Code
    AgentRole.WRITER -> Icons.Rounded.Edit
    AgentRole.SOCIAL -> Icons.Rounded.Public
    AgentRole.PLANNER -> Icons.Rounded.EventNote
    AgentRole.ANALYST -> Icons.Rounded.Analytics
    AgentRole.CUSTOM -> Icons.Rounded.AutoAwesome
}

fun agentRoleLabel(role: AgentRole, strings: LocalizedStrings): String = when (role) {
    AgentRole.RESEARCH -> strings.roleResearch
    AgentRole.CODE -> strings.roleCode
    AgentRole.WRITER -> strings.roleWriter
    AgentRole.SOCIAL -> strings.roleSocial
    AgentRole.PLANNER -> strings.rolePlanner
    AgentRole.ANALYST -> strings.roleAnalyst
    AgentRole.CUSTOM -> strings.roleCustom
}

fun agentStatusLabel(status: AgentStatus, strings: LocalizedStrings): String = when (status) {
    AgentStatus.IDLE -> strings.agentStatusIdle
    AgentStatus.WORKING -> strings.agentStatusWorking
    AgentStatus.PAUSED -> strings.agentStatusPaused
    AgentStatus.COMPLETED -> strings.agentStatusDone
}

fun agentStatusColor(status: AgentStatus): Color = when (status) {
    AgentStatus.IDLE -> AuroraTeal
    AgentStatus.WORKING -> AuroraAmber
    AgentStatus.PAUSED -> AuroraViolet
    AgentStatus.COMPLETED -> EmeraldSuccess
}

fun missionStatusLabel(status: MissionStatus, strings: LocalizedStrings): String = when (status) {
    MissionStatus.QUEUED -> strings.missionQueued
    MissionStatus.RUNNING -> strings.missionRunning
    MissionStatus.COMPLETED -> strings.missionCompleted
    MissionStatus.FAILED -> strings.missionFailed
    MissionStatus.PAUSED -> strings.missionPaused
}

fun missionStatusColor(status: MissionStatus): Color = when (status) {
    MissionStatus.QUEUED -> AuroraViolet
    MissionStatus.RUNNING -> AuroraTeal
    MissionStatus.COMPLETED -> EmeraldSuccess
    MissionStatus.FAILED -> RedError
    MissionStatus.PAUSED -> AuroraAmber
}

fun speedLabel(profile: SpeedProfile, strings: LocalizedStrings): String = when (profile) {
    SpeedProfile.FAST -> strings.speedFast
    SpeedProfile.BALANCED -> strings.speedBalanced
    SpeedProfile.DEEP -> strings.speedDeep
}
