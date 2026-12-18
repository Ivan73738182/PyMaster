package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    private val nothing = Stats(lessons = 0, exercises = 0, xp = 0, courses = 0)

    private fun unlockedIds(stats: Stats, already: Set<String> = emptySet()): List<String> =
        Achievements.newlyUnlocked(stats, already).map { it.id }

    @Test
    fun achievementIdsAreUnique() {
        val ids = Achievements.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun nothingIsUnlockedAtStart() {
        assertTrue(unlockedIds(nothing).isEmpty())
    }

    @Test
    fun firstLessonUnlocksAfterOneCompletedLesson() {
        val ids = unlockedIds(nothing.copy(lessons = 1))
        assertTrue("first_lesson" in ids)
        assertFalse("ten_lessons" in ids)
    }

    @Test
    fun alreadyUnlockedAchievementIsNotReturnedAgain() {
        val ids = unlockedIds(nothing.copy(lessons = 1), already = setOf("first_lesson"))
        assertFalse("first_lesson" in ids)
    }

    @Test
    fun xpThresholdsAreExact() {
        assertTrue("xp_100" in unlockedIds(nothing.copy(xp = 100)))
        assertFalse("xp_100" in unlockedIds(nothing.copy(xp = 99)))
        assertFalse("master_python" in unlockedIds(nothing.copy(xp = 999)))
        assertTrue("master_python" in unlockedIds(nothing.copy(xp = 1000)))
    }

    @Test
    fun courseFinisherNeedsOneCompletedCourse() {
        assertFalse("course_finisher" in unlockedIds(nothing.copy(courses = 0)))
        assertTrue("course_finisher" in unlockedIds(nothing.copy(courses = 1)))
    }
}
