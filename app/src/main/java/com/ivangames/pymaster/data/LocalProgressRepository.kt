package com.ivangames.pymaster.data

import androidx.room.withTransaction
import com.ivangames.pymaster.core.Achievements
import com.ivangames.pymaster.core.Levels
import com.ivangames.pymaster.core.XpRules
import com.ivangames.pymaster.data.db.AchievementEntity
import com.ivangames.pymaster.data.db.AppDatabase
import com.ivangames.pymaster.data.db.ExerciseProgressEntity
import com.ivangames.pymaster.data.db.FavoriteEntity
import com.ivangames.pymaster.data.db.LessonProgressEntity
import com.ivangames.pymaster.data.db.NotificationEntity
import com.ivangames.pymaster.data.db.XpRecordEntity
import com.ivangames.pymaster.data.db.toDomain
import com.ivangames.pymaster.domain.AppNotification
import com.ivangames.pymaster.domain.DataCounts
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.ProgressRepository
import com.ivangames.pymaster.domain.Reward
import com.ivangames.pymaster.domain.Stats
import com.ivangames.pymaster.domain.XpRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Прогресс ученика в Room. Вся логика начисления XP, уровней и достижений живёт здесь.
 * Каждое изменение выполняется в одной транзакции, поэтому данные не расходятся.
 */
class LocalProgressRepository(
    private val db: AppDatabase,
    private val content: LocalContentRepository,
) : ProgressRepository {

    private val dao = db.dao()

    override fun observeLessonProgress(): Flow<List<LessonProgress>> =
        dao.observeLessonProgress().map { list -> list.map { it.toDomain() } }

    override fun observeExerciseProgress(): Flow<List<ExerciseProgress>> =
        dao.observeExerciseProgress().map { list -> list.map { it.toDomain() } }

    override fun observeTotalXp(): Flow<Int> = dao.observeTotalXp()

    override fun observeXpHistory(): Flow<List<XpRecord>> =
        dao.observeXpHistory().map { list -> list.map { it.toDomain() } }

    override fun observeAchievements(): Flow<Map<String, Long>> =
        dao.observeAchievements().map { list -> list.associate { it.achievementId to it.unlockedAt } }

    override fun observeFavorites(): Flow<List<String>> =
        dao.observeFavorites().map { list -> list.map { it.lessonId } }

    override fun observeNotifications(): Flow<List<AppNotification>> =
        dao.observeNotifications().map { list -> list.map { it.toDomain() } }

    override fun observeUnreadCount(): Flow<Int> = dao.observeUnreadCount()

    override suspend fun startLesson(lessonId: String) {
        db.withTransaction {
            if (dao.lessonProgress(lessonId) == null) {
                dao.upsertLessonProgress(
                    LessonProgressEntity(lessonId = lessonId, startedAt = System.currentTimeMillis(), completedAt = null),
                )
            }
        }
    }

    override suspend fun completeLesson(lessonId: String): List<Reward> {
        val lesson = content.lesson(lessonId) ?: return emptyList()
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val existing = dao.lessonProgress(lessonId)
            if (existing?.completedAt != null) return@withTransaction emptyList<Reward>()

            dao.upsertLessonProgress(
                LessonProgressEntity(
                    lessonId = lessonId,
                    startedAt = existing?.startedAt ?: now,
                    completedAt = now,
                ),
            )

            val rewards = mutableListOf<Reward>()
            rewards += grantXp(
                refKey = "lesson:$lessonId",
                amount = LESSON_XP,
                title = "Урок пройден",
                subtitle = lesson.title,
                now = now,
            )
            val course = content.course(lesson.courseId)
            if (course != null && isCourseCompleted(course.id)) {
                rewards += grantXp(
                    refKey = "course:${course.id}",
                    amount = COURSE_XP,
                    title = "Курс пройден",
                    subtitle = course.title,
                    now = now,
                )
            }
            rewards += evaluateAchievements(now)
            rewards
        }
    }

    override suspend fun toggleFavorite(lessonId: String) {
        db.withTransaction {
            if (dao.favoriteCount(lessonId) > 0) {
                dao.removeFavorite(lessonId)
            } else {
                dao.addFavorite(FavoriteEntity(lessonId = lessonId, addedAt = System.currentTimeMillis()))
            }
        }
    }

    override suspend fun saveDraft(exerciseId: String, code: String) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val current = dao.exerciseProgress(exerciseId)
                ?: ExerciseProgressEntity(exerciseId, draft = "", attempts = 0, solvedAt = null, updatedAt = now)
            dao.upsertExerciseProgress(current.copy(draft = code, updatedAt = now))
        }
    }

    override suspend fun recordAttempt(exerciseId: String) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val current = dao.exerciseProgress(exerciseId)
                ?: ExerciseProgressEntity(exerciseId, draft = "", attempts = 0, solvedAt = null, updatedAt = now)
            dao.upsertExerciseProgress(current.copy(attempts = current.attempts + 1, updatedAt = now))
        }
    }

    override suspend fun solveExercise(exerciseId: String, title: String, xp: Int): List<Reward> =
        db.withTransaction {
            val now = System.currentTimeMillis()
            val current = dao.exerciseProgress(exerciseId)
            val alreadySolved = current?.solvedAt != null
            val base = current
                ?: ExerciseProgressEntity(exerciseId, draft = "", attempts = 0, solvedAt = null, updatedAt = now)
            dao.upsertExerciseProgress(
                base.copy(solvedAt = base.solvedAt ?: now, updatedAt = now),
            )
            if (alreadySolved) return@withTransaction emptyList<Reward>()

            val rewards = mutableListOf<Reward>()
            rewards += grantXp(
                refKey = "exercise:$exerciseId",
                amount = xp,
                title = "Задание выполнено",
                subtitle = title,
                now = now,
            )
            rewards += evaluateAchievements(now)
            rewards
        }

    override suspend fun markNotificationsRead() {
        dao.markAllRead()
    }

    override suspend fun counts(): DataCounts = DataCounts(
        lessonsStarted = dao.countLessonsStarted(),
        lessonsCompleted = dao.countLessonsCompleted(),
        drafts = dao.countDrafts(),
        xpRecords = dao.countXp(),
        achievements = dao.countAchievements(),
        favorites = dao.countFavorites(),
        notifications = dao.countNotifications(),
    )

    override suspend fun resetAll() {
        withContext(Dispatchers.IO) { db.clearAllTables() }
    }

    // ---- Внутренняя логика ----

    /**
     * Начисляет XP один раз для данного refKey.
     * Если запись уже есть, insertXp вернёт -1 и награда не выдаётся повторно.
     */
    private suspend fun grantXp(
        refKey: String,
        amount: Int,
        title: String,
        subtitle: String,
        now: Long,
    ): List<Reward> {
        val before = dao.totalXpOnce()
        val inserted = dao.insertXp(
            XpRecordEntity(
                refKey = refKey,
                amount = amount,
                reason = "$title: $subtitle",
                createdAt = now,
            ),
        ) != -1L
        if (!inserted) return emptyList()

        val after = before + amount
        val rewards = mutableListOf<Reward>(Reward.XpGained(title = title, amount = amount, subtitle = subtitle))
        val levelBefore = Levels.info(before)
        val levelAfter = Levels.info(after)
        if (levelAfter.level > levelBefore.level) {
            rewards += Reward.LevelUp(level = levelAfter.level, levelTitle = levelAfter.title)
        }
        rewards.forEach { recordNotification(it, now) }
        return rewards
    }

    /** Проверяет все достижения по текущей статистике и записывает новые. */
    private suspend fun evaluateAchievements(now: Long): List<Reward> {
        val stats = currentStats()
        val unlocked = dao.unlockedAchievementIds().toSet()
        val rewards = mutableListOf<Reward>()
        for (definition in Achievements.newlyUnlocked(stats, unlocked)) {
            val inserted = dao.insertAchievement(
                AchievementEntity(achievementId = definition.id, unlockedAt = now),
            ) != -1L
            if (inserted) rewards += Reward.AchievementUnlocked(definition)
        }
        rewards.forEach { recordNotification(it, now) }
        return rewards
    }

    private suspend fun currentStats(): Stats {
        val completedLessons = completedLessonIds()
        var completedCourses = 0
        for (course in content.courses()) {
            if (isCourseCompleted(course.id, completedLessons)) completedCourses++
        }
        return Stats(
            lessons = completedLessons.size,
            exercises = dao.countSolved(),
            xp = dao.totalXpOnce(),
            courses = completedCourses,
        )
    }

    private suspend fun completedLessonIds(): Set<String> =
        dao.lessonProgressOnce().filter { it.completedAt != null }.map { it.lessonId }.toSet()

    private suspend fun isCourseCompleted(courseId: String, completed: Set<String>? = null): Boolean {
        val lessonIds = content.lessonsOf(courseId).map { it.id }
        if (lessonIds.isEmpty()) return false
        val done = completed ?: completedLessonIds()
        return lessonIds.all { it in done }
    }

    private suspend fun recordNotification(reward: Reward, now: Long) {
        val (title, text) = when (reward) {
            is Reward.XpGained -> reward.title to "+${reward.amount} XP · ${reward.subtitle}"
            is Reward.AchievementUnlocked -> "Достижение: ${reward.achievement.title}" to
                reward.achievement.description
            is Reward.LevelUp -> "Новый уровень: ${reward.levelTitle}" to
                "Уровень ${reward.level}. Так держать!"
        }
        dao.insertNotification(
            NotificationEntity(title = title, text = text, createdAt = now, isRead = false),
        )
    }

    companion object {
        const val LESSON_XP = XpRules.LESSON_XP
        const val COURSE_XP = XpRules.COURSE_XP
    }
}
