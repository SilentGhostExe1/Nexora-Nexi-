package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.data.CodeSnippet
import com.example.data.SnippetLanguage
import com.example.ui.AiStreamState
import com.example.ui.DataState
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.EmptyWorkspaceIllustration
import com.example.ui.components.RichMarkdownContent
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TealElectric

@Composable
fun CodeScreen(
    strings: LocalizedStrings,
    snippetsState: DataState<List<CodeSnippet>>,
    codeAiState: AiStreamState,
    onCreateSnippet: (title: String, lang: SnippetLanguage, code: String, desc: String) -> Unit,
    onUpdateSnippet: (id: String, title: String, lang: SnippetLanguage, code: String, desc: String) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    onRunAiAction: (CodeSnippet, String) -> Unit,
    onClearAiState: () -> Unit,
    onAskDuet: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedLangFilter by remember { mutableStateOf<SnippetLanguage?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingSnippet by remember { mutableStateOf<CodeSnippet?>(null) }
    var inspectingSnippet by remember { mutableStateOf<CodeSnippet?>(null) }

    val allSnippets = (snippetsState as? DataState.Success)?.data.orEmpty()
    val filteredSnippets = remember(allSnippets, selectedLangFilter) {
        if (selectedLangFilter == null) allSnippets
        else allSnippets.filter { it.language.equals(selectedLangFilter?.label, ignoreCase = true) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "lang_filters") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedLangFilter == null,
                        onClick = { selectedLangFilter = null },
                        label = { Text(strings.all) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    SnippetLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLangFilter == lang,
                            onClick = { selectedLangFilter = if (selectedLangFilter == lang) null else lang },
                            label = { Text(lang.label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            when (snippetsState) {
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
                            text = snippetsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                is DataState.Success -> {
                    if (filteredSnippets.isEmpty()) {
                        item(key = "empty") {
                            EmptyWorkspaceIllustration(
                                title = strings.codeEmptyTitle,
                                subtitle = strings.codeEmptySubtitle,
                                actionLabel = strings.addSnippet,
                                onAction = { showCreateSheet = true },
                            )
                        }
                    } else {
                        items(filteredSnippets, key = { it.id }) { snippet ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onClearAiState()
                                        inspectingSnippet = snippet
                                    }
                                    .testTag("snippet_card_${snippet.id}"),
                            ) {
                                CodeBlockCard(
                                    title = snippet.title,
                                    language = snippet.language,
                                    code = snippet.code,
                                    onCopy = {
                                        ShareUtils.copyToClipboard(context, snippet.title, snippet.code)
                                        onShowMessage(strings.copied)
                                    },
                                    onShare = {
                                        ShareUtils.shareText(
                                            context,
                                            snippet.title,
                                            "${snippet.title} (${snippet.language})\n\n${snippet.code}"
                                        )
                                    },
                                    maxLinesVisible = 8,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (snippet.description.isNotBlank()) snippet.description
                                        else strings.linesLabel(snippet.code.lines().size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { editingSnippet = snippet },
                                            modifier = Modifier.testTag("edit_snippet_${snippet.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = stringResource(R.string.cd_edit),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteSnippet(snippet.id) },
                                            modifier = Modifier.testTag("delete_snippet_${snippet.id}"),
                                        ) {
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
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_snippet_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addSnippet)
        }
    }

    if (showCreateSheet || editingSnippet != null) {
        val current = editingSnippet
        SnippetEditorSheet(
            strings = strings,
            existing = current,
            onSave = { title, lang, code, desc ->
                if (current == null) {
                    onCreateSnippet(title, lang, code, desc)
                } else {
                    onUpdateSnippet(current.id, title, lang, code, desc)
                }
                showCreateSheet = false
                editingSnippet = null
            },
            onDismiss = {
                showCreateSheet = false
                editingSnippet = null
            },
        )
    }

    inspectingSnippet?.let { selected ->
        val fresh = allSnippets.firstOrNull { it.id == selected.id } ?: selected
        SnippetInspectorSheet(
            strings = strings,
            snippet = fresh,
            codeAiState = codeAiState,
            onCopy = {
                ShareUtils.copyToClipboard(context, fresh.title, fresh.code)
                onShowMessage(strings.copied)
            },
            onShare = {
                ShareUtils.shareText(
                    context,
                    fresh.title,
                    "${fresh.title} (${fresh.language})\n\n${fresh.code}"
                )
            },
            onRunAction = { action -> onRunAiAction(fresh, action) },
            onAskDuet = {
                inspectingSnippet = null
                onClearAiState()
                onAskDuet("Let's collaborate on `${fresh.title}` (${fresh.language}). Review and suggest next improvements:\n```${fresh.language.lowercase()}\n${fresh.code.take(3000)}\n```")
            },
            onDismiss = {
                inspectingSnippet = null
                onClearAiState()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SnippetInspectorSheet(
    strings: LocalizedStrings,
    snippet: CodeSnippet,
    codeAiState: AiStreamState,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRunAction: (String) -> Unit,
    onAskDuet: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CodeBlockCard(
                title = snippet.title,
                language = snippet.language,
                code = snippet.code,
                onCopy = onCopy,
                onShare = onShare,
                maxLinesVisible = 60,
            )

            // AI Action pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onRunAction("explain") },
                    enabled = codeAiState !is AiStreamState.Thinking,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_explain_code_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.aiExplain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onRunAction("optimize") },
                    enabled = codeAiState !is AiStreamState.Thinking,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_optimize_code_button"),
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.aiOptimize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onRunAction("review") },
                    enabled = codeAiState !is AiStreamState.Thinking,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_review_code_button"),
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.aiReview, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            val displayedReview = when (codeAiState) {
                is AiStreamState.Streaming -> codeAiState.text
                else -> snippet.aiReview
            }

            if (codeAiState is AiStreamState.Thinking) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealElectric)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.thinkingStatus, style = MaterialTheme.typography.bodyMedium)
                }
            } else if (codeAiState is AiStreamState.Error) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = codeAiState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (displayedReview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, IndigoSoft.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = IndigoSoft,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.aiReviewResultTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoSoft,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        val reviewContext = LocalContext.current
                        RichMarkdownContent(
                            markdown = displayedReview,
                            showInlineCodeBlocks = true,
                            onCopyCode = { code ->
                                ShareUtils.copyToClipboard(reviewContext, snippet.title, code)
                            },
                            accentColor = IndigoSoft,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onAskDuet,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ask_duet_from_code_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealElectric, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.askDuetAboutThis)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SnippetEditorSheet(
    strings: LocalizedStrings,
    existing: CodeSnippet?,
    onSave: (title: String, lang: SnippetLanguage, code: String, desc: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var code by remember { mutableStateOf(existing?.code.orEmpty()) }
    var language by remember { mutableStateOf(SnippetLanguage.fromLabel(existing?.language)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) strings.addSnippet else strings.edit,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text(strings.snippetTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("snippet_title_input"),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SnippetLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { language = lang },
                        label = { Text(lang.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.take(30000) },
                label = { Text(strings.snippetCodeLabel) },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                minLines = 6,
                maxLines = 14,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("snippet_code_input"),
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it.take(500) },
                label = { Text(strings.snippetDescLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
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
                    onClick = { onSave(title, language, code, desc) },
                    enabled = title.isNotBlank() && code.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_snippet_button"),
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}
