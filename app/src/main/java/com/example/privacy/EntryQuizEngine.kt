package com.example.privacy

import android.content.Context
import com.example.core.NativeCoreBridge
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class QuizTargetScope { CONFERENCE, TAG, GROUP }

enum class QuizQuestionType { SINGLE_CHOICE, MULTI_SELECT, TEXT_SHORT }

data class QuizQuestion(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: QuizQuestionType = QuizQuestionType.SINGLE_CHOICE,
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctIndices: Set<Int> = emptySet(),
    val acceptedTextAnswers: List<String> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("prompt", prompt)
        put("options", JSONArray(options))
        put("correct", JSONArray(correctIndices.sorted()))
        put("textAnswers", JSONArray(acceptedTextAnswers))
    }

    companion object {
        fun fromJson(obj: JSONObject?): QuizQuestion? {
            if (obj == null) return null
            val prompt = obj.optString("prompt").trim()
            if (prompt.isEmpty()) return null
            val type = runCatching {
                QuizQuestionType.valueOf(obj.optString("type", QuizQuestionType.SINGLE_CHOICE.name))
            }.getOrDefault(QuizQuestionType.SINGLE_CHOICE)
            val opts = mutableListOf<String>()
            obj.optJSONArray("options")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(opts::add)
                }
            }
            val correct = linkedSetOf<Int>()
            obj.optJSONArray("correct")?.let { arr ->
                for (i in 0 until arr.length()) correct.add(arr.optInt(i, -1))
            }
            val textAns = mutableListOf<String>()
            obj.optJSONArray("textAnswers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(textAns::add)
                }
            }
            return QuizQuestion(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                type = type,
                prompt = prompt,
                options = opts,
                correctIndices = correct.filter { it >= 0 }.toSet(),
                acceptedTextAnswers = textAns
            )
        }
    }
}

data class EntranceQuiz(
    val id: String = UUID.randomUUID().toString().take(10),
    val title: String,
    val scope: QuizTargetScope = QuizTargetScope.TAG,
    val targetId: String = "",
    val timeLimitSec: Int = 60,
    val passingScorePct: Int = 70,
    val cooldownSec: Int = 30,
    val questions: List<QuizQuestion> = emptyList(),
    val enabled: Boolean = true
) {
    fun toJsonString(): String = JSONObject().apply {
        put("type", "mariagram_entry_quiz")
        put("v", 1)
        put("id", id)
        put("title", title)
        put("scope", scope.name)
        put("targetId", targetId)
        put("timeLimitSec", timeLimitSec.coerceIn(10, 1800))
        put("passingScorePct", passingScorePct.coerceIn(1, 100))
        put("cooldownSec", cooldownSec.coerceIn(0, 3600))
        put("enabled", enabled)
        put("questions", JSONArray().apply { questions.forEach { put(it.toJson()) } })
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): EntranceQuiz? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val qList = mutableListOf<QuizQuestion>()
                obj.optJSONArray("questions")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        QuizQuestion.fromJson(arr.optJSONObject(i))?.let(qList::add)
                    }
                }
                val title = obj.optString("title").trim()
                if (title.isEmpty()) return@runCatching null
                EntranceQuiz(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString().take(10) },
                    title = title,
                    scope = runCatching {
                        QuizTargetScope.valueOf(obj.optString("scope", QuizTargetScope.TAG.name))
                    }.getOrDefault(QuizTargetScope.TAG),
                    targetId = obj.optString("targetId").trim(),
                    timeLimitSec = obj.optInt("timeLimitSec", 60).coerceIn(10, 1800),
                    passingScorePct = obj.optInt("passingScorePct", 70).coerceIn(1, 100),
                    cooldownSec = obj.optInt("cooldownSec", 30).coerceIn(0, 3600),
                    questions = qList,
                    enabled = obj.optBoolean("enabled", true)
                )
            }.getOrNull()
        }
    }
}

data class QuizResponse(
    val selectedIndices: Set<Int> = emptySet(),
    val textAnswer: String = ""
)

data class QuizAttemptResult(
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePct: Int,
    val passed: Boolean,
    val timedOut: Boolean,
    val retryAvailableAtMs: Long
)

/**
 * Timed entrance quiz engine for conferences, tags, and groups.
 * Supports single choice, multi-select, and short text answers with Persian/Arabic normalization.
 */
object EntryQuizEngine {
    fun evaluateAttempt(
        quiz: EntranceQuiz,
        responses: Map<String, QuizResponse>,
        timedOut: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): QuizAttemptResult {
        if (quiz.questions.isEmpty()) {
            return QuizAttemptResult(0, 0, 100, passed = true, timedOut = false, retryAvailableAtMs = 0L)
        }
        var correct = 0
        for (q in quiz.questions) {
            val resp = responses[q.id] ?: QuizResponse()
            val ok = when (q.type) {
                QuizQuestionType.SINGLE_CHOICE -> {
                    resp.selectedIndices.size == 1 && resp.selectedIndices.first() in q.correctIndices
                }
                QuizQuestionType.MULTI_SELECT -> {
                    q.correctIndices.isNotEmpty() && resp.selectedIndices == q.correctIndices
                }
                QuizQuestionType.TEXT_SHORT -> {
                    val userNorm = NativeCoreBridge.normalizePersianArabic(resp.textAnswer)
                    userNorm.isNotEmpty() && q.acceptedTextAnswers.any {
                        NativeCoreBridge.normalizePersianArabic(it) == userNorm
                    }
                }
            }
            if (ok) correct++
        }
        val pct = (correct * 100) / quiz.questions.size
        val passed = !timedOut && pct >= quiz.passingScorePct
        val retryAt = if (passed) 0L else nowMs + (quiz.cooldownSec.toLong() * 1000L)
        return QuizAttemptResult(
            totalQuestions = quiz.questions.size,
            correctCount = correct,
            scorePct = pct,
            passed = passed,
            timedOut = timedOut,
            retryAvailableAtMs = retryAt
        )
    }

    fun isCoolingDown(retryAvailableAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        retryAvailableAtMs > nowMs
}

object EntryQuizStore {
    private const val PREFS_NAME = "mariagram_entry_quizzes"
    private const val KEY_LIST = "quizzes_json"

    fun loadAll(context: Context): List<EntranceQuiz> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { EntranceQuiz.fromJsonString(arr.optString(it)) }
        }.getOrDefault(emptyList())
    }

    fun saveAll(context: Context, quizzes: List<EntranceQuiz>) {
        val arr = JSONArray()
        quizzes.forEach { arr.put(it.toJsonString()) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
