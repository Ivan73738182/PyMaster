package com.ivangames.pymaster.core

/**
 * Правила начисления XP. Константы лежат в чистой логике (без Android),
 * поэтому их проверяют unit-тесты, а репозиторий только применяет их.
 */
object XpRules {
    /** Награда за завершение урока. */
    const val LESSON_XP = 25

    /** Награда за завершение всех уроков курса. */
    const val COURSE_XP = 50
}
