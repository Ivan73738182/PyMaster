package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.CodeCheck
import com.ivangames.pymaster.domain.Difficulty
import com.ivangames.pymaster.domain.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeCheckerTest {

    private val checker = PatternAnswerChecker()

    private val exercise = Exercise(
        id = "test-ex",
        lessonId = "test-lesson",
        title = "Привет",
        condition = "Выведи текст",
        difficulty = Difficulty.EASY,
        starterCode = "# напиши код\n",
        checks = listOf(
            CodeCheck(
                pattern = """print\(\s*["'].+["']\s*\)""",
                message = "Нужна функция print() со строкой",
            ),
            CodeCheck(
                pattern = """\bimport\b""",
                message = "Импорт здесь не нужен",
                mustNotMatch = true,
            ),
        ),
        hint = "Используй print()",
        solution = "print(\"Привет\")",
    )

    @Test
    fun emptyCodeFails() {
        assertTrue(checker.check(exercise, "   ") is CheckResult.Failed)
    }

    @Test
    fun unchangedStarterFails() {
        assertTrue(checker.check(exercise, exercise.starterCode) is CheckResult.Failed)
    }

    @Test
    fun correctSolutionPasses() {
        assertEquals(CheckResult.Passed, checker.check(exercise, exercise.solution))
    }

    @Test
    fun missingRequiredPatternReportsItsMessage() {
        val failed = checker.check(exercise, "x = 5") as CheckResult.Failed
        assertEquals(listOf("Нужна функция print() со строкой"), failed.problems)
    }

    @Test
    fun forbiddenPatternIsReported() {
        val failed = checker.check(exercise, "import os\nprint(\"Привет\")") as CheckResult.Failed
        assertEquals(listOf("Импорт здесь не нужен"), failed.problems)
    }

    @Test
    fun dangerousTextIsOnlyMatchedNeverExecuted() {
        // Код ученика — это просто текст. Опасная строка не запускается, приложение не падает.
        val result = checker.check(exercise, "x = 'rm -rf /'\nprint(\"Привет\")")
        assertEquals(CheckResult.Passed, result)
    }
}
