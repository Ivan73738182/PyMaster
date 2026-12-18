package com.ivangames.pymaster.core

import com.ivangames.pymaster.domain.Exercise

sealed interface CheckResult {
    data object Passed : CheckResult

    data class Failed(val problems: List<String>) : CheckResult
}

/**
 * Проверка ответа. Реализации можно менять, не трогая экраны.
 * Сейчас: [PatternAnswerChecker]. В будущем: серверный исполнитель Python с теми же входом и выходом.
 */
interface AnswerChecker {
    fun check(exercise: Exercise, code: String): CheckResult
}

/**
 * Локальная проверка по шаблонам.
 *
 * Важно: код ученика НЕ выполняется. Приложение ищет в тексте обязательные конструкции
 * и запрещённые шаблоны, которые заранее описаны в задании. Это безопасно, работает офлайн
 * и не превращает телефон в песочницу для произвольного кода.
 */
class PatternAnswerChecker : AnswerChecker {

    override fun check(exercise: Exercise, code: String): CheckResult {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) {
            return CheckResult.Failed(listOf("Код пустой. Напиши решение в редакторе."))
        }
        if (trimmed == exercise.starterCode.trim()) {
            return CheckResult.Failed(listOf("Ты ещё не менял(а) шаблон. Напиши свой код."))
        }

        val problems = exercise.checks.mapNotNull { check ->
            val found = Regex(check.pattern, RegexOption.MULTILINE).containsMatchIn(code)
            val violated = if (check.mustNotMatch) found else !found
            if (violated) check.message else null
        }

        return if (problems.isEmpty()) CheckResult.Passed else CheckResult.Failed(problems)
    }
}
