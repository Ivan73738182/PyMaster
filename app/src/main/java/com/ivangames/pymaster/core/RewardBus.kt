package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.Reward
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Шина наград. Репозиторий возвращает награды, а ViewModel передаёт их сюда.
 * Экран-оверлей (RewardOverlay) подписан на поток и показывает анимацию XP,
 * достижения или нового уровня поверх любого экрана.
 */
class RewardBus {
    private val _events = MutableSharedFlow<Reward>(extraBufferCapacity = 64)
    val events: SharedFlow<Reward> = _events.asSharedFlow()

    fun publish(rewards: List<Reward>) {
        rewards.forEach { _events.tryEmit(it) }
    }
}
