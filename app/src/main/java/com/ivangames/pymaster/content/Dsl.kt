package com.ivangames.pymaster.content

import com.ivangames.pymaster.domain.CodeCheck
import com.ivangames.pymaster.domain.CodeExample
import com.ivangames.pymaster.domain.Difficulty
import com.ivangames.pymaster.domain.Exercise
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.TheoryBlock

/*
 * Небольшой DSL для написания учебных материалов.
 * Урок и его задание описываются обычным Kotlin-кодом, поэтому материалы легко расширять:
 * добавь новый вызов lesson(...) в нужный список — и урок появится в приложении.
 */

/** Урок и его практическое задание, созданные вместе. */
internal data class LessonBundle(
    val lesson: Lesson,
    val exercise: Exercise,
)

/** Описание задания до привязки к уроку. */
internal class TaskSpec(
    val title: String,
    val condition: String,
    val difficulty: Difficulty,
    val starter: String,
    val hint: String,
    val solution: String,
    val checks: List<CodeCheck>,
)

internal fun text(value: String): TheoryBlock = TheoryBlock.Text(value.trimIndent())

internal fun code(value: String): TheoryBlock = TheoryBlock.Code(value.trimIndent())

internal fun tip(value: String): TheoryBlock = TheoryBlock.Tip(value.trimIndent())

/** Пример кода с пояснениями строк. output — что увидит ученик на экране (необязательно). */
internal fun example(
    source: String,
    vararg explanation: String,
    output: String? = null,
): CodeExample = CodeExample(
    code = source.trimIndent(),
    explanation = explanation.toList(),
    output = output?.trimIndent(),
)

/** Проверка: в коде обязательно должен найтись шаблон (регулярное выражение). */
internal fun expect(pattern: String, message: String): CodeCheck =
    CodeCheck(pattern = pattern, message = message)

/** Проверка: в коде не должно быть шаблона. */
internal fun forbid(pattern: String, message: String): CodeCheck =
    CodeCheck(pattern = pattern, message = message, mustNotMatch = true)

internal fun task(
    title: String,
    condition: String,
    difficulty: Difficulty,
    starter: String,
    hint: String,
    solution: String,
    checks: List<CodeCheck>,
): TaskSpec = TaskSpec(
    title = title,
    condition = condition.trimIndent(),
    difficulty = difficulty,
    starter = starter.trimIndent(),
    hint = hint.trimIndent(),
    solution = solution.trimIndent(),
    checks = checks,
)

/**
 * Собирает урок и его задание.
 * id урока формируется как «курс-номер», например basics-01, id задания — ex-basics-01.
 */
internal fun lesson(
    course: String,
    number: Int,
    title: String,
    summary: String,
    simple: String,
    theory: List<TheoryBlock>,
    example: CodeExample,
    task: TaskSpec,
): LessonBundle {
    val lessonId = course + "-" + number.toString().padStart(2, '0')
    val exerciseId = "ex-" + lessonId
    return LessonBundle(
        lesson = Lesson(
            id = lessonId,
            courseId = course,
            number = number,
            title = title,
            summary = summary,
            simpleExplanation = simple.trimIndent(),
            theory = theory,
            example = example,
            exerciseId = exerciseId,
        ),
        exercise = Exercise(
            id = exerciseId,
            lessonId = lessonId,
            title = task.title,
            condition = task.condition,
            difficulty = task.difficulty,
            starterCode = task.starter,
            checks = task.checks,
            hint = task.hint,
            solution = task.solution,
        ),
    )
}
