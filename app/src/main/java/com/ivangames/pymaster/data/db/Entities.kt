package com.ivangames.pymaster.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ivangames.pymaster.domain.AppNotification
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.XpRecord

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val startedAt: Long,
    val completedAt: Long?,
)

@Entity(tableName = "exercise_progress")
data class ExerciseProgressEntity(
    @PrimaryKey val exerciseId: String,
    /** Черновик кода ученика. */
    val draft: String,
    val attempts: Int,
    /** Время, когда задание засчитано. null — ещё не решено. */
    val solvedAt: Long?,
    val updatedAt: Long,
)

/**
 * История XP. Поле refKey уникально (например, "lesson:basics-01").
 * Благодаря этому награда за один и тот же урок или задание не начисляется дважды.
 */
@Entity(
    tableName = "xp_records",
    indices = [Index(value = ["refKey"], unique = true)],
)
data class XpRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val refKey: String,
    val amount: Int,
    val reason: String,
    val createdAt: Long,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAt: Long,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val lessonId: String,
    val addedAt: Long,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val text: String,
    val createdAt: Long,
    val isRead: Boolean,
)

fun LessonProgressEntity.toDomain() = LessonProgress(lessonId, startedAt, completedAt)

fun ExerciseProgressEntity.toDomain() = ExerciseProgress(exerciseId, draft, attempts, solvedAt)

fun XpRecordEntity.toDomain() = XpRecord(refKey, amount, reason, createdAt)

fun NotificationEntity.toDomain() = AppNotification(id, title, text, createdAt, isRead)
