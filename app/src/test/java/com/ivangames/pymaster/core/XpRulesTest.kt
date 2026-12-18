package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XpRulesTest {

    @Test
    fun exerciseRewardsAreFixedByDifficulty() {
        assertEquals(10, Difficulty.EASY.xp)
        assertEquals(20, Difficulty.MEDIUM.xp)
        assertEquals(30, Difficulty.HARD.xp)
    }

    @Test
    fun rewardsGrowWithDifficulty() {
        assertTrue(Difficulty.EASY.xp < Difficulty.MEDIUM.xp)
        assertTrue(Difficulty.MEDIUM.xp < Difficulty.HARD.xp)
    }

    @Test
    fun lessonAndCourseRewardsArePositive() {
        assertTrue(XpRules.LESSON_XP > 0)
        assertTrue(XpRules.COURSE_XP > 0)
    }

    @Test
    fun levelUpHappensWhenThresholdIsCrossed() {
        // Пороги уровней: 100 и 250. Переход с 90 до 110 XP даёт второй уровень.
        assertEquals(1, Levels.info(90).level)
        assertEquals(2, Levels.info(90 + 20).level)
    }
}
