package com.ivangames.pymaster

import android.content.Context
import com.ivangames.pymaster.core.AnswerChecker
import com.ivangames.pymaster.core.PatternAnswerChecker
import com.ivangames.pymaster.core.RewardBus
import com.ivangames.pymaster.core.SystemNotifier
import com.ivangames.pymaster.data.LocalContentRepository
import com.ivangames.pymaster.data.LocalProgressRepository
import com.ivangames.pymaster.data.db.AppDatabase
import com.ivangames.pymaster.data.settings.SettingsStore
import com.ivangames.pymaster.domain.Reward
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

/**
 * Простой контейнер зависимостей (ручной DI).
 * Чтобы заменить источник данных на серверный, поменяй здесь реализацию — экраны не трогаются.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val database: AppDatabase = AppDatabase.create(appContext)

    val content = LocalContentRepository()

    val progress = LocalProgressRepository(database, content)

    val settings = SettingsStore(appContext)

    /** Область для записей, которые должны завершиться даже после закрытия экрана (например, черновик). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val rewardBus = RewardBus()

    val notifier = SystemNotifier(appContext)

    val checker: AnswerChecker = PatternAnswerChecker()

    /**
     * Передаёт награды на экран (оверлей) и, если разрешено настройками,
     * показывает системные уведомления.
     */
    suspend fun publishRewards(rewards: List<Reward>) {
        if (rewards.isEmpty()) return
        rewardBus.publish(rewards)
        val notificationsOn = settings.settings.first().notifications
        if (notificationsOn) {
            val base = (System.currentTimeMillis() % 100_000).toInt()
            rewards.forEachIndexed { index, reward ->
                notifier.show(base + index, reward.title, rewardText(reward))
            }
        }
    }

    private fun rewardText(reward: Reward): String = when (reward) {
        is Reward.XpGained -> "+${reward.amount} XP · ${reward.subtitle}"
        is Reward.AchievementUnlocked -> reward.achievement.description
        is Reward.LevelUp -> "Уровень ${reward.level}. Так держать!"
    }
}
