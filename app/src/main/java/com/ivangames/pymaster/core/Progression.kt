package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.Course
import com.ivangames.pymaster.domain.CourseStatus
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.domain.Stats

/** Правила прохождения курса. Чистая логика без Android — её легко тестировать. */
object Progression {

    /**
     * Уроки открываются по порядку: следующий урок доступен только после завершения предыдущего.
     * Цепочка сквозная, то есть начинающий курс открывается после базового.
     * Первый урок всегда доступен.
     */
    fun lessonStatuses(
        lessons: List<Lesson>,
        progress: Map<String, LessonProgress>,
    ): Map<String, LessonStatus> {
        val result = LinkedHashMap<String, LessonStatus>()
        var previousCompleted = true
        for (lesson in lessons) {
            val entry = progress[lesson.id]
            val status = when {
                entry?.completedAt != null -> LessonStatus.COMPLETED
                !previousCompleted -> LessonStatus.LOCKED
                entry != null -> LessonStatus.IN_PROGRESS
                else -> LessonStatus.NOT_STARTED
            }
            result[lesson.id] = status
            previousCompleted = status == LessonStatus.COMPLETED
        }
        return result
    }

    fun courseStatus(lessons: List<Lesson>, statuses: Map<String, LessonStatus>): CourseStatus {
        val completed = lessons.count { statuses[it.id] == LessonStatus.COMPLETED }
        val started = lessons.any { statuses[it.id] == LessonStatus.IN_PROGRESS }
        return when {
            lessons.isNotEmpty() && completed == lessons.size -> CourseStatus.COMPLETED
            completed > 0 || started -> CourseStatus.IN_PROGRESS
            else -> CourseStatus.NOT_STARTED
        }
    }

    fun percent(done: Int, total: Int): Int = if (total <= 0) 0 else (done * 100) / total

    /**
     * Сводные показатели ученика: завершённые уроки, решённые задания, XP и пройденные курсы.
     * Экраны и достижения считают их одной и той же функцией, поэтому цифры не расходятся.
     */
    fun stats(
        lessons: List<Lesson>,
        courses: List<Course>,
        lessonProgress: List<LessonProgress>,
        exerciseProgress: List<ExerciseProgress>,
        totalXp: Int,
    ): Stats {
        val completed = lessonProgress.filter { it.completedAt != null }.map { it.lessonId }.toSet()
        val coursesDone = courses.count { course ->
            val ids = lessons.filter { it.courseId == course.id }.map { it.id }
            ids.isNotEmpty() && ids.all { it in completed }
        }
        return Stats(
            lessons = completed.size,
            exercises = exerciseProgress.count { it.solvedAt != null },
            xp = totalXp,
            courses = coursesDone,
        )
    }
}
