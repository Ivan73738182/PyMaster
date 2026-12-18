package com.ivangames.pymaster.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ivangames.pymaster.AppContainer
import com.ivangames.pymaster.R
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.domain.Difficulty
import com.ivangames.pymaster.domain.Exercise
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.SearchField
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.common.ruPlural
import com.ivangames.pymaster.ui.courses.FilterPill
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmCyan
import com.ivangames.pymaster.ui.theme.PmError
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmLavender
import com.ivangames.pymaster.ui.theme.PmPrimary
import com.ivangames.pymaster.ui.theme.PmSuccess
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class PracticeFilter { ALL, UNSOLVED, SOLVED }

/** Одно задание в списке практики. */
data class PracticeItemUi(
    val exerciseId: String,
    val title: String,
    val lessonNumber: Int,
    val difficulty: Difficulty,
    val xp: Int,
    val solved: Boolean,
    val attempts: Int,
    val locked: Boolean,
)

data class PracticeUi(
    val items: List<PracticeItemUi> = emptyList(),
    val filter: PracticeFilter = PracticeFilter.ALL,
    val query: String = "",
    val solvedCount: Int = 0,
    val totalCount: Int = 0,
)

class PracticeViewModel(private val container: AppContainer) : ViewModel() {

    private class Entry(val exercise: Exercise, val lessonId: String, val lessonNumber: Int)

    private val lessons = container.content.allLessons()

    private val entries: List<Entry> = lessons.mapNotNull { lesson ->
        container.content.exerciseOfLesson(lesson.id)?.let { exercise ->
            Entry(exercise = exercise, lessonId = lesson.id, lessonNumber = lesson.number)
        }
    }

    private val filter = MutableStateFlow(PracticeFilter.ALL)
    private val query = MutableStateFlow("")

    val state: StateFlow<PracticeUi> = combine(
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
        filter,
        query,
    ) { lessonProgress, exerciseProgress, currentFilter, currentQuery ->
        val statuses = Progression.lessonStatuses(lessons, lessonProgress.associateBy { it.lessonId })
        val progressById = exerciseProgress.associateBy { it.exerciseId }
        val all = entries.map { entry ->
            val row = progressById[entry.exercise.id]
            PracticeItemUi(
                exerciseId = entry.exercise.id,
                title = entry.exercise.title,
                lessonNumber = entry.lessonNumber,
                difficulty = entry.exercise.difficulty,
                xp = entry.exercise.xpReward,
                solved = row?.solvedAt != null,
                attempts = row?.attempts ?: 0,
                locked = statuses[entry.lessonId] == LessonStatus.LOCKED,
            )
        }
        val needle = currentQuery.trim()
        val visible = all.filter { item ->
            val byFilter = when (currentFilter) {
                PracticeFilter.ALL -> true
                PracticeFilter.SOLVED -> item.solved
                PracticeFilter.UNSOLVED -> !item.solved
            }
            val byQuery = needle.isEmpty() || item.title.contains(needle, ignoreCase = true)
            byFilter && byQuery
        }
        PracticeUi(
            items = visible,
            filter = currentFilter,
            query = currentQuery,
            solvedCount = all.count { it.solved },
            totalCount = all.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PracticeUi())

    fun setFilter(value: PracticeFilter) {
        filter.value = value
    }

    fun setQuery(value: String) {
        query.value = value
    }
}

/** Цвет таблетки сложности: лёгкое — бирюзовое, среднее — золотое, сложное — красное. */
fun difficultyColor(difficulty: Difficulty): Color = when (difficulty) {
    Difficulty.EASY -> PmCyan
    Difficulty.MEDIUM -> PmGold
    Difficulty.HARD -> PmError
}

@Composable
fun PracticeScreen(
    onOpenExercise: (String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { PracticeViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalPyPalette.current

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = stringResource(R.string.practice_title),
            trailing = {
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.search_title),
                        tint = palette.textPrimary,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { XpBanner() }
            item { ProgressSummary(solved = ui.solvedCount, total = ui.totalCount) }
            item {
                SearchField(
                    value = ui.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = stringResource(R.string.practice_search_hint),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterPill(
                        text = stringResource(R.string.filter_all),
                        selected = ui.filter == PracticeFilter.ALL,
                        onClick = { viewModel.setFilter(PracticeFilter.ALL) },
                    )
                    FilterPill(
                        text = stringResource(R.string.practice_filter_unsolved),
                        selected = ui.filter == PracticeFilter.UNSOLVED,
                        onClick = { viewModel.setFilter(PracticeFilter.UNSOLVED) },
                    )
                    FilterPill(
                        text = stringResource(R.string.practice_filter_solved),
                        selected = ui.filter == PracticeFilter.SOLVED,
                        onClick = { viewModel.setFilter(PracticeFilter.SOLVED) },
                    )
                }
            }
            if (ui.items.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🔎",
                        title = stringResource(R.string.practice_empty_title),
                        message = stringResource(R.string.practice_empty_message),
                    )
                }
            }
            items(ui.items, key = { it.exerciseId }) { item ->
                PracticeCard(item = item, onOpen = { onOpenExercise(item.exerciseId) })
            }
        }
    }
}

@Composable
private fun XpBanner() {
    val palette = LocalPyPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PmPrimary.copy(alpha = 0.22f))
            .border(1.dp, PmPrimary.copy(alpha = 0.6f), shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "⚡", fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.practice_banner),
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun ProgressSummary(solved: Int, total: Int) {
    val palette = LocalPyPalette.current
    val percent = Progression.percent(solved, total)
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.practice_solved_format, solved, total),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.percent_format, percent),
                color = PmCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        GradientProgress(progress = percent / 100f, height = 8.dp)
    }
}

@Composable
private fun PracticeCard(item: PracticeItemUi, onOpen: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.locked) 0.55f else 1f),
        onClick = if (item.locked) null else onOpen,
        padding = 16.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.practice_lesson_label, item.lessonNumber),
                color = palette.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            StatusChip(text = item.difficulty.label, color = difficultyColor(item.difficulty))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(text = stringResource(R.string.xp_chip, item.xp), color = PmGold)
            Spacer(modifier = Modifier.width(8.dp))
            val attemptsText = "${item.attempts} ${ruPlural(item.attempts, "попытка", "попытки", "попыток")}"
            when {
                item.locked -> StatusChip(text = stringResource(R.string.practice_locked), color = palette.textSecondary)
                item.solved -> StatusChip(text = stringResource(R.string.task_solved_chip), color = PmSuccess)
                item.attempts > 0 -> StatusChip(text = attemptsText, color = PmCyan)
                else -> StatusChip(text = stringResource(R.string.status_not_started), color = PmLavender)
            }
        }
    }
}
