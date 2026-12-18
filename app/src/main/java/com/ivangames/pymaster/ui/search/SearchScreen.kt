package com.ivangames.pymaster.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.domain.Difficulty
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.SearchField
import com.ivangames.pymaster.ui.components.SectionTitle
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.courses.lessonStatusColor
import com.ivangames.pymaster.ui.courses.lessonStatusLabel
import com.ivangames.pymaster.ui.practice.difficultyColor
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CourseHit(
    val id: String,
    val title: String,
    val emoji: String,
    val level: String,
)

data class LessonHit(
    val id: String,
    val number: Int,
    val title: String,
    val courseTitle: String,
    val status: LessonStatus,
)

data class ExerciseHit(
    val id: String,
    val title: String,
    val lessonNumber: Int,
    val difficulty: Difficulty,
    val solved: Boolean,
)

data class SearchUi(
    val query: String = "",
    val courses: List<CourseHit> = emptyList(),
    val lessons: List<LessonHit> = emptyList(),
    val exercises: List<ExerciseHit> = emptyList(),
    val favorites: List<LessonHit> = emptyList(),
) {
    val isSearching: Boolean get() = query.isNotBlank()
    val hasResults: Boolean get() = courses.isNotEmpty() || lessons.isNotEmpty() || exercises.isNotEmpty()
}

/**
 * Поиск по встроенному контенту и прогрессу. Ничего не отправляется на сервер.
 * Пустой запрос показывает избранное, чтобы экран не был пустым.
 */
class SearchViewModel(private val container: AppContainer) : ViewModel() {

    private val query = MutableStateFlow("")

    private val lessons = container.content.allLessons()
    private val courses = container.content.courses()
    private val exercises = container.content.allExercises()

    fun onQueryChange(value: String) {
        query.value = value
    }

    val state: StateFlow<SearchUi> = combine(
        query,
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
        container.progress.observeFavorites(),
    ) { text, lessonProgress, exerciseProgress, favoriteIds ->
        val statuses = Progression.lessonStatuses(lessons, lessonProgress.associateBy { it.lessonId })
        val courseTitles = courses.associate { it.id to it.title }
        val lessonHits = lessons.map { lesson ->
            LessonHit(
                id = lesson.id,
                number = lesson.number,
                title = lesson.title,
                courseTitle = courseTitles[lesson.courseId].orEmpty(),
                status = statuses[lesson.id] ?: LessonStatus.NOT_STARTED,
            )
        }
        val lessonById = lessonHits.associateBy { it.id }
        val solvedIds = exerciseProgress.filter { it.solvedAt != null }.map { it.exerciseId }.toSet()

        val needle = text.trim().lowercase()
        fun matches(vararg fields: String): Boolean =
            needle.isNotEmpty() && fields.any { it.lowercase().contains(needle) }

        SearchUi(
            query = text,
            courses = if (needle.isEmpty()) {
                emptyList()
            } else {
                courses
                    .filter { matches(it.title, it.description, it.level) }
                    .map { CourseHit(id = it.id, title = it.title, emoji = it.emoji, level = it.level) }
            },
            lessons = if (needle.isEmpty()) {
                emptyList()
            } else {
                lessons
                    .filter { matches(it.title, it.summary) }
                    .mapNotNull { lessonById[it.id] }
            },
            exercises = if (needle.isEmpty()) {
                emptyList()
            } else {
                exercises
                    .filter { matches(it.title) }
                    .mapNotNull { exercise ->
                        val lesson = lessonById[exercise.lessonId] ?: return@mapNotNull null
                        ExerciseHit(
                            id = exercise.id,
                            title = exercise.title,
                            lessonNumber = lesson.number,
                            difficulty = exercise.difficulty,
                            solved = exercise.id in solvedIds,
                        )
                    }
            },
            favorites = favoriteIds.mapNotNull { lessonById[it] },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUi())
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { SearchViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = stringResource(R.string.search_title), onBack = onBack)

        SearchField(
            value = ui.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = stringResource(R.string.search_hint),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .focusRequester(focusRequester),
        )
        Spacer(modifier = Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!ui.isSearching) {
                if (ui.favorites.isEmpty()) {
                    item {
                        EmptyState(
                            emoji = "🔎",
                            title = stringResource(R.string.search_start_title),
                            message = stringResource(R.string.search_start_message),
                        )
                    }
                } else {
                    item { SectionTitle(text = stringResource(R.string.search_favorites_title)) }
                    items(ui.favorites, key = { "favorite-${it.id}" }) { lesson ->
                        LessonResult(hit = lesson, onClick = { onOpenLesson(lesson.id) })
                    }
                }
            } else if (!ui.hasResults) {
                item {
                    EmptyState(
                        emoji = "🤷",
                        title = stringResource(R.string.search_nothing_title),
                        message = stringResource(R.string.search_nothing_message),
                    )
                }
            } else {
                if (ui.courses.isNotEmpty()) {
                    item { SectionTitle(text = stringResource(R.string.search_section_courses)) }
                    items(ui.courses, key = { "course-${it.id}" }) { course ->
                        CourseResult(hit = course, onClick = { onOpenCourse(course.id) })
                    }
                }
                if (ui.lessons.isNotEmpty()) {
                    item { SectionTitle(text = stringResource(R.string.search_section_lessons)) }
                    items(ui.lessons, key = { "lesson-${it.id}" }) { lesson ->
                        LessonResult(hit = lesson, onClick = { onOpenLesson(lesson.id) })
                    }
                }
                if (ui.exercises.isNotEmpty()) {
                    item { SectionTitle(text = stringResource(R.string.search_section_exercises)) }
                    items(ui.exercises, key = { "exercise-${it.id}" }) { exercise ->
                        ExerciseResult(hit = exercise, onClick = { onOpenExercise(exercise.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseResult(hit: CourseHit, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = hit.emoji, diameter = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hit.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = hit.level, color = palette.textSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun LessonResult(hit: LessonHit, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Text(
            text = stringResource(R.string.lesson_short_title_format, hit.number, hit.title),
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = hit.courseTitle,
                color = palette.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatusChip(text = lessonStatusLabel(hit.status), color = lessonStatusColor(hit.status))
        }
    }
}

@Composable
private fun ExerciseResult(hit: ExerciseHit, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Text(
            text = hit.title,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.search_lesson_format, hit.lessonNumber),
                color = palette.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            StatusChip(text = hit.difficulty.label, color = difficultyColor(hit.difficulty))
            if (hit.solved) {
                Spacer(modifier = Modifier.width(6.dp))
                StatusChip(text = stringResource(R.string.task_solved_chip), color = PmSuccess)
            }
        }
    }
}
