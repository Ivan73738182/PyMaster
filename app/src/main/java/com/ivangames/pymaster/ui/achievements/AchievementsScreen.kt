package com.ivangames.pymaster.ui.achievements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ivangames.pymaster.AppContainer
import com.ivangames.pymaster.R
import com.ivangames.pymaster.core.Achievements
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.domain.AchievementDef
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.formatDate
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.theme.CyanGradient
import com.ivangames.pymaster.ui.theme.GoldGradient
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmSuccess
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Одно достижение с текущим прогрессом. Прогресс берётся из реальной статистики. */
data class AchievementUi(
    val def: AchievementDef,
    val current: Int,
    val target: Int,
    /** Время получения (мс) или null, если достижение ещё не открыто. */
    val unlockedAt: Long?,
) {
    val isUnlocked: Boolean get() = unlockedAt != null
    val progress: Float get() = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
}

data class AchievementsUi(
    val items: List<AchievementUi> = emptyList(),
    val unlockedCount: Int = 0,
) {
    val total: Int get() = items.size
}

class AchievementsViewModel(container: AppContainer) : ViewModel() {

    val state: StateFlow<AchievementsUi> = combine(
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
        container.progress.observeTotalXp(),
        container.progress.observeAchievements(),
    ) { lessonProgress, exerciseProgress, totalXp, unlocked ->
        val stats = Progression.stats(
            lessons = container.content.allLessons(),
            courses = container.content.courses(),
            lessonProgress = lessonProgress,
            exerciseProgress = exerciseProgress,
            totalXp = totalXp,
        )
        val items = Achievements.all.map { def ->
            AchievementUi(
                def = def,
                current = stats.value(def.metric).coerceAtMost(def.target),
                target = def.target,
                unlockedAt = unlocked[def.id],
            )
        }
        AchievementsUi(items = items, unlockedCount = items.count { it.isUnlocked })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AchievementsUi())
}

@Composable
fun AchievementsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { AchievementsViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = stringResource(R.string.achievements_title), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SummaryCard(unlocked = ui.unlockedCount, total = ui.total) }
            items(ui.items, key = { it.def.id }) { item ->
                AchievementCard(item = item)
            }
        }
    }
}

@Composable
private fun SummaryCard(unlocked: Int, total: Int) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = "🏆", diameter = 46.dp, brush = GoldGradient)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.achievements_summary_format, unlocked, total),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.achievements_summary_hint),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        val share = if (total == 0) 0f else unlocked.toFloat() / total
        GradientProgress(progress = share, height = 8.dp, brush = GoldGradient)
    }
}

@Composable
private fun AchievementCard(item: AchievementUi) {
    val palette = LocalPyPalette.current
    val def = item.def
    GlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.isUnlocked) 1f else 0.6f),
        padding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(
                emoji = def.emoji,
                diameter = 48.dp,
                brush = if (item.isUnlocked) GoldGradient else SolidColor(palette.surfaceVariant),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = def.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Text(
                    text = def.description,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                GradientProgress(progress = item.progress, height = 6.dp, brush = CyanGradient)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.achievements_progress_format, item.current, item.target),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val unlockedAt = item.unlockedAt
        if (unlockedAt != null) {
            StatusChip(
                text = stringResource(R.string.achievements_unlocked_on, formatDate(unlockedAt)),
                color = PmSuccess,
            )
        } else {
            StatusChip(
                text = stringResource(R.string.achievements_locked),
                color = palette.textSecondary,
            )
        }
    }
}
