package dev.septante.ai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.septante.ai.clipboard.ClipboardRetention
import dev.septante.ai.controller.AiController
import dev.septante.ai.editor.CursorCommand
import dev.septante.ai.model.AiTask
import dev.septante.ai.model.AiTone
import dev.septante.ai.model.KeyboardBarPanel
import dev.septante.ai.tools.CaseStyle
import dev.septante.ai.tools.MarkdownStyle

/**
 * Expandable Jetpack Compose Keyboard OS Toolbar positioned directly above the number row & alphabet.
 * Features 7 evenly spaced tools with the AI Assistant (✦) centered as tool #4.
 * Clicking ✦ opens a styled floating AI Assistant window with a prompt input bar and right-aligned Mic.
 */
@Composable
fun SeptanteAiSmartbar(
    controller: AiController,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.uiState.collectAsState()
    var showFloatingAi by remember { mutableStateOf(false) }
    var promptInput by remember { mutableStateOf("") }

    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Styled Floating AI Assistant Window (triggered by center ✦ button)
            AnimatedVisibility(
                visible = showFloatingAi,
                enter = fadeIn() + scaleIn(initialScale = 0.95f),
                exit = fadeOut() + scaleOut(targetScale = 0.95f),
            ) {
                FloatingAiAssistantWindow(
                    promptInput = promptInput,
                    onPromptChange = { promptInput = it },
                    onVoiceClick = onVoiceClick,
                    onSubmitPrompt = {
                        if (promptInput.isNotBlank()) {
                            controller.runTask(AiTask.CUSTOM_PROMPT, customInstruction = promptInput)
                            promptInput = ""
                        }
                    },
                    onQuickTask = { task, tone, lang ->
                        controller.runTask(task = task, tone = tone, targetLanguage = lang)
                    },
                    onClose = { showFloatingAi = false },
                )
            }

            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            state.errorMessage?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val preview = state.previewText
            if (preview != null) {
                PreviewCard(
                    preview = preview,
                    providerLabel = state.activeProvider?.name,
                    latencyMs = state.lastLatencyMs,
                    onAccept = { controller.acceptPreview() },
                    onRetry = { controller.regenerate() },
                    onCancel = { controller.dismiss() },
                )
            }

            // Expandable Multi-Tab Drawer
            AnimatedVisibility(visible = state.isToolbarExpanded && preview == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = state.activePanel == KeyboardBarPanel.AI_ACTIONS,
                            onClick = { controller.switchPanel(KeyboardBarPanel.AI_ACTIONS) },
                            label = { Text("AI") },
                        )
                        FilterChip(
                            selected = state.activePanel == KeyboardBarPanel.NAVIGATION_PAD,
                            onClick = { controller.switchPanel(KeyboardBarPanel.NAVIGATION_PAD) },
                            label = { Text("Nav") },
                        )
                        FilterChip(
                            selected = state.activePanel == KeyboardBarPanel.CLIPBOARD_VAULT,
                            onClick = { controller.switchPanel(KeyboardBarPanel.CLIPBOARD_VAULT) },
                            label = { Text("Clips (${state.clipboardRetention.label})") },
                        )
                        FilterChip(
                            selected = state.activePanel == KeyboardBarPanel.POWER_TOOLS,
                            onClick = { controller.switchPanel(KeyboardBarPanel.POWER_TOOLS) },
                            label = { Text("Tools") },
                        )
                    }

                    when (state.activePanel) {
                        KeyboardBarPanel.AI_ACTIONS -> AiActionsRow(
                            onRun = { task, tone, lang ->
                                controller.runTask(task = task, tone = tone, targetLanguage = lang)
                            },
                        )
                        KeyboardBarPanel.NAVIGATION_PAD -> NavigationPadPanel(
                            isSelectionMode = state.isSelectionMode,
                            onToggleSelection = { controller.toggleSelectionMode() },
                            onCommand = { controller.sendCursorCommand(it) },
                        )
                        KeyboardBarPanel.CLIPBOARD_VAULT -> ClipboardVaultPanel(
                            controller = controller,
                            activeRetention = state.clipboardRetention,
                            selectedIds = state.selectedClipIds,
                        )
                        KeyboardBarPanel.POWER_TOOLS -> PowerToolsPanel(controller = controller)
                    }
                }
            }

            // 7-Icon Toolbar Directly Above Number Line & Alphabet (AI Assistant ✦ in the center)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 1. Expand / Collapse Drawer
                ToolbarIconButton(
                    label = if (state.isToolbarExpanded) "▴" else "▾",
                    onClick = { controller.toggleToolbarExpanded() },
                )
                // 2. Undo
                ToolbarIconButton(
                    label = "↶",
                    enabled = state.canUndo,
                    onClick = { controller.undo() },
                )
                // 3. Redo
                ToolbarIconButton(
                    label = "↷",
                    enabled = state.canRedo,
                    onClick = { controller.redo() },
                )
                // 4. Center Hero: AI Assistant (opens floating prompt window)
                FilledIconButton(
                    onClick = { showFloatingAi = !showFloatingAi },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (showFloatingAi) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Text(
                        text = "✦",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                // 5. Navigation Arrows
                ToolbarIconButton(
                    label = "◀▶",
                    onClick = { controller.switchPanel(KeyboardBarPanel.NAVIGATION_PAD) },
                )
                // 6. Multi-Clip Vault
                ToolbarIconButton(
                    label = "📋",
                    onClick = { controller.switchPanel(KeyboardBarPanel.CLIPBOARD_VAULT) },
                )
                // 7. Incognito / Power Tools
                ToolbarIconButton(
                    label = if (state.isIncognitoMode) "🕶" else "⚡",
                    onClick = { controller.switchPanel(KeyboardBarPanel.POWER_TOOLS) },
                )
            }
        }
    }
}

@Composable
private fun FloatingAiAssistantWindow(
    promptInput: String,
    onPromptChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onSubmitPrompt: () -> Unit,
    onQuickTask: (AiTask, AiTone?, String?) -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 8.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                )
            ),
        ),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "✦ Septante AI",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onClose, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("✕")
                }
            }

            // Quick AI chips inside the floating window
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AssistChip(onClick = { onQuickTask(AiTask.REWRITE, null, null) }, label = { Text("Rewrite") })
                AssistChip(onClick = { onQuickTask(AiTask.FIX_GRAMMAR, null, null) }, label = { Text("Fix") })
                AssistChip(onClick = { onQuickTask(AiTask.TONE_SHIFT, AiTone.PROFESSIONAL, null) }, label = { Text("Pro") })
                AssistChip(onClick = { onQuickTask(AiTask.TONE_SHIFT, AiTone.CONCISE, null) }, label = { Text("Concise") })
                AssistChip(onClick = { onQuickTask(AiTask.TRANSLATE, null, "English") }, label = { Text("Translate") })
            }

            // Prompt input bar with Mic on the right side for voice input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = onPromptChange,
                    placeholder = { Text("Ask Septante or tap mic...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = onVoiceClick,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Text("🎙")
                }
                Button(
                    onClick = onSubmitPrompt,
                    enabled = promptInput.isNotBlank(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Text("↑")
                }
            }
        }
    }
}

@Composable
private fun ToolbarIconButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun PreviewCard(
    preview: String,
    providerLabel: String?,
    latencyMs: Long?,
    onAccept: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onAccept) { Text("Accept") }
                OutlinedButton(onClick = onRetry) { Text("Retry") }
                TextButton(onClick = onCancel) { Text("Cancel") }
                Spacer(modifier = Modifier.weight(1f))
                providerLabel?.let {
                    val ms = latencyMs?.let { l -> " · ${l}ms" }.orEmpty()
                    Text(text = "$it$ms", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AiActionsRow(
    onRun: (AiTask, AiTone?, String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AssistChip(onClick = { onRun(AiTask.REWRITE, null, null) }, label = { Text("Rewrite") })
        AssistChip(onClick = { onRun(AiTask.FIX_GRAMMAR, null, null) }, label = { Text("Fix") })
        AssistChip(onClick = { onRun(AiTask.TONE_SHIFT, AiTone.PROFESSIONAL, null) }, label = { Text("Pro") })
        AssistChip(onClick = { onRun(AiTask.TONE_SHIFT, AiTone.CASUAL, null) }, label = { Text("Casual") })
        AssistChip(onClick = { onRun(AiTask.TONE_SHIFT, AiTone.CONCISE, null) }, label = { Text("Concise") })
        AssistChip(onClick = { onRun(AiTask.TONE_SHIFT, AiTone.FRIENDLY, null) }, label = { Text("Friendly") })
        AssistChip(onClick = { onRun(AiTask.TRANSLATE, null, "English") }, label = { Text("Translate") })
        AssistChip(onClick = { onRun(AiTask.SMART_REPLY, null, null) }, label = { Text("Reply") })
        AssistChip(onClick = { onRun(AiTask.AUTOCOMPLETE, null, null) }, label = { Text("Complete") })
    }
}

@Composable
private fun NavigationPadPanel(
    isSelectionMode: Boolean,
    onToggleSelection: () -> Unit,
    onCommand: (CursorCommand) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilledTonalButton(onClick = { onCommand(CursorCommand.LEFT) }) { Text("◀") }
            FilledTonalButton(onClick = { onCommand(CursorCommand.UP) }) { Text("▲") }
            FilledTonalButton(onClick = { onCommand(CursorCommand.DOWN) }) { Text("▼") }
            FilledTonalButton(onClick = { onCommand(CursorCommand.RIGHT) }) { Text("▶") }
            OutlinedButton(onClick = { onCommand(CursorCommand.WORD_LEFT) }) { Text("Word ◀") }
            OutlinedButton(onClick = { onCommand(CursorCommand.WORD_RIGHT) }) { Text("Word ▶") }
            OutlinedButton(onClick = { onCommand(CursorCommand.LINE_START) }) { Text("⇤ Line") }
            OutlinedButton(onClick = { onCommand(CursorCommand.LINE_END) }) { Text("Line ⇥") }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = isSelectionMode,
                onClick = onToggleSelection,
                label = { Text("Select") },
            )
            AssistChip(onClick = { onCommand(CursorCommand.SELECT_WORD) }, label = { Text("Word") })
            AssistChip(onClick = { onCommand(CursorCommand.SELECT_ALL) }, label = { Text("All") })
            AssistChip(onClick = { onCommand(CursorCommand.CUT) }, label = { Text("Cut") })
            AssistChip(onClick = { onCommand(CursorCommand.COPY) }, label = { Text("Copy") })
            AssistChip(onClick = { onCommand(CursorCommand.PASTE) }, label = { Text("Paste") })
            AssistChip(onClick = { onCommand(CursorCommand.DELETE_WORD_BACKWARD) }, label = { Text("⌫ Word") })
        }
    }
}

@Composable
private fun ClipboardVaultPanel(
    controller: AiController,
    activeRetention: ClipboardRetention,
    selectedIds: Set<String>,
) {
    val entries = controller.clipboardVault.list()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("TTL:", style = MaterialTheme.typography.labelSmall)
            ClipboardRetention.entries.forEach { retention ->
                FilterChip(
                    selected = activeRetention == retention,
                    onClick = { controller.setClipboardRetention(retention) },
                    label = { Text(retention.label) },
                )
            }
            if (selectedIds.isNotEmpty()) {
                Button(onClick = { controller.pasteSelectedClips() }) {
                    Text("Paste (${selectedIds.size})")
                }
                OutlinedButton(onClick = { controller.aiSummarizeSelectedClips() }) {
                    Text("AI Merge")
                }
            }
        }

        if (entries.isEmpty()) {
            Text(
                text = "Multi-clip vault is empty (auto-expires after ${activeRetention.label}).",
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entries.take(10).forEach { entry ->
                    val isSelected = entry.id in selectedIds
                    val prefix = buildString {
                        if (entry.isPinned) append("📌 ")
                        if (isSelected) append("✓ ")
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { controller.toggleClipSelection(entry.id) },
                        label = {
                            Text(
                                text = "$prefix${entry.text}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerToolsPanel(controller: AiController) {
    val metrics = controller.getLiveMetrics()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssistChip(onClick = { controller.runMathEval() }, label = { Text("Math =") })
            AssistChip(onClick = { controller.runRedactPii() }, label = { Text("Redact PII") })
            AssistChip(onClick = { controller.runBullets(checklist = false) }, label = { Text("• Bullets") })
            AssistChip(onClick = { controller.runBullets(checklist = true) }, label = { Text("☑ Tasks") })
            CaseStyle.entries.forEach { style ->
                AssistChip(
                    onClick = { controller.runCaseTransform(style) },
                    label = { Text(style.label) },
                )
            }
            MarkdownStyle.entries.forEach { md ->
                AssistChip(
                    onClick = { controller.runMarkdownFormat(md) },
                    label = { Text(md.label) },
                )
            }
        }
        Text(
            text = "${metrics.words} words · ${metrics.chars} chars · ${metrics.smsSegments} SMS",
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
