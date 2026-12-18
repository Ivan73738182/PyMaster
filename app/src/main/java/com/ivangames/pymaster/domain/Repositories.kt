package com.ivangames.pymaster.domain

import kotlinx.coroutines.flow.Flow

/*
 * Интерфейсы источников данных.
 * Сейчас их реализуют локальные классы (встроенный контент + Room).
 * Когда появится сервер (Onreza) или облако (Upstash Blob), пишется новая реализация,
 * а экраны и ViewModel остаются прежними.
 */

interface CourseRepository {
    fun courses(): List<Course>
    fun course(id: String): Course?
}

interface LessonRepository {
    /** Все уроки в порядке изучения: сначала курс 1, потом курс 2 и так далее. */
    fun allLessons(): List<Lesson>
    fun lessonsOf(courseId: String): List<Lesson>
    fun lesson(id: String): Lesson?
}

interface ExerciseRepository {
    fun allExercises(): List<Exercise>
    fun exercise(id: String): Exercise?
    fun exerciseOfLesson(lessonId: String): Exercise?
}

interface ProgressRepository {
    fun observeLessonProgress(): Flow<List<LessonProgress>>
    fun observeExerciseProgress(): Flow<List<ExerciseProgress>>
    fun observeTotalXp(): Flow<Int>
    fun observeXpHistory(): Flow<List<XpRecord>>
    /** Карта: id достижения → время получения (мс). */
    fun observeAchievements(): Flow<Map<String, Long>>
    /** Id уроков в избранном, от новых к старым. */
    fun observeFavorites(): Flow<List<String>>
    fun observeNotifications(): Flow<List<AppNotification>>
    fun observeUnreadCount(): Flow<Int>

    suspend fun startLesson(lessonId: String)
    /** Отмечает урок пройденным и возвращает награды (пустой список, если урок уже был засчитан). */
    suspend fun completeLesson(lessonId: String): List<Reward>
    suspend fun toggleFavorite(lessonId: String)
    suspend fun saveDraft(exerciseId: String, code: String)
    suspend fun recordAttempt(exerciseId: String)
    /** Засчитывает задание. XP начисляется только один раз. */
    suspend fun solveExercise(exerciseId: String, title: String, xp: Int): List<Reward>
    suspend fun markNotificationsRead()
    suspend fun counts(): DataCounts
    suspend fun resetAll()
}
