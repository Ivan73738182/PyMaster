package com.ivangames.pymaster.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivangames.pymaster.AppContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Контейнер зависимостей, доступный всем экранам. Передаётся в MainActivity. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer не передан в дерево Compose")
}

/**
 * Создаёт ViewModel с нужными зависимостями.
 * key нужен, когда один и тот же экран открывается с разными аргументами (разные уроки).
 */
@Composable
inline fun <reified VM : ViewModel> vmOf(
    key: String? = null,
    noinline create: () -> VM,
): VM = viewModel<VM>(
    key = key,
    factory = viewModelFactory { initializer { create() } },
)

fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ru")).format(Date(millis))

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("ru")).format(Date(millis))

/** Русское склонение: ruPlural(1, "урок", "урока", "уроков") → «урок»; 2 → «урока»; 5 → «уроков». */
fun ruPlural(count: Int, one: String, few: String, many: String): String {
    val n = kotlin.math.abs(count) % 100
    val n1 = n % 10
    return when {
        n in 11..19 -> many
        n1 == 1 -> one
        n1 in 2..4 -> few
        else -> many
    }
}

/** Короткая форма дня недели для графика активности, например «пн». */
fun formatWeekday(millis: Long): String =
    SimpleDateFormat("EE", Locale.forLanguageTag("ru")).format(Date(millis)).lowercase(Locale.forLanguageTag("ru"))
