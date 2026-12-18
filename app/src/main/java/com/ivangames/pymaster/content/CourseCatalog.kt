package com.ivangames.pymaster.content

import com.ivangames.pymaster.domain.Course
import com.ivangames.pymaster.domain.Exercise
import com.ivangames.pymaster.domain.Lesson

/**
 * Каталог курсов. Порядок курсов и уроков — это порядок изучения.
 *
 * Чтобы добавить курс: создай новый Course здесь и напиши уроки через lesson(...) в отдельном файле.
 * Курсы среднего и продвинутого уровня зарезервированы под следующие версии приложения.
 */
object CourseCatalog {

    val courses: List<Course> = listOf(
        Course(
            id = "basics",
            title = "Python — основы",
            level = "Основы",
            description = "С нуля до первых программ: как устроен Python, переменные, " +
                "типы данных, ввод информации и условия.",
            learnOutcomes = listOf(
                "Писать и запускать простые программы",
                "Использовать print(), переменные и типы данных",
                "Работать с числами и строками",
                "Принимать решения через if и else",
            ),
            emoji = "🐍",
        ),
        Course(
            id = "beginner",
            title = "Python — начальный уровень",
            level = "Начальный",
            description = "Циклы, списки, словари и функции. Здесь программы начинают " +
                "решать настоящие задачи.",
            learnOutcomes = listOf(
                "Повторять действия циклами for и while",
                "Хранить данные в списках, кортежах, словарях и множествах",
                "Писать собственные функции и возвращать результат",
                "Обрабатывать строки встроенными методами",
            ),
            emoji = "🚀",
        ),
    )

    private val bundles = basicsPartA + basicsPartB + beginnerPartA + beginnerPartB

    /** Все уроки в порядке изучения. */
    val lessons: List<Lesson> = bundles.map { it.lesson }

    /** Все задания. У каждого урока ровно одно задание. */
    val exercises: List<Exercise> = bundles.map { it.exercise }
}
