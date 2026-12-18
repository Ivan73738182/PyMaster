package com.ivangames.pymaster.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LevelsTest {

    @Test
    fun startsAtFirstLevelWithZeroXp() {
        val info = Levels.info(0)
        assertEquals(1, info.level)
        assertEquals("Новичок", info.title)
        assertEquals(100, info.nextFloor)
    }

    @Test
    fun levelChangesExactlyAtThresholds() {
        assertEquals(1, Levels.info(99).level)
        assertEquals(2, Levels.info(100).level)
        assertEquals(2, Levels.info(249).level)
        assertEquals(3, Levels.info(250).level)
    }

    @Test
    fun negativeXpIsTreatedAsZero() {
        assertEquals(1, Levels.info(-50).level)
    }

    @Test
    fun progressInsideLevelIsProportional() {
        // От 100 до 250 XP — 150 единиц. На 175 XP пройдено 75 из 150, то есть половина.
        val info = Levels.info(175)
        assertEquals(0.5, info.progress.toDouble(), 0.0001)
    }

    @Test
    fun maxLevelHasFullProgressAndNoNextFloor() {
        val info = Levels.info(10_000)
        assertEquals(10, info.level)
        assertNull(info.nextFloor)
        assertEquals(1.0, info.progress.toDouble(), 0.0001)
    }
}
