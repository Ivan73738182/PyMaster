package com.ivangames.pymaster.content

import com.ivangames.pymaster.core.Achievements
import com.ivangames.pymaster.core.CheckResult
import com.ivangames.pymaster.core.PatternAnswerChecker
import com.ivangames.pymaster.core.XpRules
import com.ivangames.pymaster.data.LocalContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Проверка самого учебного контента: ссылки между уроками и заданиями,
 * корректность регулярных выражений и то, что эталонное решение проходит проверку.
 */
class ContentIntegrityTest {

    private val content = LocalContentRepository()
    private val checker = PatternAnswerChecker()

    @Test
    fun hasAtLeastTwentyFourLessons() {
        assertTrue("Уроков меньше 24: ${content.allLessons().size}", content.allLessons().size >= 24)
    }

    @Test
    fun lessonIdsAreUnique() {
        val ids = content.allLessons().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun exerciseIdsAreUnique() {
        val ids = content.allExercises().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun everyLessonHasItsExerciseAndFullTheory() {
        for (lesson in content.allLessons()) {
            val exercise = content.exerciseOfLesson(lesson.id)
            assertNotNull("Нет задания у урока ${lesson.id}", exercise)
            assertEquals(lesson.exerciseId, exercise!!.id)
            assertTrue("Пустая теория: ${lesson.id}", lesson.theory.isNotEmpty())
            assertTrue("Пустой пример: ${lesson.id}", lesson.example.code.isNotBlank())
            assertTrue("Нет объяснения примера: ${lesson.id}", lesson.example.explanation.isNotEmpty())
            assertTrue("Пустое объяснение простыми словами: ${lesson.id}", lesson.simpleExplanation.isNotBlank())
        }
    }

    @Test
    fun everyLessonBelongsToKnownCourse() {
        val courseIds = content.courses().map { it.id }.toSet()
        for (lesson in content.allLessons()) {
            assertTrue("Неизвестный курс у урока ${lesson.id}", lesson.courseId in courseIds)
        }
    }

    @Test
    fun lessonsAreNumberedInOneLearningOrder() {
        // Уроки открываются по цепочке через все курсы, поэтому номера сквозные: 1..N.
        val numbers = content.allLessons().map { it.number }
        assertEquals((1..numbers.size).toList(), numbers)
    }

    @Test
    fun exercisesHaveConditionHintAndChecks() {
        for (exercise in content.allExercises()) {
            assertTrue("Нет условия: ${exercise.id}", exercise.condition.isNotBlank())
            assertTrue("Нет подсказки: ${exercise.id}", exercise.hint.isNotBlank())
            assertTrue("Нет проверок: ${exercise.id}", exercise.checks.isNotEmpty())
        }
    }

    @Test
    fun everyRegexCompiles() {
        for (exercise in content.allExercises()) {
            for (check in exercise.checks) {
                Regex(check.pattern, RegexOption.MULTILINE)
            }
        }
    }

    @Test
    fun referenceSolutionsPassTheirChecks() {
        for (exercise in content.allExercises()) {
            val result = checker.check(exercise, exercise.solution)
            assertEquals("Эталонное решение не проходит: ${exercise.id}", CheckResult.Passed, result)
        }
    }

    @Test
    fun starterCodeDoesNotSatisfyChecksByItself() {
        for (exercise in content.allExercises()) {
            val violated = exercise.checks.count { check ->
                val found = Regex(check.pattern, RegexOption.MULTILINE).containsMatchIn(exercise.starterCode)
                if (check.mustNotMatch) found else !found
            }
            assertTrue("Шаблон уже проходит проверки: ${exercise.id}", violated > 0)
        }
    }

    @Test
    fun masterAchievementIsReachableWithAllContent() {
        val lessonXp = content.allLessons().size * XpRules.LESSON_XP
        val courseXp = content.courses().size * XpRules.COURSE_XP
        val exerciseXp = content.allExercises().sumOf { it.xpReward }
        val total = lessonXp + courseXp + exerciseXp
        val target = Achievements.byId("master_python")!!.target
        assertTrue("«Мастер Python» недостижим: $total из $target XP", total >= target)
    }
}
