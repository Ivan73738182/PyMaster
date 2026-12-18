package com.ivangames.pymaster.data

import com.ivangames.pymaster.content.CourseCatalog
import com.ivangames.pymaster.domain.Course
import com.ivangames.pymaster.domain.CourseRepository
import com.ivangames.pymaster.domain.Exercise
import com.ivangames.pymaster.domain.ExerciseRepository
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonRepository

/** Учебный контент, встроенный в приложение (реализация через CourseCatalog). */
class LocalContentRepository : CourseRepository, LessonRepository, ExerciseRepository {

    private val courseList: List<Course> = CourseCatalog.courses
    private val lessonList: List<Lesson> = CourseCatalog.lessons
    private val exerciseList: List<Exercise> = CourseCatalog.exercises

    private val lessonsById: Map<String, Lesson> = lessonList.associateBy { it.id }
    private val exercisesById: Map<String, Exercise> = exerciseList.associateBy { it.id }
    private val exerciseByLesson: Map<String, Exercise> = exerciseList.associateBy { it.lessonId }

    override fun courses(): List<Course> = courseList

    override fun course(id: String): Course? = courseList.firstOrNull { it.id == id }

    override fun allLessons(): List<Lesson> = lessonList

    override fun lessonsOf(courseId: String): List<Lesson> =
        lessonList.filter { it.courseId == courseId }

    override fun lesson(id: String): Lesson? = lessonsById[id]

    override fun allExercises(): List<Exercise> = exerciseList

    override fun exercise(id: String): Exercise? = exercisesById[id]

    override fun exerciseOfLesson(lessonId: String): Exercise? = exerciseByLesson[lessonId]
}
