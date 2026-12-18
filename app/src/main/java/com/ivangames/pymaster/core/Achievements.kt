package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.AchievementDef
import com.ivangames.pymaster.domain.Metric
import com.ivangames.pymaster.domain.Stats

/** Все достижения приложения и правила их получения. Чистая логика, без Android. */
object Achievements {

    val all: List<AchievementDef> = listOf(
        AchievementDef(
            id = "first_lesson",
            title = "Первый урок",
            description = "Заверши свой первый урок",
            emoji = "🎓",
            metric = Metric.LESSONS,
            target = 1,
        ),
        AchievementDef(
            id = "ten_lessons",
            title = "Десять уроков",
            description = "Заверши 10 уроков",
            emoji = "📚",
            metric = Metric.LESSONS,
            target = 10,
        ),
        AchievementDef(
            id = "first_exercise",
            title = "Первое задание",
            description = "Реши первое практическое задание",
            emoji = "✅",
            metric = Metric.EXERCISES,
            target = 1,
        ),
        AchievementDef(
            id = "five_exercises",
            title = "Решатель задач",
            description = "Реши 5 заданий",
            emoji = "🧩",
            metric = Metric.EXERCISES,
            target = 5,
        ),
        AchievementDef(
            id = "ten_exercises",
            title = "Практик",
            description = "Реши 10 заданий",
            emoji = "🔧",
            metric = Metric.EXERCISES,
            target = 10,
        ),
        AchievementDef(
            id = "xp_100",
            title = "Первые 100 XP",
            description = "Набери 100 XP",
            emoji = "⭐",
            metric = Metric.XP,
            target = 100,
        ),
        AchievementDef(
            id = "xp_500",
            title = "500 XP",
            description = "Набери 500 XP",
            emoji = "🌟",
            metric = Metric.XP,
            target = 500,
        ),
        AchievementDef(
            id = "master_python",
            title = "Мастер Python",
            description = "Набери 1000 XP",
            emoji = "🏆",
            metric = Metric.XP,
            target = 1000,
        ),
        AchievementDef(
            id = "course_finisher",
            title = "Выпускник курса",
            description = "Пройди все уроки одного курса",
            emoji = "🚀",
            metric = Metric.COURSES,
            target = 1,
        ),
    )

    fun byId(id: String): AchievementDef? = all.firstOrNull { it.id == id }

    fun isReached(def: AchievementDef, stats: Stats): Boolean =
        stats.value(def.metric) >= def.target

    /** Достижения, которые выполнены по статистике, но ещё не записаны в базу. */
    fun newlyUnlocked(stats: Stats, alreadyUnlocked: Set<String>): List<AchievementDef> =
        all.filter { it.id !in alreadyUnlocked && isReached(it, stats) }
}
