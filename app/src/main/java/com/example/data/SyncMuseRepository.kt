package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SyncMuseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun projectsCol(uid: String) = userDoc(uid).collection("projects")
    private fun tasksCol(uid: String, projectId: String) =
        projectsCol(uid).document(projectId).collection("tasks")
    private fun snippetsCol(uid: String, projectId: String) =
        projectsCol(uid).document(projectId).collection("snippets")
    private fun messagesCol(uid: String, projectId: String) =
        projectsCol(uid).document(projectId).collection("messages")
    private fun meetingsCol(uid: String, projectId: String) =
        projectsCol(uid).document(projectId).collection("meetings")
    private fun agentsCol(uid: String, projectId: String) =
        projectsCol(uid).document(projectId).collection("agents")
    private fun missionsCol(uid: String, projectId: String) =
        projectsCol(uid).document(projectId).collection("missions")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operationType, path)
        }
        throw error
    }

    private fun sanitizeRoomCode(raw: String): String {
        val cleaned = raw.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64)
        return if (cleaned.length >= 4) cleaned else generateRoomCode()
    }

    fun generateRoomCode(): String {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        return "NX-$suffix"
    }

    // --- USER PROFILE ---
    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureOrUpdateProfile(
        displayName: String,
        language: String,
        themeMode: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val safeName = displayName.trim().ifBlank { "Nexora Nexi User" }.take(100)
            val safeLang = if (language in listOf("fr", "es", "en")) language else "fr"
            val safeTheme = if (themeMode in listOf("dark", "light")) themeMode else "dark"

            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "language" to safeLang,
                        "themeMode" to safeTheme,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "language" to safeLang,
                        "themeMode" to safeTheme,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(language: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeLang = if (language in listOf("fr", "es", "en")) language else "fr"
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val name = auth.currentUser?.displayName?.take(100)?.ifBlank { "Nexora Nexi User" } ?: "Nexora Nexi User"
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to name,
                        "language" to safeLang,
                        "themeMode" to "dark",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "language" to safeLang,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateThemeMode(themeMode: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeTheme = if (themeMode in listOf("dark", "light")) themeMode else "dark"
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val name = auth.currentUser?.displayName?.take(100)?.ifBlank { "Nexora Nexi User" } ?: "Nexora Nexi User"
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to name,
                        "language" to "fr",
                        "themeMode" to safeTheme,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "themeMode" to safeTheme,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PROJECTS ---
    fun observeProjects(userId: String): Flow<List<Project>> = flow {
        val path = "users/$userId/projects"
        emitAll(
            projectsCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createProject(
        name: String,
        description: String,
        accent: ProjectAccent,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Project name cannot be empty." }
            val ref = projectsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "description" to description.trim().take(400),
                    "accentKey" to accent.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank())
            val ref = projectsCol(uid).document(projectId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TASKS ---
    fun observeTasks(userId: String, projectId: String): Flow<List<ProjectTask>> = flow {
        val path = "users/$userId/projects/$projectId/tasks"
        emitAll(
            tasksCol(userId, projectId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProjectTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createTask(
        projectId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        assignee: String,
        status: TaskStatus = TaskStatus.TODO,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty." }
            val ref = tasksCol(uid, projectId).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "status" to status.raw,
                    "priority" to priority.raw,
                    "assignee" to assignee.trim().take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        projectId: String,
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        assignee: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty." }
            val ref = tasksCol(uid, projectId).document(taskId)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "status" to status.raw,
                    "priority" to priority.raw,
                    "assignee" to assignee.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(
        projectId: String,
        taskId: String,
        status: TaskStatus,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = tasksCol(uid, projectId).document(taskId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(projectId: String, taskId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = tasksCol(uid, projectId).document(taskId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CODE SNIPPETS ---
    fun observeSnippets(userId: String, projectId: String): Flow<List<CodeSnippet>> = flow {
        val path = "users/$userId/projects/$projectId/snippets"
        emitAll(
            snippetsCol(userId, projectId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CodeSnippet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createSnippet(
        projectId: String,
        title: String,
        language: SnippetLanguage,
        code: String,
        description: String,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/snippets"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanCode = code.take(30000)
            require(cleanTitle.isNotEmpty() && cleanCode.isNotBlank()) { "Snippet title and code cannot be empty." }
            val ref = snippetsCol(uid, projectId).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "title" to cleanTitle,
                    "language" to language.label,
                    "code" to cleanCode,
                    "description" to description.trim().take(500),
                    "aiReview" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSnippet(
        projectId: String,
        snippetId: String,
        title: String,
        language: SnippetLanguage,
        code: String,
        description: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanCode = code.take(30000)
            require(cleanTitle.isNotEmpty() && cleanCode.isNotBlank())
            val ref = snippetsCol(uid, projectId).document(snippetId)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to cleanTitle,
                    "language" to language.label,
                    "code" to cleanCode,
                    "description" to description.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSnippetAiReview(
        projectId: String,
        snippetId: String,
        aiReview: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            val ref = snippetsCol(uid, projectId).document(snippetId)
            path = ref.path
            ref.update(
                mapOf(
                    "aiReview" to aiReview.trim().take(8000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSnippet(projectId: String, snippetId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            val ref = snippetsCol(uid, projectId).document(snippetId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CHAT MESSAGES ---
    fun observeMessages(userId: String, projectId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/projects/$projectId/messages"
        emitAll(
            messagesCol(userId, projectId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addChatMessage(
        projectId: String,
        role: String,
        content: String,
        channelId: String = CHAT_CHANNEL_MAIN,
        senderAgentId: String = "",
        senderAgentName: String = "Nexora Nexi",
        senderAccentKey: String = "cyan",
        suggestedCode: ExtractedCodeBlock? = null,
        durationMs: Long = 0L,
        thoughtDurationMs: Long = 0L,
        traceSteps: String = "",
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/messages"
        return try {
            val uid = requireUserId()
            val cleanRole = if (role == "model") "model" else "user"
            val cleanContent = content.trim().take(16000)
            require(cleanContent.isNotEmpty())
            val safeChannelId = channelId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(140).ifBlank { CHAT_CHANNEL_MAIN }
            val safeAgentName = senderAgentName.trim().take(80).ifBlank { "Nexora Nexi" }
            val safeAccentKey = AgentAccentKey.fromKey(senderAccentKey).key
            val ref = messagesCol(uid, projectId).document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId,
                "role" to cleanRole,
                "content" to cleanContent,
                "channelId" to safeChannelId,
                "senderAgentId" to senderAgentId.trim().take(128),
                "senderAgentName" to safeAgentName,
                "senderAccentKey" to safeAccentKey,
                "suggestedCodeTitle" to suggestedCode?.title?.trim()?.take(120)?.ifBlank { null },
                "suggestedCodeLang" to suggestedCode?.language?.trim()?.take(40)?.ifBlank { null },
                "suggestedCode" to suggestedCode?.code?.take(20000)?.ifBlank { null },
                "durationMs" to durationMs.coerceAtLeast(0L),
                "thoughtDurationMs" to thoughtDurationMs.coerceAtLeast(0L),
                "traceSteps" to traceSteps.take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(
        projectId: String,
        channelId: String? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/messages"
        return try {
            val uid = requireUserId()
            val col = messagesCol(uid, projectId)
            path = col.path
            val docs = col.get().await().documents.filter { doc ->
                if (channelId.isNullOrBlank()) {
                    true
                } else {
                    val docChannel = doc.getString("channelId")?.ifBlank { CHAT_CHANNEL_MAIN } ?: CHAT_CHANNEL_MAIN
                    docChannel == channelId
                }
            }
            if (docs.isNotEmpty()) {
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- MEETINGS ---
    fun observeMeetings(userId: String, projectId: String): Flow<List<MeetingSession>> = flow {
        val path = "users/$userId/projects/$projectId/meetings"
        emitAll(
            meetingsCol(userId, projectId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MeetingSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createMeeting(
        projectId: String,
        title: String,
        customRoomCode: String? = null,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/meetings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Meeting title cannot be empty." }
            val code = customRoomCode?.let { sanitizeRoomCode(it) } ?: generateRoomCode()
            val ref = meetingsCol(uid, projectId).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "title" to cleanTitle,
                    "roomCode" to code,
                    "notes" to "",
                    "aiSummary" to "",
                    "status" to MeetingStatus.ACTIVE.raw,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMeetingNotes(
        projectId: String,
        meetingId: String,
        notes: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/meetings/$meetingId"
        return try {
            val uid = requireUserId()
            val ref = meetingsCol(uid, projectId).document(meetingId)
            path = ref.path
            ref.update(
                mapOf(
                    "notes" to notes.take(16000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMeetingSummary(
        projectId: String,
        meetingId: String,
        summary: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/meetings/$meetingId"
        return try {
            val uid = requireUserId()
            val ref = meetingsCol(uid, projectId).document(meetingId)
            path = ref.path
            ref.update(
                mapOf(
                    "aiSummary" to summary.trim().take(8000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endMeeting(
        projectId: String,
        meetingId: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/meetings/$meetingId"
        return try {
            val uid = requireUserId()
            val ref = meetingsCol(uid, projectId).document(meetingId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to MeetingStatus.ENDED.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeeting(projectId: String, meetingId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/meetings/$meetingId"
        return try {
            val uid = requireUserId()
            val ref = meetingsCol(uid, projectId).document(meetingId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SUB-AGENTS ---
    fun observeAgents(userId: String, projectId: String): Flow<List<SubAgent>> = flow {
        val path = "users/$userId/projects/$projectId/agents"
        emitAll(
            agentsCol(userId, projectId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubAgent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createAgent(
        projectId: String,
        name: String,
        role: AgentRole,
        roleTitle: String,
        instructions: String,
        accent: AgentAccentKey,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/agents"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            val cleanRoleTitle = roleTitle.trim().ifBlank { role.raw }.take(80)
            require(cleanName.isNotEmpty()) { "Agent name cannot be empty." }
            val ref = agentsCol(uid, projectId).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "name" to cleanName,
                    "role" to role.raw,
                    "roleTitle" to cleanRoleTitle,
                    "instructions" to instructions.trim().take(2000),
                    "accentKey" to accent.key,
                    "status" to AgentStatus.IDLE.raw,
                    "currentTask" to "",
                    "completedCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAgent(
        projectId: String,
        agentId: String,
        name: String,
        role: AgentRole,
        roleTitle: String,
        instructions: String,
        accent: AgentAccentKey,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/agents/$agentId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            val cleanRoleTitle = roleTitle.trim().ifBlank { role.raw }.take(80)
            require(cleanName.isNotEmpty())
            val ref = agentsCol(uid, projectId).document(agentId)
            path = ref.path
            ref.update(
                mapOf(
                    "name" to cleanName,
                    "role" to role.raw,
                    "roleTitle" to cleanRoleTitle,
                    "instructions" to instructions.trim().take(2000),
                    "accentKey" to accent.key,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAgentStatus(
        projectId: String,
        agentId: String,
        status: AgentStatus,
        currentTask: String = "",
        incrementCompleted: Boolean = false,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/agents/$agentId"
        return try {
            val uid = requireUserId()
            val ref = agentsCol(uid, projectId).document(agentId)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "status" to status.raw,
                "currentTask" to currentTask.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (incrementCompleted) {
                updates["completedCount"] = FieldValue.increment(1)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAgent(projectId: String, agentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/agents/$agentId"
        return try {
            val uid = requireUserId()
            val ref = agentsCol(uid, projectId).document(agentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- AUTONOMOUS MISSIONS ---
    fun observeMissions(userId: String, projectId: String): Flow<List<AgentMission>> = flow {
        val path = "users/$userId/projects/$projectId/missions"
        emitAll(
            missionsCol(userId, projectId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AgentMission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createMission(
        projectId: String,
        agentId: String,
        agentName: String,
        title: String,
        prompt: String,
        runInBackground: Boolean,
        speedProfile: SpeedProfile,
        initialLog: String,
        durationMode: MissionDurationMode = MissionDurationMode.STANDARD,
        targetHours: Int = durationMode.defaultHours,
        totalCycles: Int = durationMode.defaultCycles,
        stepsText: String = "",
        startedAtMs: Long = System.currentTimeMillis(),
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/missions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanPrompt = prompt.trim().take(4000)
            require(cleanTitle.isNotEmpty() && cleanPrompt.isNotEmpty())
            val safeCycles = totalCycles.coerceIn(1, 12)
            val safeHours = targetHours.coerceIn(0, 24)
            val ref = missionsCol(uid, projectId).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "agentId" to agentId.trim().take(128),
                    "agentName" to agentName.trim().ifBlank { "Nexora Nexi" }.take(80),
                    "title" to cleanTitle,
                    "prompt" to cleanPrompt,
                    "status" to MissionStatus.QUEUED.raw,
                    "progress" to 0,
                    "currentStep" to initialLog.take(240),
                    "logs" to initialLog.take(16000),
                    "result" to "",
                    "runInBackground" to runInBackground,
                    "speedProfile" to speedProfile.raw,
                    "durationMode" to durationMode.raw,
                    "targetHours" to safeHours,
                    "startedAtMs" to startedAtMs.coerceAtLeast(0L),
                    "finishedAtMs" to 0L,
                    "thoughtDurationMs" to 0L,
                    "cyclesCompleted" to 0,
                    "totalCycles" to safeCycles,
                    "stepsText" to stepsText.take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMissionState(
        projectId: String,
        missionId: String,
        status: MissionStatus,
        progress: Int,
        currentStep: String,
        logs: String,
        result: String? = null,
        startedAtMs: Long? = null,
        finishedAtMs: Long? = null,
        thoughtDurationMs: Long? = null,
        cyclesCompleted: Int? = null,
        stepsText: String? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/missions/$missionId"
        return try {
            val uid = requireUserId()
            val ref = missionsCol(uid, projectId).document(missionId)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "status" to status.raw,
                "progress" to progress.coerceIn(0, 100),
                "currentStep" to currentStep.trim().take(240),
                "logs" to logs.take(16000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (result != null) {
                updates["result"] = result.take(16000)
            }
            if (startedAtMs != null) {
                updates["startedAtMs"] = startedAtMs.coerceAtLeast(0L)
            }
            if (finishedAtMs != null) {
                updates["finishedAtMs"] = finishedAtMs.coerceAtLeast(0L)
            }
            if (thoughtDurationMs != null) {
                updates["thoughtDurationMs"] = thoughtDurationMs.coerceAtLeast(0L)
            }
            if (cyclesCompleted != null) {
                updates["cyclesCompleted"] = cyclesCompleted.coerceAtLeast(0)
            }
            if (stepsText != null) {
                updates["stepsText"] = stepsText.take(4000)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMission(projectId: String, missionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/missions/$missionId"
        return try {
            val uid = requireUserId()
            val ref = missionsCol(uid, projectId).document(missionId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Fetches a concise live digest of sub-agents, missions, and latest messages
     * across OTHER workspaces so every agent and chat stays synchronized globally.
     */
    suspend fun fetchCrossSpaceContextSnapshot(
        userId: String,
        activeProjectId: String,
        projects: List<Project>,
    ): String {
        val otherProjects = projects.filter { it.id != activeProjectId }.take(6)
        if (otherProjects.isEmpty()) return ""
        return buildString {
            otherProjects.forEach { proj ->
                val agentsSnap = runCatching {
                    agentsCol(userId, proj.id).limit(8).get().await()
                }.getOrNull()
                val missionsSnap = runCatching {
                    missionsCol(userId, proj.id).limit(5).get().await()
                }.getOrNull()
                val msgsSnap = runCatching {
                    messagesCol(userId, proj.id)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(4)
                        .get()
                        .await()
                }.getOrNull()

                val agents = agentsSnap?.toObjects(SubAgent::class.java).orEmpty()
                val missions = missionsSnap?.toObjects(AgentMission::class.java).orEmpty()
                val msgs = msgsSnap?.toObjects(ChatMessage::class.java).orEmpty().asReversed()

                if (agents.isEmpty() && missions.isEmpty() && msgs.isEmpty()) return@forEach

                appendLine("Workspace « ${proj.name} »:")
                if (agents.isNotEmpty()) {
                    appendLine(
                        "  Agents: " + agents.joinToString(", ") { a ->
                            val taskNote = a.currentTask.takeIf { it.isNotBlank() }?.let { " -> $it" }.orEmpty()
                            "${a.name} [${a.roleTitle}, ${a.status}$taskNote]"
                        }
                    )
                }
                if (missions.isNotEmpty()) {
                    missions.take(4).forEach { m ->
                        val step = m.currentStep.take(90)
                        appendLine("  Mission [${m.status} ${m.progress}%] ${m.agentName}: ${m.title}${if (step.isNotBlank()) " · $step" else ""}")
                    }
                }
                if (msgs.isNotEmpty()) {
                    msgs.takeLast(3).forEach { msg ->
                        val ch = msg.channelId.ifBlank { CHAT_CHANNEL_MAIN }
                        val who = if (msg.role == "user") "User" else msg.senderAgentName.ifBlank { "Nexora Nexi" }
                        val preview = msg.content.replace("\n", " ").trim().take(120)
                        if (preview.isNotBlank()) {
                            appendLine("  Chat ($ch) $who: $preview")
                        }
                    }
                }
            }
        }.trim().take(2400)
    }

    /**
     * Permanently deletes all Firestore documents owned by [userId] (all project subcollections,
     * project docs, and the user profile doc) so Play Store in-app deletion fully clears cloud data.
     */
    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { "Cannot delete another user's data." }
            val projectsSnap = projectsCol(uid).get().await()
            val subNames = listOf("tasks", "snippets", "messages", "meetings", "agents", "missions")
            for (projectDoc in projectsSnap.documents) {
                val pRef = projectDoc.reference
                for (sub in subNames) {
                    var hasMore = true
                    while (hasMore) {
                        val snap = pRef.collection(sub).limit(200).get().await()
                        if (snap.isEmpty) {
                            hasMore = false
                        } else {
                            val batch = db.batch()
                            snap.documents.forEach { batch.delete(it.reference) }
                            batch.commit().await()
                            if (snap.size() < 200) hasMore = false
                        }
                    }
                }
                path = pRef.path
                pRef.delete().await()
            }
            path = userDoc(uid).path
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
