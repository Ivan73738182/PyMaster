package com.ivangames.pymaster.ui.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.item
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ivangames.pymaster.AppContainer
import com.ivangames.pymaster.R
import com.ivangames.pymaster.core.Levels
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.PythonLogo
import com.ivangames.pymaster.ui.components.StatItem
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmPrimary
import com.ivangames.pymaster.ui.theme.PrimaryGradient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUi(
    val userName: String = "",
    val continueLesson: Lesson? = null,
    val continueCourseTitle: String = "",
    val continueCoursePercent: Int = 0,
    val overallPercent: Int = 0,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val solvedExercises: Int = 0,
    val totalExercises: Int = 0,
    val totalXp: Int = 0,
    val level: Int = 1,
    val levelTitle: String = "",
    val unreadNotifications: Int = 0,
)

class HomeViewModel(container: AppContainer) : ViewModel() {

    val state: StateFlow<HomeUi> = combine(
        container.settings.settings,
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
        container.progress.observeTotalXp(),
        container.progress.observeUnreadCount(),
    ) { settings, lessonProgress, exerciseProgress, xp, unread ->
        val lessons = container.content.allLessons()
        val statuses = Progression.lessonStatuses(lessons, lessonProgress.associateBy { it.lessonId })
        val completed = lessons.count { statuses[it.id] == LessonStatus.COMPLETED }

        val continueLesson = settings.lastLessonId?.let { container.content.lesson(it) }
            ?: lessons.firstOrNull { statuses[it.id] == LessonStatus.IN_PROGRESS }
            ?: lessons.firstOrNull { statuses[it.id] == LessonStatus.NOT_STARTED }
            ?: lessons.lastOrNull()

        val course = continueLesson?.let { container.content.course(it.courseId) }
        val courseLessons = continueLesson?.let { container.content.lessonsOf(it.courseId) }.orEmpty()
        val courseDone = courseLessons.count { statuses[it.id] == LessonStatus.COMPLETED }
        val levelInfo = Levels.info(xp)

        HomeUi(
            userName = settings.userName,
            continueLesson = continueLesson,
            continueCourseTitle = course?.title.orEmpty(),
            continueCoursePercent = Progression.percent(courseDone, courseLessons.size),
            overallPercent = Progression.percent(completed, lessons.size),
            completedLessons = completed,
            totalLessons = lessons.size,
            solvedExercises = exerciseProgress.count { it.solvedAt != null },
            totalExercises = container.content.allExercises().size,
            totalXp = xp,
            level = levelInfo.level,
            levelTitle = levelInfo.title,
            unreadNotifications = unread,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUi())
}

@Composable
fun HomeScreen(
    onOpenContinue: (String) -> Unit,
    onOpenCourses: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { HomeViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Header(
                userName = ui.userName,
                unread = ui.unreadNotifications,
                onSearch = onOpenSearch,
                onNotifications = onOpenNotifications,
            )
        }
        item {
            ContinueCard(ui = ui, onClick = { ui.continueLesson?.let { onOpenContinue(it.id) } })
        }
        item {
            FeatureGrid(
                ui = ui,
                onCourses = onOpenCourses,
                onPractice = onOpenPractice,
                onAchievements = onOpenAchievements,
                onSettings = onOpenSettings,
            )
        }
        item {
            SummaryCard(ui = ui, onClick = onOpenProgress)
        }
    }
}

@Composable
private fun Header(
    userName: String,
    unread: Int,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
) {
    val palette = LocalPyPalette.current
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.search_description),
                    tint = palette.textPrimary,
                )
            }
            Box {
                IconButton(onClick = onNotifications) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = stringResource(R.string.notifications_title),
                        tint = palette.textPrimary,
                    )
                }
                if (unread > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(PmPrimary),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PythonLogo(diameter = 76.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "PyMaster",
                color = palette.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
            )
            Text(
                text = stringResource(R.string.home_slogan),
                color = palette.textSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (userName.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.home_greeting, userName),
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                StatusChip(text = stringResource(R.string.home_version_chip), color = PmPrimary)
            }
        }
    }
}

@Composable
private fun ContinueCard(ui: HomeUi, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    val lesson = ui.continueLesson
    GlowCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (lesson != null) onClick else null,
        padding = 18.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_continue_title),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (lesson != null) {
                        stringResource(R.string.lesson_short_title, lesson.number, lesson.title)
                    } else {
                        stringResource(R.string.home_continue_empty)
                    },
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PrimaryGradient),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "→", color = androidx.compose.ui.graphics.Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (lesson != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ui.continueCourseTitle,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.percent_format, ui.continueCoursePercent),
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            GradientProgress(progress = ui.continueCoursePercent / 100f)
        }
    }
}

@Composable
private fun FeatureGrid(
    ui: HomeUi,
    onCourses: () -> Unit,
    onPractice: () -> Unit,
    onAchievements: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureCard(
                emoji = "📚",
                title = stringResource(R.string.home_card_courses),
                subtitle = stringResource(R.string.home_card_courses_sub, ui.totalLessons),
                modifier = Modifier.weight(1f),
                onClick = onCourses,
            )
            FeatureCard(
                emoji = "🧩",
                title = stringResource(R.string.home_card_practice),
                subtitle = stringResource(R.string.home_card_practice_sub, ui.solvedExercises, ui.totalExercises),
                modifier = Modifier.weight(1f),
                onClick = onPractice,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureCard(
                emoji = "🏆",
                title = stringResource(R.string.home_card_achievements),
                subtitle = stringResource(R.string.home_card_achievements_sub, ui.level, ui.levelTitle),
                modifier = Modifier.weight(1f),
                onClick = onAchievements,
            )
            FeatureCard(
                emoji = "⚙️",
                title = stringResource(R.string.home_card_settings),
                subtitle = stringResource(R.string.home_card_settings_sub),
                modifier = Modifier.weight(1f),
                onClick = onSettings,
            )
        }
    }
}

@Composable
private fun FeatureCard(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalPyPalette.current
    GlowCard(
        modifier = modifier.height(150.dp),
        onClick = onClick,
        padding = 14.dp,
    ) {
        EmojiBadge(emoji = emoji, diameter = 44.dp)
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = title,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = palette.textSecondary,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SummaryCard(ui: HomeUi, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        padding = 18.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.home_summary_title),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.percent_format, ui.overallPercent),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        GradientProgress(progress = ui.overallPercent / 100f)
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatItem(
                value = ui.completedLessons.toString(),
                label = stringResource(R.string.stat_lessons_label),
                modifier = Modifier.weight(1f),
            )
            StatItem(
                value = ui.solvedExercises.toString(),
                label = stringResource(R.string.stat_exercises_label),
                modifier = Modifier.weight(1f),
            )
            StatItem(
                value = ui.totalXp.toString(),
                label = stringResource(R.string.stat_xp_label),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
