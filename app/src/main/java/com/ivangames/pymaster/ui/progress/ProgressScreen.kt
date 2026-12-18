package com.ivangames.pymaster.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ivangames.pymaster.core.Levels
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.domain.CourseStatus
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.domain.XpRecord
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.formatDateTime
import com.ivangames.pymaster.ui.common.formatWeekday
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.CircularGauge
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.SectionTitle
import com.ivangames.pymaster.ui.courses.statusColor
import com.ivangames.pymaster.ui.courses.statusLabel
import com.ivangames.pymaster.ui.theme.CyanGradient
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmSuccess
import com.ivangames.pymaster.ui.theme.PrimaryGradient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

private const val DAY_MS = 86_400_000L

data class DayActivity(
    val label: String,
    val xp: Int,
    val isToday: Boolean,
)

data class CourseProgressUi(
    val id: String,
    val title: String,
    val emoji: String,
    val done: Int,
    val total: Int,
    val percent: Int,
    val status: CourseStatus,
)

data class ProgressUi(
    val lessonsDone: Int = 0,
    val lessonsTotal: Int = 0,
    val lessonsThisWeek: Int = 0,
    val exercisesSolved: Int = 0,
    val exercisesTotal: Int = 0,
    val xp: Int = 0,
    val level: Levels.Info = Levels.info(0),
    val achievementsUnlocked: Int = 0,
    val achievementsTotal: Int = Achievements.all.size,
    val activity: List<DayActivity> = emptyList(),
    val courses: List<CourseProgressUi> = emptyList(),
    val history: List<XpRecord> = emptyList(),
)

class ProgressViewModel(private val container: AppContainer) : ViewModel() {

    private val lessons = container.content.allLessons()
    private val courses = container.content.courses()
    private val exercisesTotal = container.content.allExercises().size

    val state: StateFlow<ProgressUi> = combine(
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
        container.progress.observeTotalXp(),
        container.progress.observeXpHistory(),
        container.progress.observeAchievements(),
    ) { lessonProgress, exerciseProgress, totalXp, history, achievements ->
        val stats = Progression.stats(lessons, courses, lessonProgress, exerciseProgress, totalXp)
        val statuses = Progression.lessonStatuses(lessons, lessonProgress.associateBy { it.lessonId })
        val weekAgo = System.currentTimeMillis() - 7 * DAY_MS
        ProgressUi(
            lessonsDone = stats.lessons,
            lessonsTotal = lessons.size,
            lessonsThisWeek = lessonProgress.count { (it.completedAt ?: 0L) >= weekAgo },
            exercisesSolved = stats.exercises,
            exercisesTotal = exercisesTotal,
            xp = totalXp,
            level = Levels.info(totalXp),
            achievementsUnlocked = achievements.size,
            achievementsTotal = Achievements.all.size,
            activity = activityLastWeek(history),
            courses = courses.map { course ->
                val courseLessons = container.content.lessonsOf(course.id)
                val done = courseLessons.count { statuses[it.id] == LessonStatus.COMPLETED }
                CourseProgressUi(
                    id = course.id,
                    title = course.title,
                    emoji = course.emoji,
                    done = done,
                    total = courseLessons.size,
                    percent = Progression.percent(done, courseLessons.size),
                    status = Progression.courseStatus(courseLessons, statuses),
                )
            },
            history = history.sortedByDescending { it.createdAt }.take(20),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUi())

    /** XP по дням за последние семь дней, включая сегодня. */
    private fun activityLastWeek(history: List<XpRecord>): List<DayActivity> =
        (6 downTo 0).map { offset ->
            val start = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val end = Calendar.getInstance().apply {
                time = start.time
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val xp = history
                .filter { it.createdAt >= start.timeInMillis && it.createdAt < end.timeInMillis }
                .sumOf { it.amount }
            DayActivity(
                label = formatWeekday(start.timeInMillis),
                xp = xp,
                isToday = offset == 0,
            )
        }
}

@Composable
fun ProgressScreen(
    onBack: () -> Unit,
    onOpenCourse: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { ProgressViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val percent = Progression.percent(ui.lessonsDone, ui.lessonsTotal)

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = stringResource(R.string.progress_title), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                OverviewCard(
                    percent = percent,
                    done = ui.lessonsDone,
                    total = ui.lessonsTotal,
                    thisWeek = ui.lessonsThisWeek,
                )
            }
            item { StatTiles(ui) }
            item { LevelCard(level = ui.level, xp = ui.xp) }
            item { ActivityCard(days = ui.activity) }
            item { SectionTitle(text = stringResource(R.string.progress_courses_title)) }
            items(ui.courses, key = { it.id }) { course ->
                CourseRow(course = course, onClick = { onOpenCourse(course.id) })
            }
            item { SectionTitle(text = stringResource(R.string.progress_history_title)) }
            if (ui.history.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "📈",
                        title = stringResource(R.string.progress_history_empty_title),
                        message = stringResource(R.string.progress_history_empty_message),
                    )
                }
            }
            items(ui.history, key = { it.refKey }) { record ->
                HistoryRow(record = record)
            }
        }
    }
}

@Composable
private fun OverviewCard(percent: Int, done: Int, total: Int, thisWeek: Int) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularGauge(
                progress = percent / 100f,
                diameter = 112.dp,
                strokeWidth = 10.dp,
                centerText = stringResource(R.string.percent_format, percent),
            )
            Spacer(modifier = Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.progress_overall_title),
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.progress_overall_format, done, total),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (thisWeek > 0) {
                    Text(
                        text = stringResource(R.string.progress_week_format, thisWeek),
                        color = PmSuccess,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.progress_week_none),
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTiles(ui: ProgressUi) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                emoji = "📘",
                value = "${ui.lessonsDone} / ${ui.lessonsTotal}",
                label = stringResource(R.string.progress_stat_lessons),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                emoji = "🧩",
                value = "${ui.exercisesSolved} / ${ui.exercisesTotal}",
                label = stringResource(R.string.progress_stat_exercises),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                emoji = "⭐",
                value = ui.xp.toString(),
                label = stringResource(R.string.progress_stat_xp),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                emoji = "🏆",
                value = "${ui.achievementsUnlocked} / ${ui.achievementsTotal}",
                label = stringResource(R.string.progress_stat_achievements),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatTile(
    emoji: String,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = modifier, padding = 14.dp) {
        Text(text = emoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            maxLines = 1,
        )
        Text(text = label, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun LevelCard(level: Levels.Info, xp: Int) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = "🏅", diameter = 46.dp, brush = PrimaryGradient)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.progress_level_format, level.level, level.title),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text(
                    text = "$xp XP",
                    color = PmGold,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        GradientProgress(progress = level.progress, height = 8.dp, brush = CyanGradient)
        Spacer(modifier = Modifier.height(6.dp))
        val next = level.nextFloor
        Text(
            text = if (next == null) {
                stringResource(R.string.progress_level_max)
            } else {
                stringResource(R.string.progress_level_next, next - xp)
            },
            color = palette.textSecondary,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ActivityCard(days: List<DayActivity>) {
    val palette = LocalPyPalette.current
    val max = (days.maxOfOrNull { it.xp } ?: 0).coerceAtLeast(1)
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Text(
            text = stringResource(R.string.progress_activity_title),
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.progress_activity_hint),
            color = palette.textSecondary,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            days.forEach { day ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (day.xp > 0) day.xp.toString() else "",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val barHeight = (80f * day.xp / max).coerceAtLeast(4f).dp
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (day.isToday) PrimaryGradient else CyanGradient),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = day.label,
                        color = if (day.isToday) palette.textPrimary else palette.textSecondary,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseRow(course: CourseProgressUi, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = course.emoji, diameter = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(6.dp))
                GradientProgress(progress = course.percent / 100f, height = 6.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.course_progress_line, course.done, course.total),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = statusLabel(course.status),
                        color = statusColor(course.status),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(record: XpRecord) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.reason,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                )
                Text(
                    text = formatDateTime(record.createdAt),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "+${record.amount} XP",
                color = PmGold,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
    }
}
