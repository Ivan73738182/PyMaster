package com.ivangames.pymaster.core

/**
 * Система уровней. Пороги XP и названия уровней.
 * Уровень считается только по сумме XP из базы, поэтому он всегда совпадает с историей начислений.
 */
object Levels {

    data class Info(
        val level: Int,
        val title: String,
        val xp: Int,
        /** XP, с которого начинается текущий уровень. */
        val currentFloor: Int,
        /** XP, нужный для следующего уровня. null — максимальный уровень. */
        val nextFloor: Int?,
    ) {
        /** Доля пути к следующему уровню, от 0 до 1. */
        val progress: Float
            get() {
                val next = nextFloor ?: return 1f
                val span = (next - currentFloor).coerceAtLeast(1)
                return ((xp - currentFloor).toFloat() / span).coerceIn(0f, 1f)
            }
    }

    private val floors = intArrayOf(0, 100, 250, 450, 700, 1000, 1400, 1900, 2500, 3200)

    private val titles = listOf(
        "Новичок", "Ученик", "Практик", "Кодер", "Разработчик",
        "Инженер", "Мастер", "Архитектор", "Гуру", "Легенда",
    )

    fun info(totalXp: Int): Info {
        val xp = totalXp.coerceAtLeast(0)
        var index = 0
        for (i in floors.indices) {
            if (xp >= floors[i]) index = i
        }
        val next = floors.getOrNull(index + 1)
        return Info(
            level = index + 1,
            title = titles[index],
            xp = xp,
            currentFloor = floors[index],
            nextFloor = next,
        )
    }
}
