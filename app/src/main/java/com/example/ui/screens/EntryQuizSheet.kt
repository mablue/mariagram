package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.privacy.EntranceQuiz
import com.example.privacy.EntryQuizEngine
import com.example.privacy.EntryQuizStore
import com.example.privacy.QuizAttemptResult
import com.example.privacy.QuizQuestion
import com.example.privacy.QuizQuestionType
import com.example.privacy.QuizResponse
import com.example.privacy.QuizTargetScope
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.delay

/**
 * Timed Entrance Quiz builder & live attempt sheet for Conferences, Tags, and Groups.
 * Supports single choice, multi-select, and short text answers (Persian/Arabic normalized),
 * countdown timer with auto-submit, cooldown tracking, and shareable JSON export/import.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryQuizSheet(
    appLanguage: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tg = LocalTelegramColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var quizzes by remember { mutableStateOf(EntryQuizStore.loadAll(context)) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Builder, 1 = Attempt
    var attemptQuiz by remember { mutableStateOf<EntranceQuiz?>(null) }

    // Builder draft fields
    var draftTitle by remember { mutableStateOf("") }
    var draftScope by remember { mutableStateOf(QuizTargetScope.TAG) }
    var draftTargetId by remember { mutableStateOf("") }
    var draftTimeSec by remember { mutableStateOf("60") }
    var draftPassPct by remember { mutableStateOf("70") }
    var draftCooldownSec by remember { mutableStateOf("30") }
    var draftQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }

    // Question builder fields
    var qType by remember { mutableStateOf(QuizQuestionType.SINGLE_CHOICE) }
    var qPrompt by remember { mutableStateOf("") }
    var qOptionsRaw by remember { mutableStateOf("") }
    var qCorrectRaw by remember { mutableStateOf("1") }
    var qTextAnswersRaw by remember { mutableStateOf("") }
    var importJsonRaw by remember { mutableStateOf("") }

    val savedMsg = stringResource(R.string.quiz_saved)
    val copiedMsg = stringResource(R.string.quiz_json_copied)
    val importedMsg = stringResource(R.string.quiz_imported)
    val invalidJsonMsg = stringResource(R.string.quiz_import_invalid)

    fun persist(next: List<EntranceQuiz>) {
        quizzes = next
        EntryQuizStore.saveAll(context, next)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tg.cardBg
    ) {
        ProvideLocalizedContent(appLanguage = appLanguage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("entry_quiz_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFB8C00)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Quiz,
                            contentDescription = stringResource(R.string.quiz_title),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.quiz_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.quiz_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                }

                // Tab Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text(stringResource(R.string.quiz_tab_builder)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quiz_tab_builder")
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = {
                            if (attemptQuiz == null) attemptQuiz = quizzes.firstOrNull()
                            activeTab = 1
                        },
                        label = { Text(stringResource(R.string.quiz_tab_attempt)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quiz_tab_attempt")
                    )
                }

                if (activeTab == 0) {
                    // Existing quizzes list
                    if (quizzes.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.quiz_saved_list_header),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tg.accent
                        )
                        quizzes.forEach { quiz ->
                            Surface(
                                color = tg.groupedBg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (quiz.enabled) TgOnlineGreen else TgRoseError)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = quiz.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tg.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.quiz_meta_fmt,
                                                stringResource(scopeLabelRes(quiz.scope)),
                                                LocaleHelper.ltrIsolate("${quiz.timeLimitSec}s"),
                                                LocaleHelper.ltrIsolate("${quiz.passingScorePct}%"),
                                                LocaleHelper.ltrIsolate(quiz.questions.size.toString())
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tg.textSecondary
                                        )
                                    }
                                    Switch(
                                        checked = quiz.enabled,
                                        onCheckedChange = { enabled ->
                                            persist(quizzes.map { if (it.id == quiz.id) it.copy(enabled = enabled) else it })
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            attemptQuiz = quiz
                                            activeTab = 1
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(R.string.quiz_start_attempt),
                                            tint = TgOnlineGreen
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(quiz.toJsonString()))
                                            onNotify(copiedMsg)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = stringResource(R.string.quiz_copy_json),
                                            tint = tg.accent
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            persist(quizzes.filterNot { it.id == quiz.id })
                                            if (attemptQuiz?.id == quiz.id) attemptQuiz = null
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = TgRoseError
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = tg.divider)

                    // Create new quiz card
                    Surface(
                        color = tg.groupedBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.quiz_create_header),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = { draftTitle = it },
                                label = { Text(stringResource(R.string.quiz_title_label)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_title_input")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuizTargetScope.entries.forEach { scope ->
                                    FilterChip(
                                        selected = draftScope == scope,
                                        onClick = { draftScope = scope },
                                        label = { Text(stringResource(scopeLabelRes(scope))) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draftTargetId,
                                onValueChange = { draftTargetId = it },
                                label = { Text(stringResource(R.string.quiz_target_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = draftTimeSec,
                                    onValueChange = { draftTimeSec = it.filter(Char::isDigit).take(4) },
                                    label = { Text(stringResource(R.string.quiz_time_sec_label)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draftPassPct,
                                    onValueChange = { draftPassPct = it.filter(Char::isDigit).take(3) },
                                    label = { Text(stringResource(R.string.quiz_pass_pct_label)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draftCooldownSec,
                                    onValueChange = { draftCooldownSec = it.filter(Char::isDigit).take(4) },
                                    label = { Text(stringResource(R.string.quiz_cooldown_sec_label)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(color = tg.divider)
                            Text(
                                text = stringResource(R.string.quiz_add_question_header),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tg.accent
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuizQuestionType.entries.forEach { t ->
                                    FilterChip(
                                        selected = qType == t,
                                        onClick = { qType = t },
                                        label = { Text(stringResource(questionTypeLabelRes(t))) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = qPrompt,
                                onValueChange = { qPrompt = it },
                                label = { Text(stringResource(R.string.quiz_question_prompt_label)) },
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_question_prompt_input")
                            )
                            if (qType == QuizQuestionType.TEXT_SHORT) {
                                OutlinedTextField(
                                    value = qTextAnswersRaw,
                                    onValueChange = { qTextAnswersRaw = it },
                                    label = { Text(stringResource(R.string.quiz_text_answers_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                OutlinedTextField(
                                    value = qOptionsRaw,
                                    onValueChange = { qOptionsRaw = it },
                                    label = { Text(stringResource(R.string.quiz_options_label)) },
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = qCorrectRaw,
                                    onValueChange = { qCorrectRaw = it },
                                    label = { Text(stringResource(R.string.quiz_correct_indices_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val cleanPrompt = qPrompt.trim()
                                    if (cleanPrompt.isEmpty()) return@OutlinedButton
                                    val newQ = if (qType == QuizQuestionType.TEXT_SHORT) {
                                        val answers = qTextAnswersRaw.split(",", "،", ";")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                        if (answers.isEmpty()) return@OutlinedButton
                                        QuizQuestion(
                                            type = QuizQuestionType.TEXT_SHORT,
                                            prompt = cleanPrompt,
                                            acceptedTextAnswers = answers
                                        )
                                    } else {
                                        val opts = qOptionsRaw.lines()
                                            .flatMap { it.split(";") }
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                        if (opts.size < 2) return@OutlinedButton
                                        val correct = qCorrectRaw.split(",", "،", " ")
                                            .mapNotNull { it.trim().toIntOrNull()?.minus(1) }
                                            .filter { it in opts.indices }
                                            .toSet()
                                            .ifEmpty { setOf(0) }
                                        QuizQuestion(
                                            type = qType,
                                            prompt = cleanPrompt,
                                            options = opts,
                                            correctIndices = if (qType == QuizQuestionType.SINGLE_CHOICE) setOf(correct.first()) else correct
                                        )
                                    }
                                    draftQuestions = draftQuestions + newQ
                                    qPrompt = ""
                                    qOptionsRaw = ""
                                    qTextAnswersRaw = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_add_question_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.quiz_add_question_btn))
                            }

                            if (draftQuestions.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.quiz_draft_questions_count_fmt,
                                        LocaleHelper.ltrIsolate(draftQuestions.size.toString())
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TgOnlineGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                draftQuestions.forEachIndexed { idx, q ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${q.prompt}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tg.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { draftQuestions = draftQuestions.filterNot { it.id == q.id } }) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = TgRoseError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                enabled = draftTitle.isNotBlank() && draftQuestions.isNotEmpty(),
                                onClick = {
                                    val quiz = EntranceQuiz(
                                        title = draftTitle.trim(),
                                        scope = draftScope,
                                        targetId = draftTargetId.trim(),
                                        timeLimitSec = (draftTimeSec.toIntOrNull() ?: 60).coerceIn(15, 1800),
                                        passingScorePct = (draftPassPct.toIntOrNull() ?: 70).coerceIn(1, 100),
                                        cooldownSec = (draftCooldownSec.toIntOrNull() ?: 30).coerceIn(0, 3600),
                                        questions = draftQuestions,
                                        enabled = true
                                    )
                                    persist(listOf(quiz) + quizzes)
                                    draftTitle = ""
                                    draftTargetId = ""
                                    draftQuestions = emptyList()
                                    onNotify(savedMsg)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB8C00)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_save_button")
                            ) {
                                Text(stringResource(R.string.quiz_save_btn), color = Color.White)
                            }
                        }
                    }

                    // JSON Import
                    Surface(
                        color = tg.groupedBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = importJsonRaw,
                                onValueChange = { importJsonRaw = it },
                                label = { Text(stringResource(R.string.quiz_import_label)) },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextButton(
                                onClick = {
                                    val parsed = EntranceQuiz.fromJsonString(importJsonRaw)
                                    if (parsed != null) {
                                        persist(listOf(parsed) + quizzes)
                                        importJsonRaw = ""
                                        onNotify(importedMsg)
                                    } else {
                                        onNotify(invalidJsonMsg)
                                    }
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(stringResource(R.string.quiz_import_btn))
                            }
                        }
                    }
                } else {
                    // Tab 1: Live Timed Attempt Runner
                    val quiz = attemptQuiz
                    if (quiz == null) {
                        Surface(
                            color = tg.groupedBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.quiz_no_quizzes_yet),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        LiveQuizAttemptCard(
                            quiz = quiz,
                            allQuizzes = quizzes,
                            onPickQuiz = { attemptQuiz = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveQuizAttemptCard(
    quiz: EntranceQuiz,
    allQuizzes: List<EntranceQuiz>,
    onPickQuiz: (EntranceQuiz) -> Unit
) {
    val tg = LocalTelegramColors.current
    var started by remember(quiz.id) { mutableStateOf(false) }
    var remainingSec by remember(quiz.id) { mutableIntStateOf(quiz.timeLimitSec) }
    var result by remember(quiz.id) { mutableStateOf<QuizAttemptResult?>(null) }
    val responses = remember(quiz.id) { mutableStateMapOf<String, QuizResponse>() }

    LaunchedEffect(quiz.id, started, result) {
        if (!started || result != null) return@LaunchedEffect
        while (remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (result == null) {
            result = EntryQuizEngine.evaluateAttempt(quiz, responses.toMap(), timedOut = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (allQuizzes.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allQuizzes.forEach { item ->
                    FilterChip(
                        selected = item.id == quiz.id,
                        onClick = { onPickQuiz(item) },
                        label = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        Surface(
            color = tg.groupedBg,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = Color(0xFFFB8C00))
                    Text(
                        text = quiz.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tg.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = LocaleHelper.ltrIsolate("${remainingSec}s"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (remainingSec <= 10) TgRoseError else tg.accent
                    )
                }

                LinearProgressIndicator(
                    progress = { (remainingSec.toFloat() / quiz.timeLimitSec.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    color = if (remainingSec <= 10) TgRoseError else Color(0xFFFB8C00),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                val res = result
                when {
                    res != null -> {
                        val color = if (res.passed) TgOnlineGreen else TgRoseError
                        Surface(
                            color = color.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (res.passed) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                        contentDescription = null,
                                        tint = color
                                    )
                                    Text(
                                        text = stringResource(
                                            when {
                                                res.passed -> R.string.quiz_result_passed
                                                res.timedOut -> R.string.quiz_result_timeout
                                                else -> R.string.quiz_result_failed
                                            }
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        R.string.quiz_score_fmt,
                                        LocaleHelper.ltrIsolate("${res.correctCount}/${res.totalQuestions}"),
                                        LocaleHelper.ltrIsolate("${res.scorePct}%")
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tg.textPrimary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                responses.clear()
                                remainingSec = quiz.timeLimitSec
                                result = null
                                started = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.quiz_retry_btn))
                        }
                    }

                    !started -> {
                        Text(
                            text = stringResource(
                                R.string.quiz_meta_fmt,
                                stringResource(scopeLabelRes(quiz.scope)),
                                LocaleHelper.ltrIsolate("${quiz.timeLimitSec}s"),
                                LocaleHelper.ltrIsolate("${quiz.passingScorePct}%"),
                                LocaleHelper.ltrIsolate(quiz.questions.size.toString())
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                        Button(
                            onClick = {
                                responses.clear()
                                remainingSec = quiz.timeLimitSec
                                result = null
                                started = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TgOnlineGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_start_attempt_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.quiz_start_attempt), color = Color.White)
                        }
                    }

                    else -> {
                        quiz.questions.forEachIndexed { idx, q ->
                            val current = responses[q.id] ?: QuizResponse()
                            Surface(
                                color = tg.cardBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${q.prompt}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tg.textPrimary
                                    )
                                    when (q.type) {
                                        QuizQuestionType.SINGLE_CHOICE -> {
                                            q.options.forEachIndexed { optIdx, opt ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            responses[q.id] = current.copy(selectedIndices = setOf(optIdx))
                                                        }
                                                        .padding(horizontal = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = optIdx in current.selectedIndices,
                                                        onClick = {
                                                            responses[q.id] = current.copy(selectedIndices = setOf(optIdx))
                                                        }
                                                    )
                                                    Text(opt, style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary)
                                                }
                                            }
                                        }
                                        QuizQuestionType.MULTI_SELECT -> {
                                            q.options.forEachIndexed { optIdx, opt ->
                                                val checked = optIdx in current.selectedIndices
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            val next = if (checked) current.selectedIndices - optIdx else current.selectedIndices + optIdx
                                                            responses[q.id] = current.copy(selectedIndices = next)
                                                        }
                                                        .padding(horizontal = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { isChecked ->
                                                            val next = if (isChecked) current.selectedIndices + optIdx else current.selectedIndices - optIdx
                                                            responses[q.id] = current.copy(selectedIndices = next)
                                                        }
                                                    )
                                                    Text(opt, style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary)
                                                }
                                            }
                                        }
                                        QuizQuestionType.TEXT_SHORT -> {
                                            OutlinedTextField(
                                                value = current.textAnswer,
                                                onValueChange = { responses[q.id] = current.copy(textAnswer = it) },
                                                label = { Text(stringResource(R.string.quiz_answer_hint)) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                result = EntryQuizEngine.evaluateAttempt(quiz, responses.toMap(), timedOut = false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tg.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_submit_attempt_button")
                        ) {
                            Text(stringResource(R.string.quiz_submit_btn), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

private fun scopeLabelRes(scope: QuizTargetScope): Int = when (scope) {
    QuizTargetScope.CONFERENCE -> R.string.quiz_scope_conference
    QuizTargetScope.TAG -> R.string.quiz_scope_tag
    QuizTargetScope.GROUP -> R.string.quiz_scope_group
}

private fun questionTypeLabelRes(type: QuizQuestionType): Int = when (type) {
    QuizQuestionType.SINGLE_CHOICE -> R.string.quiz_type_single
    QuizQuestionType.MULTI_SELECT -> R.string.quiz_type_multi
    QuizQuestionType.TEXT_SHORT -> R.string.quiz_type_text
}
