package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.AiStreamState
import com.example.data.ai.AiToolKind
import com.example.model.Chapter
import com.example.model.EditorFontChoice
import com.example.model.EditorPreferences
import com.example.model.EditorThemeMode
import com.example.model.Novel
import com.example.model.countWords
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssalSlate
import com.example.ui.theme.BorderMidnight
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.ManuscriptSerifFont
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MonoFont
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrchidMist
import com.example.ui.theme.ParchmentPaper
import com.example.ui.theme.ParchmentSurface
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.UiSansFont
import com.example.ui.theme.WarmParchment
import com.example.ui.viewmodel.PomodoroState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManuscriptEditorScreen(
    novel: Novel?,
    chaptersInNovel: List<Chapter>,
    activeChapter: Chapter?,
    preferences: EditorPreferences,
    saveStatus: String,
    pomodoro: PomodoroState,
    aiState: AiStreamState,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onSwitchChapter: (String) -> Unit,
    onInitChapterSession: (Chapter) -> Unit,
    onRecordUndo: (String) -> Unit,
    onUndo: (String) -> String?,
    onRedo: () -> String?,
    onLiveDraftChange: (String, String, String) -> Unit = { _, _, _ -> },
    onAutosave: (Chapter, String, String) -> Unit,
    onUpdatePreferences: ((EditorPreferences) -> EditorPreferences) -> Unit,
    onToggleAmbientSound: (Boolean) -> Unit,
    onStartPomodoro: (Int, Int) -> Unit,
    onStopPomodoro: (Chapter?) -> Unit,
    onRunAi: (AiToolKind, String, Novel?, Chapter?, String?) -> Unit,
    onResetAi: () -> Unit,
    onNotify: (String) -> Unit
) {
    if (activeChapter == null) {
        Column(
            modifier = Modifier.fillMaxSize().background(ObsidianVoid).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No chapter selected.", color = WarmParchment)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Return") }
        }
        return
    }

    var titleText by remember(activeChapter.id) { mutableStateOf(activeChapter.title) }
    var bodyValue by remember(activeChapter.id) { mutableStateOf(TextFieldValue(activeChapter.content)) }
    var focusMode by remember { mutableStateOf(preferences.focusModeDefault) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showAiAssistant by remember { mutableStateOf(false) }

    val latestTitle by rememberUpdatedState(titleText)
    val latestBody by rememberUpdatedState(bodyValue.text)
    val latestChapter by rememberUpdatedState(activeChapter)

    LaunchedEffect(activeChapter.id) {
        onInitChapterSession(activeChapter)
    }

    // Immediate real-time draft sync + debounced persistent auto-save
    LaunchedEffect(titleText, bodyValue.text, activeChapter.id) {
        onLiveDraftChange(activeChapter.id, titleText, bodyValue.text)
        if (titleText != activeChapter.title || bodyValue.text != activeChapter.content) {
            delay((preferences.autosaveIntervalSeconds * 1000L).coerceIn(1200L, 15000L))
            onRecordUndo(bodyValue.text)
            onAutosave(activeChapter, titleText, bodyValue.text)
        }
    }

    DisposableEffect(activeChapter.id) {
        onDispose {
            if (latestTitle != latestChapter.title || latestBody != latestChapter.content) {
                onAutosave(latestChapter, latestTitle, latestBody)
            }
        }
    }

    val isParchment = preferences.editorTheme == EditorThemeMode.PARCHMENT_LIGHT
    val canvasBg = if (isParchment) ParchmentPaper else ObsidianVoid
    val chromeBg = if (isParchment) ParchmentSurface else MidnightNavy
    val inkColor = if (isParchment) InkCharcoal else WarmParchment
    val subInk = if (isParchment) InkCharcoal.copy(alpha = 0.65f) else SoftSilver

    val fontFamily = when (preferences.fontChoice) {
        EditorFontChoice.LORA_SERIF -> ManuscriptSerifFont
        EditorFontChoice.PLAYFAIR_SERIF -> DisplaySerifFont
        EditorFontChoice.SANS_CLEAN -> UiSansFont
        EditorFontChoice.MONO_TYPEWRITER -> MonoFont
    }

    val currentWordCount = remember(bodyValue.text) { countWords(bodyValue.text) }
    val currentIdx = chaptersInNovel.indexOfFirst { it.id == activeChapter.id }
    val prevChap = chaptersInNovel.getOrNull(currentIdx - 1)
    val nextChap = chaptersInNovel.getOrNull(currentIdx + 1)

    fun applyWrapMarkup(prefix: String, suffix: String = prefix) {
        val text = bodyValue.text
        val sel = bodyValue.selection
        val start = minOf(sel.start, sel.end)
        val end = maxOf(sel.start, sel.end)
        val selected = text.substring(start, end)
        val inserted = "$prefix$selected$suffix"
        val nextText = text.replaceRange(start, end, inserted)
        onRecordUndo(nextText)
        val cursor = if (selected.isEmpty()) start + prefix.length else start + inserted.length
        bodyValue = TextFieldValue(nextText, TextRange(cursor))
    }

    fun applyLinePrefix(prefix: String) {
        val text = bodyValue.text
        val cursor = bodyValue.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val nextText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        onRecordUndo(nextText)
        bodyValue = TextFieldValue(nextText, TextRange(cursor + prefix.length))
    }

    val selectedPassage = remember(bodyValue) {
        val s = minOf(bodyValue.selection.start, bodyValue.selection.end)
        val e = maxOf(bodyValue.selection.start, bodyValue.selection.end)
        if (e > s) bodyValue.text.substring(s, e) else ""
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val showSideAiPane = maxWidth >= 840.dp && showAiAssistant

        Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Top Bar (hidden in full focus mode except quick exit)
                if (!focusMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(chromeBg)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = {
                                    onAutosave(activeChapter, titleText, bodyValue.text)
                                    onBack()
                                },
                                modifier = Modifier.testTag("editor_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Save and exit editor", tint = inkColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    novel?.title ?: "Manuscript",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "$currentWordCount words · $saveStatus",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGlow,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onUndo(bodyValue.text)?.let { prev -> bodyValue = TextFieldValue(prev, TextRange(prev.length)) }
                                },
                                enabled = canUndo
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (canUndo) inkColor else subInk.copy(alpha = 0.35f))
                            }
                            IconButton(
                                onClick = {
                                    onRedo()?.let { next -> bodyValue = TextFieldValue(next, TextRange(next.length)) }
                                },
                                enabled = canRedo
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (canRedo) inkColor else subInk.copy(alpha = 0.35f))
                            }
                            IconButton(onClick = { showFindReplace = !showFindReplace }) {
                                Icon(Icons.Rounded.FindReplace, contentDescription = "Find and Replace", tint = inkColor)
                            }
                            IconButton(onClick = { showTypographySheet = true }, modifier = Modifier.testTag("editor_style_button")) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Typography and Writing Tools", tint = inkColor)
                            }
                            IconButton(
                                onClick = { showAiAssistant = !showAiAssistant },
                                modifier = Modifier.testTag("editor_ai_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Writing Assistant", tint = RoyalSapphire)
                            }
                            IconButton(onClick = { focusMode = true }, modifier = Modifier.testTag("editor_focus_toggle")) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "Enter Focus Mode", tint = inkColor)
                            }
                        }
                    }

                    // Chapter switcher & Pomodoro bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(chromeBg.copy(alpha = 0.85f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    prevChap?.let {
                                        onAutosave(activeChapter, titleText, bodyValue.text)
                                        onSwitchChapter(it.id)
                                    }
                                },
                                enabled = prevChap != null,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.NavigateBefore, contentDescription = "Previous chapter", tint = inkColor)
                            }
                            Text(
                                "Ch ${currentIdx + 1}/${chaptersInNovel.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subInk
                            )
                            IconButton(
                                onClick = {
                                    nextChap?.let {
                                        onAutosave(activeChapter, titleText, bodyValue.text)
                                        onSwitchChapter(it.id)
                                    }
                                },
                                enabled = nextChap != null,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.NavigateNext, contentDescription = "Next chapter", tint = inkColor)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (pomodoro.running) {
                                val mins = pomodoro.remainingSeconds / 60
                                val secs = pomodoro.remainingSeconds % 60
                                StatusPill(String.format("%02d:%02d · +%dw", mins, secs, pomodoro.sessionWordsWritten))
                                IconButton(onClick = { onStopPomodoro(activeChapter) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop session timer", tint = CrimsonEmber)
                                }
                            } else {
                                TextButton(onClick = { onStartPomodoro(25, currentWordCount) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("25m Sprint", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            IconButton(
                                onClick = { onToggleAmbientSound(!preferences.ambientSoundEnabled) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = "Toggle Ambient Sound",
                                    tint = if (preferences.ambientSoundEnabled) RoyalGlow else subInk
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$currentWordCount words", style = MaterialTheme.typography.labelSmall, color = subInk)
                        IconButton(onClick = { focusMode = false }) {
                            Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit Focus Mode", tint = inkColor)
                        }
                    }
                }

                // Find & Replace Panel
                AnimatedVisibility(visible = showFindReplace && !focusMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AbyssalSlate)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                label = { Text("Find") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = replaceQuery,
                                onValueChange = { replaceQuery = it },
                                label = { Text("Replace") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val matchCount = if (findQuery.isBlank()) 0 else Regex.escape(findQuery).toRegex(RegexOption.IGNORE_CASE).findAll(bodyValue.text).count()
                            Text("$matchCount matches", style = MaterialTheme.typography.labelMedium, color = SoftSilver, modifier = Modifier.align(Alignment.CenterVertically))
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(
                                onClick = {
                                    if (findQuery.isNotBlank()) {
                                        val updated = bodyValue.text.replaceFirst(findQuery, replaceQuery, ignoreCase = true)
                                        onRecordUndo(updated)
                                        bodyValue = TextFieldValue(updated, TextRange(updated.length))
                                    }
                                },
                                enabled = findQuery.isNotBlank()
                            ) { Text("Replace 1") }
                            Button(
                                onClick = {
                                    if (findQuery.isNotBlank()) {
                                        val updated = bodyValue.text.replace(findQuery, replaceQuery, ignoreCase = true)
                                        onRecordUndo(updated)
                                        bodyValue = TextFieldValue(updated, TextRange(updated.length))
                                    }
                                },
                                enabled = findQuery.isNotBlank()
                            ) { Text("Replace All") }
                        }
                    }
                }

                // Spacious Writing Canvas
                val scrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(preferences.pageWidthFraction.coerceIn(0.65f, 1.0f))
                            .widthIn(max = 760.dp)
                            .padding(
                                horizontal = 22.dp,
                                vertical = if (preferences.typewriterMode) 110.dp else 20.dp
                            )
                    ) {
                        BasicTextField(
                            value = titleText,
                            onValueChange = { titleText = it },
                            textStyle = TextStyle(
                                fontFamily = DisplaySerifFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = (preferences.fontSizeSp + 7f).sp,
                                color = inkColor
                            ),
                            cursorBrush = SolidColor(RoyalSapphire),
                            modifier = Modifier.fillMaxWidth().testTag("editor_chapter_title")
                        )
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = BorderMidnight.copy(alpha = 0.45f))
                        Spacer(Modifier.height(16.dp))

                        BasicTextField(
                            value = bodyValue,
                            onValueChange = { bodyValue = it },
                            textStyle = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = preferences.fontSizeSp.sp,
                                lineHeight = (preferences.fontSizeSp * preferences.lineSpacingMultiplier).sp,
                                color = inkColor
                            ),
                            cursorBrush = SolidColor(RoyalSapphire),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .height(maxOf(420.dp, 520.dp))
                                .testTag("editor_manuscript_body"),
                            decorationBox = { innerTextField ->
                                if (bodyValue.text.isEmpty()) {
                                    Text(
                                        "Begin your scene in midnight ink...",
                                        style = TextStyle(
                                            fontFamily = fontFamily,
                                            fontSize = preferences.fontSizeSp.sp,
                                            color = subInk.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }

                // Compact Formatting Toolbar docked cleanly above keyboard
                if (!focusMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(chromeBg)
                            .border(BorderStroke(0.5.dp, BorderMidnight.copy(alpha = 0.6f)))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = { applyWrapMarkup("**") }) {
                            Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = inkColor)
                        }
                        IconButton(onClick = { applyWrapMarkup("*") }) {
                            Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = inkColor)
                        }
                        IconButton(onClick = { applyWrapMarkup("<u>", "</u>") }) {
                            Icon(Icons.Rounded.FormatUnderlined, contentDescription = "Underline", tint = inkColor)
                        }
                        TextButton(onClick = { applyLinePrefix("# ") }) { Text("H1", color = inkColor) }
                        TextButton(onClick = { applyLinePrefix("## ") }) { Text("H2", color = inkColor) }
                        IconButton(onClick = { applyLinePrefix("> ") }) {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = "Blockquote", tint = inkColor)
                        }
                        IconButton(onClick = { applyLinePrefix("- ") }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Bullet list", tint = inkColor)
                        }
                        TextButton(onClick = { applyWrapMarkup("\n\n* * *\n\n", "") }) {
                            Text("Scene Break", color = RoyalGlow, style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { applyWrapMarkup("    ", "") }) {
                            Text("Indent", color = subInk, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (showSideAiPane) {
                Surface(
                    color = AbyssalSlate,
                    border = BorderStroke(1.dp, BorderMidnight),
                    modifier = Modifier.width(340.dp).fillMaxHeight()
                ) {
                    AiAssistantContent(
                        novel = novel,
                        chapter = activeChapter.copy(title = titleText, content = bodyValue.text),
                        selectedPassage = selectedPassage,
                        aiState = aiState,
                        onRunAi = onRunAi,
                        onInsertBelow = { text ->
                            val updated = if (bodyValue.text.isBlank()) text else "${bodyValue.text}\n\n$text"
                            onRecordUndo(updated)
                            bodyValue = TextFieldValue(updated, TextRange(updated.length))
                            onNotify("Inserted AI suggestion into manuscript.")
                        },
                        onReplaceSelection = { text ->
                            val s = minOf(bodyValue.selection.start, bodyValue.selection.end)
                            val e = maxOf(bodyValue.selection.start, bodyValue.selection.end)
                            if (e > s) {
                                val updated = bodyValue.text.replaceRange(s, e, text)
                                onRecordUndo(updated)
                                bodyValue = TextFieldValue(updated, TextRange(s + text.length))
                                onNotify("Replaced selected passage.")
                            }
                        },
                        onClose = { onResetAi(); showAiAssistant = false }
                    )
                }
            }
        }

        if (showAiAssistant && !showSideAiPane) {
            ModalBottomSheet(
                onDismissRequest = { onResetAi(); showAiAssistant = false },
                containerColor = AbyssalSlate
            ) {
                AiAssistantContent(
                    novel = novel,
                    chapter = activeChapter.copy(title = titleText, content = bodyValue.text),
                    selectedPassage = selectedPassage,
                    aiState = aiState,
                    onRunAi = onRunAi,
                    onInsertBelow = { text ->
                        val updated = if (bodyValue.text.isBlank()) text else "${bodyValue.text}\n\n$text"
                        onRecordUndo(updated)
                        bodyValue = TextFieldValue(updated, TextRange(updated.length))
                        onNotify("Inserted AI suggestion into manuscript.")
                    },
                    onReplaceSelection = { text ->
                        val s = minOf(bodyValue.selection.start, bodyValue.selection.end)
                        val e = maxOf(bodyValue.selection.start, bodyValue.selection.end)
                        if (e > s) {
                            val updated = bodyValue.text.replaceRange(s, e, text)
                            onRecordUndo(updated)
                            bodyValue = TextFieldValue(updated, TextRange(s + text.length))
                            onNotify("Replaced selected passage.")
                        }
                    },
                    onClose = { onResetAi(); showAiAssistant = false }
                )
            }
        }
    }

    if (showTypographySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTypographySheet = false },
            containerColor = AbyssalSlate
        ) {
            EditorTypographySheet(
                preferences = preferences,
                onUpdate = onUpdatePreferences,
                onStartTimer = { mins ->
                    onStartPomodoro(mins, currentWordCount)
                    showTypographySheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAssistantContent(
    novel: Novel?,
    chapter: Chapter,
    selectedPassage: String,
    aiState: AiStreamState,
    onRunAi: (AiToolKind, String, Novel?, Chapter?, String?) -> Unit,
    onInsertBelow: (String) -> Unit,
    onReplaceSelection: (String) -> Unit,
    onClose: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedTool by remember { mutableStateOf(AiToolKind.BRAINSTORM_PLOT) }
    var customPrompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RoyalGlow)
                Spacer(Modifier.width(8.dp))
                Text("AI Writing Studio", style = MaterialTheme.typography.titleLarge, color = WarmParchment)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close AI panel", tint = SoftSilver)
            }
        }

        if (selectedPassage.isNotBlank()) {
            StatusPill("Using selected passage (${countWords(selectedPassage)} words)")
        } else {
            Text(
                "Uses '${novel?.title ?: "Novel"}' canon characters, worldbuilding, and current chapter context.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftSilver
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiToolKind.entries.forEach { tool ->
                FilterChip(
                    selected = selectedTool == tool,
                    onClick = { selectedTool = tool },
                    label = { Text(tool.label, maxLines = 1) }
                )
            }
        }

        OutlinedTextField(
            value = customPrompt,
            onValueChange = { customPrompt = it },
            label = { Text("Specific instruction (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
        )

        Button(
            onClick = {
                onRunAi(selectedTool, customPrompt, novel, chapter, selectedPassage.ifBlank { null })
            },
            enabled = aiState !is AiStreamState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_generate_button")
        ) {
            if (aiState is AiStreamState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = WarmParchment, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Consulting Studio AI...")
            } else {
                Text("Generate: ${selectedTool.label}")
            }
        }

        val generatedText = when (aiState) {
            is AiStreamState.Streaming -> aiState.text
            is AiStreamState.Success -> aiState.text
            else -> ""
        }

        if (aiState is AiStreamState.Error) {
            Text(aiState.message, color = CrimsonEmber, style = MaterialTheme.typography.bodySmall)
        }

        if (generatedText.isNotBlank()) {
            Surface(
                color = MidnightNavy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderMidnight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = generatedText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmParchment,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(generatedText)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                Button(
                    onClick = { onInsertBelow(generatedText) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Insert Below")
                }
            }
            if (selectedPassage.isNotBlank()) {
                OutlinedButton(
                    onClick = { onReplaceSelection(generatedText) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Replace Selected Passage")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorTypographySheet(
    preferences: EditorPreferences,
    onUpdate: ((EditorPreferences) -> EditorPreferences) -> Unit,
    onStartTimer: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Manuscript Canvas & Typography", style = MaterialTheme.typography.titleLarge, color = WarmParchment)

        Text("Font Family", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditorFontChoice.entries.forEach { font ->
                FilterChip(
                    selected = preferences.fontChoice == font,
                    onClick = { onUpdate { it.copy(fontChoice = font) } },
                    label = { Text(font.label) }
                )
            }
        }

        Text("Editor Surface", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditorThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = preferences.editorTheme == mode,
                    onClick = { onUpdate { it.copy(editorTheme = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }

        Text("Font Size: ${preferences.fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        Slider(
            value = preferences.fontSizeSp,
            onValueChange = { v -> onUpdate { it.copy(fontSizeSp = v) } },
            valueRange = 13f..24f
        )

        Text("Line Spacing: ${String.format("%.2f", preferences.lineSpacingMultiplier)}x", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        Slider(
            value = preferences.lineSpacingMultiplier,
            onValueChange = { v -> onUpdate { it.copy(lineSpacingMultiplier = v) } },
            valueRange = 1.25f..2.2f
        )

        Text("Page Width: ${(preferences.pageWidthFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        Slider(
            value = preferences.pageWidthFraction,
            onValueChange = { v -> onUpdate { it.copy(pageWidthFraction = v) } },
            valueRange = 0.7f..1.0f
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Typewriter Centered Padding", color = WarmParchment)
            Switch(
                checked = preferences.typewriterMode,
                onCheckedChange = { checked -> onUpdate { it.copy(typewriterMode = checked) } }
            )
        }

        Text("Start Writing Sprint", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 25, 45).forEach { mins ->
                OutlinedButton(onClick = { onStartTimer(mins) }) {
                    Text("${mins}m")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
