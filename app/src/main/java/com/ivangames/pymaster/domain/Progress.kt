package com.ivangames.pymaster.domain

/** Что именно измеряет достижение. */
enum class Metric { LESSONS, EXERCISES, XP, COURSES }

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val metric: Metric,
    val target: Int,
)

/** Сводные показатели ученика. Считаются из локальной базы, а не хранятся отдельно. */
data class Stats(
    val lessons: Int,
    val exercises: Int,
    val xp: Int,
    val courses: Int,
) {
    fun value(metric: Metric): Int = when (metric) {
        Metric.LESSONS -> lessons
        Metric.EXERCISES -> exercises
        Metric.XP -> xp
        Metric.COURSES -> courses
    }
}

/** Событие, которое показывается игроку: получен XP, достижение или новый уровень. */
sealed interface Reward {
    val title: String

    data class XpGained(
        override val title: String,
        val amount: Int,
        val subtitle: String,
    ) : Reward

    data class AchievementUnlocked(val achievement: AchievementDef) : Reward {
        override val title: String get() = achievement.title
    }

    data class LevelUp(val level: Int, val levelTitle: String) : Reward {
        override val title: String get() = "Новый уровень: $levelTitle"
    }
}

data class LessonProgress(
    val lessonId: String,
    val startedAt: Long,
    val completedAt: Long?,
)

data class ExerciseProgress(
    val exerciseId: String,
    val draft: String,
    val attempts: Int,
    val solvedAt: Long?,
)

data class XpRecord(
    val refKey: String,
    val amount: Int,
    val reason: String,
    val createdAt: Long,
)

data class AppNotification(
    val id: Long,
    val title: String,
    val text: String,
    val createdAt: Long,
    val isRead: Boolean,
)

/** Количество записей в каждой таблице. Показывается в настройках («Просмотр локальных данных»). */
data class DataCounts(
    val lessonsStarted: Int,
    val lessonsCompleted: Int,
    val drafts: Int,
    val xpRecords: Int,
    val achievements: Int,
    val favorites: Int,
    val notifications: Int,
)
