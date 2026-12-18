package com.ivangames.pymaster.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // ---- Уроки ----

    @Query("SELECT * FROM lesson_progress")
    fun observeLessonProgress(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress")
    suspend fun lessonProgressOnce(): List<LessonProgressEntity>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun lessonProgress(lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(entity: LessonProgressEntity)

    @Query("SELECT COUNT(*) FROM lesson_progress")
    suspend fun countLessonsStarted(): Int

    @Query("SELECT COUNT(*) FROM lesson_progress WHERE completedAt IS NOT NULL")
    suspend fun countLessonsCompleted(): Int

    // ---- Задания ----

    @Query("SELECT * FROM exercise_progress")
    fun observeExerciseProgress(): Flow<List<ExerciseProgressEntity>>

    @Query("SELECT * FROM exercise_progress WHERE exerciseId = :exerciseId LIMIT 1")
    suspend fun exerciseProgress(exerciseId: String): ExerciseProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseProgress(entity: ExerciseProgressEntity)

    @Query("SELECT COUNT(*) FROM exercise_progress WHERE solvedAt IS NOT NULL")
    suspend fun countSolved(): Int

    @Query("SELECT COUNT(*) FROM exercise_progress WHERE draft != ''")
    suspend fun countDrafts(): Int

    // ---- XP ----

    /** Возвращает -1, если запись с таким refKey уже есть (награда уже начислена). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertXp(entity: XpRecordEntity): Long

    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_records")
    suspend fun totalXpOnce(): Int

    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_records")
    fun observeTotalXp(): Flow<Int>

    @Query("SELECT * FROM xp_records ORDER BY createdAt DESC, id DESC LIMIT 200")
    fun observeXpHistory(): Flow<List<XpRecordEntity>>

    @Query("SELECT COUNT(*) FROM xp_records")
    suspend fun countXp(): Int

    // ---- Достижения ----

    /** Возвращает -1, если достижение уже получено. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(entity: AchievementEntity): Long

    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT achievementId FROM achievements")
    suspend fun unlockedAchievementIds(): List<String>

    @Query("SELECT COUNT(*) FROM achievements")
    suspend fun countAchievements(): Int

    // ---- Избранное ----

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT COUNT(*) FROM favorites WHERE lessonId = :lessonId")
    suspend fun favoriteCount(lessonId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE lessonId = :lessonId")
    suspend fun removeFavorite(lessonId: String)

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun countFavorites(): Int

    // ---- Уведомления ----

    @Insert
    suspend fun insertNotification(entity: NotificationEntity)

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id DESC LIMIT 200")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("UPDATE notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun countNotifications(): Int
}
