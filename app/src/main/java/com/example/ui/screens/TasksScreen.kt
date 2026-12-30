package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalizedStrings
import com.example.data.ProjectTask
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.DataState
import com.example.ui.components.EmptyWorkspaceIllustration
import com.example.ui.components.priorityColor
import com.example.ui.components.statusColor
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.TealElectric

@Composable
fun TasksScreen(
    strings: LocalizedStrings,
    tasksState: DataState<List<ProjectTask>>,
    isGeneratingTasks: Boolean,
    onCreateTask: (title: String, desc: String, priority: TaskPriority, assignee: String) -> Unit,
    onUpdateTask: (id: String, title: String, desc: String, status: TaskStatus, priority: TaskPriority, assignee: String) -> Unit,
    onCycleStatus: (ProjectTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onGenerateWithAi: (String) -> Unit,
    onAskDuet: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterStatus by remember { mutableStateOf<TaskStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<ProjectTask?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    val allTasks = (tasksState as? DataState.Success)?.data.orEmpty()
    val doneCount = allTasks.count { it.status == TaskStatus.DONE.raw }
    val rawProgress = if (allTasks.isNotEmpty()) doneCount.toFloat() / allTasks.size else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(),
        label = "task_progress",
    )

    val filteredTasks = remember(allTasks, filterStatus, searchQuery) {
        allTasks.filter { task ->
            val matchesStatus = filterStatus == null || task.status == filterStatus?.raw
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.description.lowercase().contains(q) ||
                task.assignee.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Progress & AI Plan header card
            item(key = "header") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = strings.tasksTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${strings.progressLabel}: $doneCount / ${allTasks.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { showAiDialog = true },
                                enabled = !isGeneratingTasks,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, IndigoSoft.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_generate_tasks_button"),
                            ) {
                                if (isGeneratingTasks) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = IndigoSoft,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = IndigoSoft,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(strings.generateTasksAi, color = IndigoSoft)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            val clamped = animatedProgress.coerceIn(0f, 1f)
                            if (clamped > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(clamped)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                listOf(TealElectric, IndigoSoft)
                                            )
                                        ),
                                )
                            }
                        }
                    }
                }
            }

            // Search + filter chips
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.search) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasks_search_input"),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text(strings.all) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        TaskStatus.entries.forEach { st ->
                            FilterChip(
                                selected = filterStatus == st,
                                onClick = { filterStatus = if (filterStatus == st) null else st },
                                label = { Text(statusLabel(st, strings)) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_status_${st.raw.lowercase()}"),
                            )
                        }
                    }
                }
            }

            when (tasksState) {
                is DataState.Loading -> item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is DataState.Error -> item(key = "error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = tasksState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                is DataState.Success -> {
                    if (filteredTasks.isEmpty()) {
                        item(key = "empty") {
                            EmptyWorkspaceIllustration(
                                title = strings.tasksEmptyTitle,
                                subtitle = strings.tasksEmptySubtitle,
                                actionLabel = strings.addTask,
                                onAction = { showCreateSheet = true },
                            )
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                strings = strings,
                                onCycleStatus = { onCycleStatus(task) },
                                onClick = { editingTask = task },
                                onAskDuet = {
                                    onAskDuet("Help me plan and execute this task: \"${task.title}\" (${task.priority}). ${task.description}")
                                },
                                onDelete = { onDeleteTask(task.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_task_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addTask)
        }
    }

    if (showCreateSheet || editingTask != null) {
        val current = editingTask
        TaskEditorSheet(
            strings = strings,
            existing = current,
            onSave = { title, desc, status, priority, assignee ->
                if (current == null) {
                    onCreateTask(title, desc, priority, assignee)
                } else {
                    onUpdateTask(current.id, title, desc, status, priority, assignee)
                }
                showCreateSheet = false
                editingTask = null
            },
            onDismiss = {
                showCreateSheet = false
                editingTask = null
            },
        )
    }

    if (showAiDialog) {
        var goal by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAiDialog = false },
            title = { Text(strings.generateTasksTitle) },
            text = {
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it.take(400) },
                    placeholder = { Text(strings.generateTasksHint) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_goal_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (goal.isNotBlank()) {
                            onGenerateWithAi(goal)
                            showAiDialog = false
                        }
                    },
                    enabled = goal.isNotBlank(),
                    modifier = Modifier.testTag("confirm_ai_tasks_button"),
                ) {
                    Text(strings.generateNow)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}

@Composable
private fun TaskCard(
    task: ProjectTask,
    strings: LocalizedStrings,
    onCycleStatus: () -> Unit,
    onClick: () -> Unit,
    onAskDuet: () -> Unit,
    onDelete: () -> Unit,
) {
    val status = TaskStatus.fromRaw(task.status)
    val priority = TaskPriority.fromRaw(task.priority)
    val sColor = statusColor(status)
    val pColor = priorityColor(priority)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("task_card_${task.id}"),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IconButton(
                onClick = onCycleStatus,
                modifier = Modifier.testTag("task_toggle_${task.id}"),
            ) {
                Icon(
                    imageVector = when (status) {
                        TaskStatus.DONE -> Icons.Rounded.CheckCircle
                        TaskStatus.IN_PROGRESS -> Icons.Rounded.Schedule
                        TaskStatus.TODO -> Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = statusLabel(status, strings),
                    tint = sColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp, end = 4.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (status == TaskStatus.DONE) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (status == TaskStatus.DONE) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pColor.copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(pColor)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = priorityLabel(priority, strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = pColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = sColor.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = statusLabel(status, strings),
                            style = MaterialTheme.typography.labelSmall,
                            color = sColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (task.assignee.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = task.assignee,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onAskDuet,
                modifier = Modifier.testTag("task_ask_duet_${task.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = strings.askDuetAboutThis,
                    tint = IndigoSoft,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("task_delete_${task.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    strings: LocalizedStrings,
    existing: ProjectTask?,
    onSave: (title: String, desc: String, status: TaskStatus, priority: TaskPriority, assignee: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var assignee by remember { mutableStateOf(existing?.assignee.orEmpty()) }
    var status by remember { mutableStateOf(TaskStatus.fromRaw(existing?.status)) }
    var priority by remember { mutableStateOf(TaskPriority.fromRaw(existing?.priority)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) strings.addTask else strings.edit,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text(strings.taskTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it.take(1000) },
                label = { Text(strings.taskDescLabel) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = assignee,
                onValueChange = { assignee = it.take(60) },
                label = { Text(strings.taskAssigneeLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(priorityLabel(p, strings)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            if (existing != null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TaskStatus.entries.forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(statusLabel(s, strings)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = { onSave(title, desc, status, priority, assignee) },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_task_button"),
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}

private fun statusLabel(status: TaskStatus, strings: LocalizedStrings): String = when (status) {
    TaskStatus.TODO -> strings.statusTodo
    TaskStatus.IN_PROGRESS -> strings.statusInProgress
    TaskStatus.DONE -> strings.statusDone
}

private fun priorityLabel(priority: TaskPriority, strings: LocalizedStrings): String = when (priority) {
    TaskPriority.LOW -> strings.priorityLow
    TaskPriority.MEDIUM -> strings.priorityMedium
    TaskPriority.HIGH -> strings.priorityHigh
    TaskPriority.URGENT -> strings.priorityUrgent
}
