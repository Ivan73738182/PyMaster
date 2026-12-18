package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.CodeExample
import com.ivangames.pymaster.domain.Course
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.Stats
import com.ivangames.pymaster.domain.CourseStatus
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.LessonStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressionTest {

    private fun lesson(id: String) = Lesson(
        id = id,
        courseId = "course",
        number = 1,
        title = id,
        summary = "",
        simpleExplanation = "Коротко",
        theory = emptyList(),
        example = CodeExample(code = "print(1)", explanation = listOf("Печатает 1")),
        exerciseId = "ex-$id",
    )

    private val lessons = listOf(lesson("a"), lesson("b"), lesson("c"))

    private fun started(id: String) = LessonProgress(lessonId = id, startedAt = 1L, completedAt = null)

    private fun completed(id: String) = LessonProgress(lessonId = id, startedAt = 1L, completedAt = 2L)

    @Test
    fun onlyFirstLessonIsOpenAtStart() {
        val statuses = Progression.lessonStatuses(lessons, emptyMap())
        assertEquals(LessonStatus.NOT_STARTED, statuses["a"])
        assertEquals(LessonStatus.LOCKED, statuses["b"])
        assertEquals(LessonStatus.LOCKED, statuses["c"])
    }

    @Test
    fun openedLessonIsInProgressAndNextStaysLocked() {
        val statuses = Progression.lessonStatuses(lessons, mapOf("a" to started("a")))
        assertEquals(LessonStatus.IN_PROGRESS, statuses["a"])
        assertEquals(LessonStatus.LOCKED, statuses["b"])
    }

    @Test
    fun completingLessonUnlocksTheNextOne() {
        val statuses = Progression.lessonStatuses(lessons, mapOf("a" to completed("a")))
        assertEquals(LessonStatus.COMPLETED, statuses["a"])
        assertEquals(LessonStatus.NOT_STARTED, statuses["b"])
        assertEquals(LessonStatus.LOCKED, statuses["c"])
    }

    @Test
    fun courseStatusFollowsLessonProgress() {
        val none = Progression.lessonStatuses(lessons, emptyMap())
        assertEquals(CourseStatus.NOT_STARTED, Progression.courseStatus(lessons, none))

        val partly = Progression.lessonStatuses(lessons, mapOf("a" to completed("a")))
        assertEquals(CourseStatus.IN_PROGRESS, Progression.courseStatus(lessons, partly))

        val all = Progression.lessonStatuses(
            lessons,
            mapOf("a" to completed("a"), "b" to completed("b"), "c" to completed("c")),
        )
        assertEquals(CourseStatus.COMPLETED, Progression.courseStatus(lessons, all))
    }

    @Test
    fun statsCountLessonsExercisesXpAndFinishedCourses() {
        val course = Course(
            id = "course",
            title = "Курс",
            level = "Основы",
            description = "",
            learnOutcomes = emptyList(),
            emoji = "🐍",
        )
        val solved = listOf(ExerciseProgress(exerciseId = "ex-a", draft = "", attempts = 2, solvedAt = 5L))

        val partly = Progression.stats(
            lessons = lessons,
            courses = listOf(course),
            lessonProgress = listOf(completed("a"), completed("b")),
            exerciseProgress = solved,
            totalXp = 40,
        )
        assertEquals(Stats(lessons = 2, exercises = 1, xp = 40, courses = 0), partly)

        val finished = Progression.stats(
            lessons = lessons,
            courses = listOf(course),
            lessonProgress = lessons.map { completed(it.id) },
            exerciseProgress = emptyList(),
            totalXp = 0,
        )
        assertEquals(1, finished.courses)
    }

    @Test
    fun percentIsRoundedDownAndSafeForEmptyCourse() {
        assertEquals(33, Progression.percent(1, 3))
        assertEquals(66, Progression.percent(2, 3))
        assertEquals(100, Progression.percent(3, 3))
        assertEquals(0, Progression.percent(0, 0))
    }
}
