package com.example.core

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.AgentStatus
import com.example.data.CHAT_CHANNEL_MAIN
import com.example.data.ExternalLlmFallbackClient
import com.example.data.MissionDurationMode
import com.example.data.MissionStatus
import com.example.data.MissionStepEntry
import com.example.data.MissionStepState
import com.example.data.SpeedProfile
import com.example.data.SyncMuseAiService
import com.example.data.SyncMuseRepository
import com.example.data.agentChannelId
import com.example.data.encodeMissionSteps
import com.example.data.parseMissionSteps
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "AgentMissionWorker"
private const val WATCH_WORK_NAME = "syncmuse_autonomous_watch"

object AgentWorkScheduler {

    fun enqueueMission(
        context: Context,
        userId: String,
        projectId: String,
        missionId: String,
        agentId: String,
        agentName: String,
        agentRole: String,
        agentInstructions: String,
        title: String,
        prompt: String,
        languageCode: String,
        speedProfile: SpeedProfile,
        durationMode: MissionDurationMode = MissionDurationMode.STANDARD,
        targetHours: Int = durationMode.defaultHours,
        totalCycles: Int = durationMode.defaultCycles,
        initialDelayMinutes: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    ) {
        val data = workDataOf(
            AgentMissionWorker.KEY_USER_ID to userId,
            AgentMissionWorker.KEY_PROJECT_ID to projectId,
            AgentMissionWorker.KEY_MISSION_ID to missionId,
            AgentMissionWorker.KEY_AGENT_ID to agentId,
            AgentMissionWorker.KEY_AGENT_NAME to agentName,
            AgentMissionWorker.KEY_AGENT_ROLE to agentRole,
            AgentMissionWorker.KEY_AGENT_INSTRUCTIONS to agentInstructions,
            AgentMissionWorker.KEY_TITLE to title,
            AgentMissionWorker.KEY_PROMPT to prompt,
            AgentMissionWorker.KEY_LANGUAGE to languageCode,
            AgentMissionWorker.KEY_SPEED to speedProfile.raw,
            AgentMissionWorker.KEY_DURATION_MODE to durationMode.raw,
            AgentMissionWorker.KEY_TARGET_HOURS to targetHours.coerceIn(0, 24),
            AgentMissionWorker.KEY_TOTAL_CYCLES to totalCycles.coerceIn(1, 12),
        )
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val builder = OneTimeWorkRequestBuilder<AgentMissionWorker>()
            .setConstraints(constraints)
            .setInputData(data)
            .addTag("mission_$missionId")

        if (initialDelayMinutes > 0L) {
            builder.setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
        }

        WorkManager.getInstance(context)
            .enqueueUniqueWork("mission_$missionId", policy, builder.build())
    }

    fun cancelMissionWork(context: Context, missionId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("mission_$missionId")
    }

    fun setAutonomousWatchEnabled(
        context: Context,
        enabled: Boolean,
        userId: String,
        projectId: String,
        languageCode: String,
    ) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WATCH_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val data = workDataOf(
            AgentMissionWorker.KEY_USER_ID to userId,
            AgentMissionWorker.KEY_PROJECT_ID to projectId,
            AgentMissionWorker.KEY_LANGUAGE to languageCode,
        )
        val periodic = PeriodicWorkRequestBuilder<AgentWatchWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setInputData(data)
            .build()

        wm.enqueueUniquePeriodicWork(
            WATCH_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic,
        )
    }
}

class AgentMissionWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    private fun stamp(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    private fun formatElapsedCompact(ms: Long): String {
        val sec = (ms.coerceAtLeast(0L) / 1000L)
        if (sec < 60L) return "${sec}s"
        val min = sec / 60L
        val remSec = sec % 60L
        if (min < 60L) return if (remSec == 0L) "${min}min" else "${min}min ${remSec}s"
        val h = min / 60L
        val remMin = min % 60L
        return if (remMin == 0L) "${h}h" else "${h}h ${remMin}min"
    }

    override suspend fun doWork(): Result {
        val userId = inputData.getString(KEY_USER_ID).orEmpty()
        val projectId = inputData.getString(KEY_PROJECT_ID).orEmpty()
        val missionId = inputData.getString(KEY_MISSION_ID).orEmpty()
        val agentId = inputData.getString(KEY_AGENT_ID).orEmpty()
        val agentName = inputData.getString(KEY_AGENT_NAME).orEmpty().ifBlank { "Nexora Nexi" }
        val agentRole = inputData.getString(KEY_AGENT_ROLE).orEmpty().ifBlank { "CUSTOM" }
        val agentInstructions = inputData.getString(KEY_AGENT_INSTRUCTIONS).orEmpty()
        val title = inputData.getString(KEY_TITLE).orEmpty()
        val prompt = inputData.getString(KEY_PROMPT).orEmpty()
        val lang = AppLanguage.fromCode(inputData.getString(KEY_LANGUAGE))
        val speed = SpeedProfile.fromRaw(inputData.getString(KEY_SPEED))
        val durationMode = MissionDurationMode.fromRaw(inputData.getString(KEY_DURATION_MODE))
        val targetHours = inputData.getInt(KEY_TARGET_HOURS, durationMode.defaultHours).coerceIn(0, 24)
        val totalCyclesInput = inputData.getInt(KEY_TOTAL_CYCLES, durationMode.defaultCycles).coerceIn(1, 12)

        if (userId.isBlank() || projectId.isBlank() || missionId.isBlank() || prompt.isBlank()) {
            return Result.failure()
        }
        val activeUid = Firebase.auth.currentUser?.uid
        if (activeUid != userId) {
            Log.w(TAG, "Skipping background mission: user session changed or signed out.")
            return Result.failure()
        }

        val dbId = applicationContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        val repo = SyncMuseRepository(db)
        val ai = SyncMuseAiService()
        val missionDocRef = db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("missions").document(missionId)

        val existingDoc = runCatching { missionDocRef.get().await() }.getOrNull()
        if (existingDoc != null && existingDoc.exists()) {
            val currentStatus = existingDoc.getString("status").orEmpty()
            if (currentStatus == MissionStatus.PAUSED.raw || currentStatus == MissionStatus.COMPLETED.raw) {
                return Result.success()
            }
        }

        val startedAtMs = existingDoc?.getLong("startedAtMs")?.takeIf { it > 0L } ?: System.currentTimeMillis()
        val existingCyclesCompleted = (existingDoc?.getLong("cyclesCompleted")?.toInt() ?: 0).coerceAtLeast(0)
        val totalCycles = (existingDoc?.getLong("totalCycles")?.toInt() ?: totalCyclesInput).coerceIn(1, 12)
        val currentCycle = (existingCyclesCompleted + 1).coerceIn(1, totalCycles)
        var accumulatedThoughtMs = existingDoc?.getLong("thoughtDurationMs")?.coerceAtLeast(0L) ?: 0L
        val previousLogs = existingDoc?.getString("logs").orEmpty()
        val previousResult = existingDoc?.getString("result").orEmpty()
        val existingSteps = parseMissionSteps(existingDoc?.getString("stepsText").orEmpty()).toMutableList()

        val logBuilder = StringBuilder(previousLogs)
        fun addLog(line: String) {
            if (logBuilder.isNotEmpty()) logBuilder.append('\n')
            logBuilder.append("[${stamp()}] $line")
        }

        val primaryChannel = if (agentId.isNotBlank()) agentChannelId(agentId) else CHAT_CHANNEL_MAIN
        val accentKey = existingDoc?.getString("senderAccentKey")?.takeIf { it.isNotBlank() } ?: "cyan"

        suspend fun postReport(
            detailedBody: String,
            mainSummary: String? = null,
        ) {
            val cleanBody = detailedBody.trim()
            if (cleanBody.isEmpty()) return
            runCatching {
                repo.addChatMessage(
                    projectId = projectId,
                    role = "model",
                    content = cleanBody,
                    channelId = primaryChannel,
                    senderAgentId = agentId,
                    senderAgentName = agentName,
                    senderAccentKey = accentKey,
                )
            }
            if (primaryChannel != CHAT_CHANNEL_MAIN && !mainSummary.isNullOrBlank()) {
                runCatching {
                    repo.addChatMessage(
                        projectId = projectId,
                        role = "model",
                        content = mainSummary.trim(),
                        channelId = CHAT_CHANNEL_MAIN,
                        senderAgentId = agentId,
                        senderAgentName = agentName,
                        senderAccentKey = accentKey,
                    )
                }
            }
        }

        // Promote to a dataSync Foreground Notification so long-running tasks are respected by Android OS
        runCatching {
            val fgText = if (totalCycles > 1) {
                "$agentName · Cycle $currentCycle/$totalCycles · ${formatElapsedCompact(System.currentTimeMillis() - startedAtMs)}"
            } else {
                "$agentName · $title"
            }
            setForeground(
                AgentNotificationHelper.createForegroundInfo(
                    context = applicationContext,
                    title = "Nexora Nexi · $agentName",
                    body = fgText,
                    notificationId = missionId.hashCode(),
                )
            )
        }

        return try {
            if (totalCycles == 1) {
                // Standard single-pass execution with 3 visible live checklist steps
                val steps = if (existingSteps.size >= 3) {
                    existingSteps
                } else {
                    mutableListOf(
                        MissionStepEntry(
                            MissionStepState.RUNNING,
                            when (lang) {
                                AppLanguage.FR -> "Lecture du contexte & planification"
                                AppLanguage.ES -> "Lectura de contexto y planificación"
                                AppLanguage.EN -> "Reading context & planning"
                            }
                        ),
                        MissionStepEntry(
                            MissionStepState.PENDING,
                            when (lang) {
                                AppLanguage.FR -> "Réflexion approfondie"
                                AppLanguage.ES -> "Análisis profundo"
                                AppLanguage.EN -> "Deep reasoning"
                            }
                        ),
                        MissionStepEntry(
                            MissionStepState.PENDING,
                            when (lang) {
                                AppLanguage.FR -> "Rédaction du livrable final"
                                AppLanguage.ES -> "Redacción del entregable final"
                                AppLanguage.EN -> "Drafting final deliverable"
                            }
                        ),
                    )
                }

                val startMsg = when (lang) {
                    AppLanguage.FR -> "$agentName démarre la mission en arrière-plan…"
                    AppLanguage.ES -> "$agentName inicia la misión en segundo plano…"
                    AppLanguage.EN -> "$agentName started the mission in background…"
                }
                addLog(startMsg)
                repo.updateMissionState(
                    projectId = projectId,
                    missionId = missionId,
                    status = MissionStatus.RUNNING,
                    progress = 15,
                    currentStep = steps[0].label,
                    logs = logBuilder.toString(),
                    startedAtMs = startedAtMs,
                    stepsText = encodeMissionSteps(steps),
                )
                if (agentId.isNotBlank()) {
                    repo.updateAgentStatus(
                        projectId = projectId,
                        agentId = agentId,
                        status = AgentStatus.WORKING,
                        currentTask = title.take(120),
                    )
                }

                val planStartMsg = when (lang) {
                    AppLanguage.FR -> "$agentName démarre « $title » (${steps.size} phases)."
                    AppLanguage.ES -> "$agentName inicia « $title » (${steps.size} fases)."
                    AppLanguage.EN -> "$agentName is starting \"$title\" (${steps.size} phases)."
                }
                postReport(
                    detailedBody = when (lang) {
                        AppLanguage.FR -> "📋 **Rapport · Démarrage**\nMission : **$title**\nJe commence l'analyse du contexte et la planification."
                        AppLanguage.ES -> "📋 **Informe · Inicio**\nMisión: **$title**\nComienzo el análisis de contexto y la planificación."
                        AppLanguage.EN -> "📋 **Report · Started**\nMission: **$title**\nStarting context analysis and execution planning."
                    },
                    mainSummary = "📋 $planStartMsg",
                )

                val planStartMs = System.currentTimeMillis()
                val aiSteps = ai.executeMissionPlan(
                    missionTitle = title,
                    missionPrompt = prompt,
                    agentName = agentName,
                    agentRole = agentRole,
                    language = lang,
                )
                val planSec = ((System.currentTimeMillis() - planStartMs) / 1000L).coerceAtLeast(1L)
                accumulatedThoughtMs += (System.currentTimeMillis() - planStartMs)
                aiSteps.forEachIndexed { idx, s -> addLog("Étape ${idx + 1}: $s") }

                val detailedSteps = if (aiSteps.isNotEmpty()) {
                    buildList {
                        add(steps[0].copy(state = MissionStepState.DONE, durationSec = planSec))
                        aiSteps.forEachIndexed { idx, label ->
                            add(
                                MissionStepEntry(
                                    state = if (idx == 0) MissionStepState.RUNNING else MissionStepState.PENDING,
                                    label = label,
                                )
                            )
                        }
                    }.toMutableList()
                } else {
                    steps[0] = steps[0].copy(state = MissionStepState.DONE, durationSec = planSec)
                    steps[1] = steps[1].copy(state = MissionStepState.RUNNING)
                    steps
                }

                val activeLabel = detailedSteps.firstOrNull { it.state == MissionStepState.RUNNING }?.label
                    ?: startMsg
                repo.updateMissionState(
                    projectId = projectId,
                    missionId = missionId,
                    status = MissionStatus.RUNNING,
                    progress = 48,
                    currentStep = activeLabel,
                    logs = logBuilder.toString(),
                    thoughtDurationMs = accumulatedThoughtMs,
                    stepsText = encodeMissionSteps(detailedSteps),
                )
                if (aiSteps.isNotEmpty()) {
                    val planList = aiSteps.mapIndexed { idx, item -> "${idx + 1}. $item" }.joinToString("\n")
                    postReport(
                        detailedBody = when (lang) {
                            AppLanguage.FR -> "⚙️ **Rapport · Plan prêt (48%)**\nMission : **$title**\n$planList\n\nExécution en cours : $activeLabel"
                            AppLanguage.ES -> "⚙️ **Informe · Plan listo (48%)**\nMisión: **$title**\n$planList\n\nEjecutando: $activeLabel"
                            AppLanguage.EN -> "⚙️ **Report · Plan Ready (48%)**\nMission: **$title**\n$planList\n\nNow running: $activeLabel"
                        }
                    )
                }

                val execStartMs = System.currentTimeMillis()
                val deliverable = ai.executeMissionWork(
                    missionTitle = title,
                    missionPrompt = prompt,
                    planSteps = aiSteps,
                    agentName = agentName,
                    agentRole = agentRole,
                    agentInstructions = agentInstructions,
                    language = lang,
                    speedProfile = speed,
                )
                val execDurationMs = System.currentTimeMillis() - execStartMs
                accumulatedThoughtMs += execDurationMs
                val perStepSec = ((execDurationMs / 1000L) / detailedSteps.count { it.state != MissionStepState.DONE }.coerceAtLeast(1)).coerceAtLeast(1L)
                val finishedSteps = detailedSteps.map { st ->
                    if (st.state == MissionStepState.DONE) st
                    else st.copy(state = MissionStepState.DONE, durationSec = perStepSec)
                }

                val finishedAtMs = System.currentTimeMillis()
                val doneMsg = when (lang) {
                    AppLanguage.FR -> "Terminé en ${formatElapsedCompact(finishedAtMs - startedAtMs)}"
                    AppLanguage.ES -> "Completado en ${formatElapsedCompact(finishedAtMs - startedAtMs)}"
                    AppLanguage.EN -> "Completed in ${formatElapsedCompact(finishedAtMs - startedAtMs)}"
                }
                addLog(doneMsg)
                repo.updateMissionState(
                    projectId = projectId,
                    missionId = missionId,
                    status = MissionStatus.COMPLETED,
                    progress = 100,
                    currentStep = doneMsg,
                    logs = logBuilder.toString(),
                    result = deliverable.ifBlank { doneMsg },
                    startedAtMs = startedAtMs,
                    finishedAtMs = finishedAtMs,
                    thoughtDurationMs = accumulatedThoughtMs,
                    cyclesCompleted = 1,
                    stepsText = encodeMissionSteps(finishedSteps),
                )
                if (agentId.isNotBlank()) {
                    repo.updateAgentStatus(
                        projectId = projectId,
                        agentId = agentId,
                        status = AgentStatus.COMPLETED,
                        currentTask = "",
                        incrementCompleted = true,
                    )
                }
                val finalBody = deliverable.ifBlank { doneMsg }
                val summarySnippet = finalBody.replace("\n", " ").trim().take(280)
                postReport(
                    detailedBody = when (lang) {
                        AppLanguage.FR -> "✅ **Rapport · Mission terminée** ($doneMsg)\n**$title**\n\n$finalBody"
                        AppLanguage.ES -> "✅ **Informe · Misión completada** ($doneMsg)\n**$title**\n\n$finalBody"
                        AppLanguage.EN -> "✅ **Report · Mission Completed** ($doneMsg)\n**$title**\n\n$finalBody"
                    },
                    mainSummary = "✅ **$agentName** · **$title** ($doneMsg)\n$summarySnippet",
                )
                AgentNotificationHelper.showMissionUpdate(
                    context = applicationContext,
                    title = "$agentName · $title",
                    body = doneMsg,
                    notificationId = missionId.hashCode(),
                )
                Result.success()
            } else {
                // Multi-hour / Overnight chained autonomous cycle execution
                val cycleSteps = if (existingSteps.size >= totalCycles) {
                    existingSteps
                } else {
                    val phaseNamesFr = listOf(
                        "Cadrage & recherche initiale",
                        "Exploration & pistes avancées",
                        "Analyse critique & cas limites",
                        "Production détaillée & solutions",
                        "Vérification & optimisation",
                        "Synthèse finale complète",
                    )
                    val phaseNamesEn = listOf(
                        "Framing & initial research",
                        "Deep exploration & hypotheses",
                        "Critical audit & edge cases",
                        "Detailed production & solutions",
                        "Verification & refinement",
                        "Final executive synthesis",
                    )
                    val phaseNamesEs = listOf(
                        "Marco e investigación inicial",
                        "Exploración profunda e hipótesis",
                        "Auditoría crítica y casos límite",
                        "Producción detallada",
                        "Verificación y optimización",
                        "Síntesis ejecutiva final",
                    )
                    val names = when (lang) {
                        AppLanguage.FR -> phaseNamesFr
                        AppLanguage.ES -> phaseNamesEs
                        AppLanguage.EN -> phaseNamesEn
                    }
                    (1..totalCycles).map { idx ->
                        val baseName = names.getOrElse(idx - 1) {
                            when (lang) {
                                AppLanguage.FR -> "Cycle autonome $idx"
                                AppLanguage.ES -> "Ciclo autónomo $idx"
                                AppLanguage.EN -> "Autonomous cycle $idx"
                            }
                        }
                        MissionStepEntry(
                            state = when {
                                idx < currentCycle -> MissionStepState.DONE
                                idx == currentCycle -> MissionStepState.RUNNING
                                else -> MissionStepState.PENDING
                            },
                            label = "Cycle $idx/$totalCycles · $baseName",
                        )
                    }.toMutableList()
                }

                // Ensure current cycle index is marked RUNNING
                for (i in cycleSteps.indices) {
                    cycleSteps[i] = when {
                        i < currentCycle - 1 -> if (cycleSteps[i].state == MissionStepState.DONE) cycleSteps[i] else cycleSteps[i].copy(state = MissionStepState.DONE)
                        i == currentCycle - 1 -> cycleSteps[i].copy(state = MissionStepState.RUNNING)
                        else -> cycleSteps[i].copy(state = MissionStepState.PENDING)
                    }
                }

                val cycleStepLabel = cycleSteps.getOrNull(currentCycle - 1)?.label ?: "Cycle $currentCycle/$totalCycles"
                addLog("Début $cycleStepLabel")
                repo.updateMissionState(
                    projectId = projectId,
                    missionId = missionId,
                    status = MissionStatus.RUNNING,
                    progress = (((currentCycle - 1) * 100) / totalCycles).coerceIn(5, 92),
                    currentStep = cycleStepLabel,
                    logs = logBuilder.toString(),
                    startedAtMs = startedAtMs,
                    cyclesCompleted = currentCycle - 1,
                    stepsText = encodeMissionSteps(cycleSteps),
                )
                if (agentId.isNotBlank()) {
                    repo.updateAgentStatus(
                        projectId = projectId,
                        agentId = agentId,
                        status = AgentStatus.WORKING,
                        currentTask = "$cycleStepLabel · $title".take(120),
                    )
                }

                val planStartMs = System.currentTimeMillis()
                val planSteps = ai.executeMissionPlan(
                    missionTitle = "$title (Cycle $currentCycle/$totalCycles)",
                    missionPrompt = prompt,
                    agentName = agentName,
                    agentRole = agentRole,
                    language = lang,
                )
                val execStartMs = System.currentTimeMillis()
                val cycleDeliverable = ai.executeOvernightCycle(
                    missionTitle = title,
                    missionPrompt = prompt,
                    planSteps = planSteps,
                    cycleIndex = currentCycle,
                    totalCycles = totalCycles,
                    previousResult = previousResult,
                    agentName = agentName,
                    agentRole = agentRole,
                    agentInstructions = agentInstructions,
                    language = lang,
                    speedProfile = speed,
                )
                val cycleDurationMs = System.currentTimeMillis() - planStartMs
                val cycleSec = (cycleDurationMs / 1000L).coerceAtLeast(1L)
                accumulatedThoughtMs += (System.currentTimeMillis() - execStartMs) + (execStartMs - planStartMs)

                cycleSteps[currentCycle - 1] = cycleSteps[currentCycle - 1].copy(
                    state = MissionStepState.DONE,
                    durationSec = cycleSec,
                )

                // Check if user paused while AI was executing
                val latestStatus = runCatching { missionDocRef.get().await().getString("status") }.getOrNull()
                if (latestStatus == MissionStatus.PAUSED.raw) {
                    return Result.success()
                }

                if (currentCycle < totalCycles) {
                    val delayMinutes = if (targetHours <= 1) {
                        5L
                    } else {
                        ((targetHours * 60L) / totalCycles).coerceIn(15L, 90L)
                    }
                    val nextLabel = when (lang) {
                        AppLanguage.FR -> "Cycle $currentCycle/$totalCycles terminé · Prochain cycle dans ${delayMinutes}min"
                        AppLanguage.ES -> "Ciclo $currentCycle/$totalCycles listo · Próximo ciclo en ${delayMinutes}min"
                        AppLanguage.EN -> "Cycle $currentCycle/$totalCycles done · Next cycle in ${delayMinutes}min"
                    }
                    addLog(nextLabel)
                    repo.updateMissionState(
                        projectId = projectId,
                        missionId = missionId,
                        status = MissionStatus.RUNNING,
                        progress = ((currentCycle * 100) / totalCycles).coerceIn(10, 95),
                        currentStep = nextLabel,
                        logs = logBuilder.toString(),
                        result = cycleDeliverable.ifBlank { previousResult },
                        startedAtMs = startedAtMs,
                        thoughtDurationMs = accumulatedThoughtMs,
                        cyclesCompleted = currentCycle,
                        stepsText = encodeMissionSteps(cycleSteps),
                    )
                    val cycleHighlight = cycleDeliverable.ifBlank { previousResult }.trim().take(420)
                    postReport(
                        detailedBody = when (lang) {
                            AppLanguage.FR -> "🔄 **Rapport · Cycle $currentCycle/$totalCycles terminé**\nMission : **$title**\n$nextLabel\n\n**Avancement :**\n$cycleHighlight"
                            AppLanguage.ES -> "🔄 **Informe · Ciclo $currentCycle/$totalCycles listo**\nMisión: **$title**\n$nextLabel\n\n**Avance:**\n$cycleHighlight"
                            AppLanguage.EN -> "🔄 **Report · Cycle $currentCycle/$totalCycles Done**\nMission: **$title**\n$nextLabel\n\n**Progress:**\n$cycleHighlight"
                        },
                        mainSummary = "🔄 **$agentName** · $title : Cycle $currentCycle/$totalCycles (${cycleHighlight.replace("\n", " ").take(160)})",
                    )
                    AgentNotificationHelper.showMissionUpdate(
                        context = applicationContext,
                        title = "$agentName · $title",
                        body = nextLabel,
                        notificationId = missionId.hashCode(),
                    )
                    AgentWorkScheduler.enqueueMission(
                        context = applicationContext,
                        userId = userId,
                        projectId = projectId,
                        missionId = missionId,
                        agentId = agentId,
                        agentName = agentName,
                        agentRole = agentRole,
                        agentInstructions = agentInstructions,
                        title = title,
                        prompt = prompt,
                        languageCode = lang.code,
                        speedProfile = speed,
                        durationMode = durationMode,
                        targetHours = targetHours,
                        totalCycles = totalCycles,
                        initialDelayMinutes = delayMinutes,
                        policy = ExistingWorkPolicy.REPLACE,
                    )
                    Result.success()
                } else {
                    val finishedAtMs = System.currentTimeMillis()
                    val totalElapsed = formatElapsedCompact(finishedAtMs - startedAtMs)
                    val doneMsg = when (lang) {
                        AppLanguage.FR -> "Travail autonome terminé ($totalCycles cycles · $totalElapsed)"
                        AppLanguage.ES -> "Trabajo autónomo completado ($totalCycles ciclos · $totalElapsed)"
                        AppLanguage.EN -> "Autonomous work completed ($totalCycles cycles · $totalElapsed)"
                    }
                    addLog(doneMsg)
                    val finalSynthesis = cycleDeliverable.ifBlank { previousResult.ifBlank { doneMsg } }
                    repo.updateMissionState(
                        projectId = projectId,
                        missionId = missionId,
                        status = MissionStatus.COMPLETED,
                        progress = 100,
                        currentStep = doneMsg,
                        logs = logBuilder.toString(),
                        result = finalSynthesis,
                        startedAtMs = startedAtMs,
                        finishedAtMs = finishedAtMs,
                        thoughtDurationMs = accumulatedThoughtMs,
                        cyclesCompleted = totalCycles,
                        stepsText = encodeMissionSteps(cycleSteps),
                    )
                    if (agentId.isNotBlank()) {
                        repo.updateAgentStatus(
                            projectId = projectId,
                            agentId = agentId,
                            status = AgentStatus.COMPLETED,
                            currentTask = "",
                            incrementCompleted = true,
                        )
                    }
                    postReport(
                        detailedBody = when (lang) {
                            AppLanguage.FR -> "✅ **Rapport final · $doneMsg**\n**$title**\n\n$finalSynthesis"
                            AppLanguage.ES -> "✅ **Informe final · $doneMsg**\n**$title**\n\n$finalSynthesis"
                            AppLanguage.EN -> "✅ **Final Report · $doneMsg**\n**$title**\n\n$finalSynthesis"
                        },
                        mainSummary = "✅ **$agentName** · **$title** ($doneMsg)\n${finalSynthesis.replace("\n", " ").trim().take(260)}",
                    )
                    AgentNotificationHelper.showMissionUpdate(
                        context = applicationContext,
                        title = "$agentName · $title",
                        body = doneMsg,
                        notificationId = missionId.hashCode(),
                    )
                    Result.success()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Background mission failed (attempt $runAttemptCount)", e)
            val errLine = ExternalLlmFallbackClient.sanitizeErrorSummary(e, lang)
            addLog(errLine)
            if (runAttemptCount < 2) {
                repo.updateMissionState(
                    projectId = projectId,
                    missionId = missionId,
                    status = MissionStatus.QUEUED,
                    progress = (((currentCycle - 1) * 100) / totalCycles).coerceIn(10, 90),
                    currentStep = errLine,
                    logs = logBuilder.toString(),
                    startedAtMs = startedAtMs,
                    thoughtDurationMs = accumulatedThoughtMs,
                )
                Result.retry()
            } else {
                val finishedAtMs = System.currentTimeMillis()
                repo.updateMissionState(
                    projectId = projectId,
                    missionId = missionId,
                    status = MissionStatus.FAILED,
                    progress = 0,
                    currentStep = errLine,
                    logs = logBuilder.toString(),
                    startedAtMs = startedAtMs,
                    finishedAtMs = finishedAtMs,
                    thoughtDurationMs = accumulatedThoughtMs,
                )
                if (agentId.isNotBlank()) {
                    repo.updateAgentStatus(
                        projectId = projectId,
                        agentId = agentId,
                        status = AgentStatus.IDLE,
                        currentTask = "",
                    )
                }
                postReport(
                    detailedBody = when (lang) {
                        AppLanguage.FR -> "⚠️ **Rapport · Mission interrompue**\nMission : **$title**\nMotif : $errLine"
                        AppLanguage.ES -> "⚠️ **Informe · Misión interrumpida**\nMisión: **$title**\nMotivo: $errLine"
                        AppLanguage.EN -> "⚠️ **Report · Mission Paused/Failed**\nMission: **$title**\nReason: $errLine"
                    },
                    mainSummary = "⚠️ **$agentName** · $title : $errLine",
                )
                AgentNotificationHelper.showMissionUpdate(
                    context = applicationContext,
                    title = "$agentName · $title",
                    body = errLine,
                    notificationId = missionId.hashCode(),
                )
                Result.failure()
            }
        }
    }

    companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_MISSION_ID = "mission_id"
        const val KEY_AGENT_ID = "agent_id"
        const val KEY_AGENT_NAME = "agent_name"
        const val KEY_AGENT_ROLE = "agent_role"
        const val KEY_AGENT_INSTRUCTIONS = "agent_instructions"
        const val KEY_TITLE = "title"
        const val KEY_PROMPT = "prompt"
        const val KEY_LANGUAGE = "language"
        const val KEY_SPEED = "speed"
        const val KEY_DURATION_MODE = "duration_mode"
        const val KEY_TARGET_HOURS = "target_hours"
        const val KEY_TOTAL_CYCLES = "total_cycles"
    }
}

/**
 * Periodic 15-minute autonomous watch worker: picks up any QUEUED missions
 * in the active project and dispatches them so agents keep working even while closed.
 */
class AgentWatchWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val userId = inputData.getString(AgentMissionWorker.KEY_USER_ID).orEmpty()
        val projectId = inputData.getString(AgentMissionWorker.KEY_PROJECT_ID).orEmpty()
        val langCode = inputData.getString(AgentMissionWorker.KEY_LANGUAGE) ?: "fr"

        if (userId.isBlank() || projectId.isBlank()) return Result.success()
        if (Firebase.auth.currentUser?.uid != userId) return Result.success()

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val queued = db.collection("users").document(userId)
                .collection("projects").document(projectId)
                .collection("missions")
                .whereEqualTo("status", MissionStatus.QUEUED.raw)
                .limit(3)
                .get()
                .await()

            queued.documents.forEach { doc ->
                val missionId = doc.id
                val agentId = doc.getString("agentId").orEmpty()
                val agentName = doc.getString("agentName").orEmpty().ifBlank { "Nexora Nexi" }
                val title = doc.getString("title").orEmpty()
                val prompt = doc.getString("prompt").orEmpty()
                val speed = SpeedProfile.fromRaw(doc.getString("speedProfile"))
                val durationMode = MissionDurationMode.fromRaw(doc.getString("durationMode"))
                val targetHours = (doc.getLong("targetHours")?.toInt() ?: durationMode.defaultHours).coerceIn(0, 24)
                val totalCycles = (doc.getLong("totalCycles")?.toInt() ?: durationMode.defaultCycles).coerceIn(1, 12)
                if (title.isNotBlank() && prompt.isNotBlank()) {
                    var agentRole = "CUSTOM"
                    var agentInstructions = ""
                    if (agentId.isNotBlank()) {
                        runCatching {
                            db.collection("users").document(userId)
                                .collection("projects").document(projectId)
                                .collection("agents").document(agentId)
                                .get()
                                .await()
                        }.getOrNull()?.let { agentDoc ->
                            if (agentDoc.exists()) {
                                agentRole = agentDoc.getString("role").orEmpty().ifBlank { "CUSTOM" }
                                agentInstructions = agentDoc.getString("instructions").orEmpty()
                            }
                        }
                    }
                    AgentWorkScheduler.enqueueMission(
                        context = applicationContext,
                        userId = userId,
                        projectId = projectId,
                        missionId = missionId,
                        agentId = agentId,
                        agentName = agentName,
                        agentRole = agentRole,
                        agentInstructions = agentInstructions,
                        title = title,
                        prompt = prompt,
                        languageCode = langCode,
                        speedProfile = speed,
                        durationMode = durationMode,
                        targetHours = targetHours,
                        totalCycles = totalCycles,
                        policy = ExistingWorkPolicy.KEEP,
                    )
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Autonomous watch check failed", e)
            Result.retry()
        }
    }
}
