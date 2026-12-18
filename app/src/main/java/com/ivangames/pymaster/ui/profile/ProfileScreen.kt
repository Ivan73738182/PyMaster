package com.ivangames.pymaster.ui.profile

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.ivangames.pymaster.data.settings.AppSettings
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.formatDate
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.SectionTitle
import com.ivangames.pymaster.ui.components.StatItem
import com.ivangames.pymaster.ui.courses.lessonStatusColor
import com.ivangames.pymaster.ui.courses.lessonStatusLabel
import com.ivangames.pymaster.ui.theme.CyanGradient
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PrimaryGradient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileCourseUi(
    val id: String,
    val title: String,
    val emoji: String,
    val done: Int,
    val total: Int,
    val percent: Int,
)

data class RecentAchievementUi(
    val emoji: String,
    val title: String,
    val unlockedAt: Long,
)

data class FavoriteUi(
    val lessonId: String,
    val lessonNumber: Int,
    val lessonTitle: String,
    val courseTitle: String,
    val status: LessonStatus,
)

data class ProfileUi(
    val userName: String = AppSettings.DEFAULT_USER_NAME,
    val level: Levels.Info = Levels.info(0),
    val xp: Int = 0,
    val lessonsDone: Int = 0,
    val achievementsUnlocked: Int = 0,
    val achievementsTotal: Int = Achievements.all.size,
    val courses: List<ProfileCourseUi> = emptyList(),
    val recentAchievements: List<RecentAchievementUi> = emptyList(),
    val favorites: List<FavoriteUi> = emptyList(),
)

class ProfileViewModel(private val container: AppContainer) : ViewModel() {

    private val lessons = container.content.allLessons()
    private val courses = container.content.courses()

    val state: StateFlow<ProfileUi> = combine(
        container.settings.settings,
        container.progress.observeLessonProgress(),
        container.progress.observeTotalXp(),
        container.progress.observeAchievements(),
        container.progress.observeFavorites(),
    ) { settings, lessonProgress, totalXp, achievements, favoriteIds ->
        val statuses = Progression.lessonStatuses(lessons, lessonProgress.associateBy { it.lessonId })

        val courseCards = courses.map { course ->
            val courseLessons = lessons.filter { it.courseId == course.id }
            val done = courseLessons.count { statuses[it.id] == LessonStatus.COMPLETED }
            ProfileCourseUi(
                id = course.id,
                title = course.title,
                emoji = course.emoji,
                done = done,
                total = courseLessons.size,
                percent = Progression.percent(done, courseLessons.size),
            )
        }

        val recent = achievements.entries
            .sortedByDescending { it.value }
            .take(3)
            .mapNotNull { (id, unlockedAt) ->
                Achievements.byId(id)?.let { RecentAchievementUi(it.emoji, it.title, unlockedAt) }
            }

        val favorites = favoriteIds.mapNotNull { lessonId ->
            val lesson = container.content.lesson(lessonId) ?: return@mapNotNull null
            FavoriteUi(
                lessonId = lesson.id,
                lessonNumber = lesson.number,
                lessonTitle = lesson.title,
                courseTitle = container.content.course(lesson.courseId)?.title.orEmpty(),
                status = statuses[lesson.id] ?: LessonStatus.NOT_STARTED,
            )
        }

        ProfileUi(
            userName = settings.userName,
            level = Levels.info(totalXp),
            xp = totalXp,
            lessonsDone = lessonProgress.count { it.completedAt != null },
            achievementsUnlocked = achievements.size,
            courses = courseCards,
            recentAchievements = recent,
            favorites = favorites,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUi())

    fun saveName(name: String) {
        viewModelScope.launch { container.settings.setUserName(name) }
    }

    fun removeFavorite(lessonId: String) {
        viewModelScope.launch { container.progress.toggleFavorite(lessonId) }
    }
}

@Composable
fun ProfileScreen(
    onOpenLesson: (String) -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { ProfileViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalPyPalette.current
    var editingName by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = stringResource(R.string.profile_title),
            trailing = {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = palette.textPrimary,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { HeaderCard(ui = ui, onEditName = { editingName = true }) }
            item { StatsCard(ui = ui) }
            item {
                QuickLinks(
                    onOpenProgress = onOpenProgress,
                    onOpenAchievements = onOpenAchievements,
                    onOpenSettings = onOpenSettings,
                )
            }

            item { SectionTitle(text = stringResource(R.string.profile_courses_title)) }
            items(ui.courses, key = { it.id }) { course ->
                CourseLine(course = course)
            }

            item {
                SectionTitle(
                    text = stringResource(R.string.profile_achievements_title),
                    trailing = {
                        TextButton(onClick = onOpenAchievements) {
                            Text(text = stringResource(R.string.profile_show_all), color = palette.textPrimary)
                        }
                    },
                )
            }
            item { RecentAchievementsCard(items = ui.recentAchievements) }

            item { SectionTitle(text = stringResource(R.string.profile_favorites_title)) }
            if (ui.favorites.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "⭐",
                        title = stringResource(R.string.profile_favorites_empty_title),
                        message = stringResource(R.string.profile_favorites_empty_message),
                    )
                }
            }
            items(ui.favorites, key = { it.lessonId }) { favorite ->
                FavoriteRow(
                    item = favorite,
                    onOpen = { onOpenLesson(favorite.lessonId) },
                    onRemove = { viewModel.removeFavorite(favorite.lessonId) },
                )
            }
        }
    }

    if (editingName) {
        NameDialog(
            current = ui.userName,
            onDismiss = { editingName = false },
            onConfirm = { newName ->
                viewModel.saveName(newName)
                editingName = false
            },
        )
    }
}

@Composable
private fun HeaderCard(ui: ProfileUi, onEditName: () -> Unit) {
    val palette = LocalPyPalette.current
    val initial = ui.userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PrimaryGradient),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ui.userName,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.profile_level_format, ui.level.level, ui.level.title),
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                )
            }
            IconButton(onClick = onEditName) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.profile_edit_name),
                    tint = palette.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun StatsCard(ui: ProfileUi) {
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            StatItem(
                value = ui.xp.toString(),
                label = stringResource(R.string.profile_stat_xp),
                modifier = Modifier.weight(1f),
            )
            StatItem(
                value = ui.lessonsDone.toString(),
                label = stringResource(R.string.profile_stat_lessons),
                modifier = Modifier.weight(1f),
            )
            StatItem(
                value = "${ui.achievementsUnlocked} / ${ui.achievementsTotal}",
                label = stringResource(R.string.profile_stat_achievements),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickLinks(
    onOpenProgress: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LinkRow(emoji = "📈", title = stringResource(R.string.profile_link_progress), onClick = onOpenProgress)
        LinkRow(emoji = "🏆", title = stringResource(R.string.profile_link_achievements), onClick = onOpenAchievements)
        LinkRow(emoji = "⚙️", title = stringResource(R.string.profile_link_settings), onClick = onOpenSettings)
    }
}

@Composable
private fun LinkRow(emoji: String, title: String, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = emoji, diameter = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CourseLine(course: ProfileCourseUi) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = course.emoji, fontSize = 22.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = course.title,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.percent_format, course.percent),
                color = palette.textSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        GradientProgress(progress = course.percent / 100f, height = 6.dp, brush = CyanGradient)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.course_progress_line, course.done, course.total),
            color = palette.textSecondary,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun RecentAchievementsCard(items: List<RecentAchievementUi>) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.profile_no_achievements),
                color = palette.textSecondary,
                fontSize = 13.sp,
            )
        } else {
            items.forEachIndexed { index, achievement ->
                if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = achievement.emoji, fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = achievement.title,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = formatDate(achievement.unlockedAt),
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(item: FavoriteUi, onOpen: () -> Unit, onRemove: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.lesson_short_title_format, item.lessonNumber, item.lessonTitle),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.courseTitle,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lessonStatusLabel(item.status),
                    color = lessonStatusColor(item.status),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.lesson_favorite_remove),
                    tint = PmGold,
                )
            }
        }
    }
}

/** Диалог смены имени. Используется и в профиле, и в настройках. Имя обрезается до 30 символов. */
@Composable
fun NameDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_name_dialog_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 30) text = it },
                singleLine = true,
                label = { Text(text = stringResource(R.string.profile_name_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank(),
            ) {
                Text(text = stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_cancel))
            }
        },
    )
}
