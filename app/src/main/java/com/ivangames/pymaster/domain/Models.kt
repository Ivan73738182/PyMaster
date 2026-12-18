package com.ivangames.pymaster.domain

/** Сложность задания. От неё зависит награда в XP. */
enum class Difficulty(val label: String, val xp: Int) {
    EASY("Легко", 10),
    MEDIUM("Средне", 20),
    HARD("Сложно", 30),
}

/** Блок теории внутри урока. */
sealed interface TheoryBlock {
    data class Text(val text: String) : TheoryBlock
    data class Code(val code: String) : TheoryBlock
    data class Tip(val text: String) : TheoryBlock
}

/** Пример кода с пояснениями. */
data class CodeExample(
    val code: String,
    val explanation: List<String>,
    val output: String? = null,
)

/**
 * Одна проверка решения.
 * [pattern] — регулярное выражение (Java regex), которое ищется в коде ученика.
 * [mustNotMatch] = true означает «этого быть не должно» (например, запрещённая конструкция).
 */
data class CodeCheck(
    val pattern: String,
    val message: String,
    val mustNotMatch: Boolean = false,
)

data class Exercise(
    val id: String,
    val lessonId: String,
    val title: String,
    val condition: String,
    val difficulty: Difficulty,
    val starterCode: String,
    val checks: List<CodeCheck>,
    val hint: String,
    val solution: String,
) {
    val xpReward: Int get() = difficulty.xp
}

data class Lesson(
    val id: String,
    val courseId: String,
    /** Номер урока в общем порядке изучения (сквозной по всем курсам), начиная с 1. */
    val number: Int,
    val title: String,
    val summary: String,
    val simpleExplanation: String,
    val theory: List<TheoryBlock>,
    val example: CodeExample,
    val exerciseId: String,
)

data class Course(
    val id: String,
    val title: String,
    val level: String,
    val description: String,
    val learnOutcomes: List<String>,
    val emoji: String,
)

/** Статус урока для интерфейса. */
enum class LessonStatus { LOCKED, NOT_STARTED, IN_PROGRESS, COMPLETED }

/** Статус курса для интерфейса. */
enum class CourseStatus { NOT_STARTED, IN_PROGRESS, COMPLETED }
