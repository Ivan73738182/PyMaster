package com.ivangames.pymaster.ui.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.domain.Course
import com.ivangames.pymaster.domain.CourseStatus
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmCyan
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmPrimary
import com.ivangames.pymaster.ui.theme.PmSuccess
import com.ivangames.pymaster.ui.theme.PrimaryGradient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// ---------------------------------------------------------------------------
// Каталог курсов
// ---------------------------------------------------------------------------

data class CourseCardUi(
    val course: Course,
    val done: Int,
    val total: Int,
    val percent: Int,
    val status: CourseStatus,
)

class CoursesViewModel(container: AppContainer) : ViewModel() {

    val cards: StateFlow<List<CourseCardUi>> = container.progress.observeLessonProgress()
        .map { progress ->
            val statuses = Progression.lessonStatuses(
                container.content.allLessons(),
                progress.associateBy { it.lessonId },
            )
            container.content.courses().map { course ->
                val lessons = container.content.lessonsOf(course.id)
                val done = lessons.count { statuses[it.id] == LessonStatus.COMPLETED }
                CourseCardUi(
                    course = course,
                    done = done,
                    total = lessons.size,
                    percent = Progression.percent(done, lessons.size),
                    status = Progression.courseStatus(lessons, statuses),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun CoursesScreen(
    onOpenCourse: (String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { CoursesViewModel(container) }
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val levels = remember { container.content.courses().map { it.level }.distinct() }
    var selectedLevel by remember { mutableStateOf<String?>(null) }
    val visible = cards.filter { selectedLevel == null || it.course.level == selectedLevel }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = stringResource(R.string.courses_title),
            trailing = {
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.search_description),
                        tint = LocalPyPalette.current.textPrimary,
                    )
                }
            },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPill(
                text = stringResource(R.string.filter_all),
                selected = selectedLevel == null,
                onClick = { selectedLevel = null },
            )
            levels.forEach { level ->
                FilterPill(
                    text = level,
                    selected = selectedLevel == level,
                    onClick = { selectedLevel = level },
                )
            }
        }

        if (visible.isEmpty()) {
            EmptyState(
                emoji = "📚",
                title = stringResource(R.string.courses_empty_title),
                message = stringResource(R.string.courses_empty_message),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(visible, key = { it.course.id }) { card ->
                    CourseCard(card = card, onClick = { onOpenCourse(card.course.id) })
                }
            }
        }
    }
}

@Composable
fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(PrimaryGradient)
                else Modifier.background(palette.surface).border(1.dp, palette.border, shape),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun CourseCard(card: CourseCardUi, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = card.course.emoji, diameter = 52.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.course.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = card.course.description,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        GradientProgress(progress = card.percent / 100f, brush = PrimaryGradient)
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(text = statusLabel(card.status), color = statusColor(card.status))
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.course_progress_line, card.done, card.total),
                color = palette.textSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
fun statusLabel(status: CourseStatus): String = when (status) {
    CourseStatus.NOT_STARTED -> stringResource(R.string.status_not_started)
    CourseStatus.IN_PROGRESS -> stringResource(R.string.status_in_progress)
    CourseStatus.COMPLETED -> stringResource(R.string.status_completed)
}

fun statusColor(status: CourseStatus): Color = when (status) {
    CourseStatus.NOT_STARTED -> PmCyan
    CourseStatus.IN_PROGRESS -> PmPrimary
    CourseStatus.COMPLETED -> PmSuccess
}

@Composable
fun lessonStatusLabel(status: LessonStatus): String = when (status) {
    LessonStatus.LOCKED -> stringResource(R.string.status_locked)
    LessonStatus.NOT_STARTED -> stringResource(R.string.status_not_started)
    LessonStatus.IN_PROGRESS -> stringResource(R.string.status_in_progress)
    LessonStatus.COMPLETED -> stringResource(R.string.status_completed)
}

fun lessonStatusColor(status: LessonStatus): Color = when (status) {
    LessonStatus.LOCKED -> Color(0xFF6B7290)
    LessonStatus.NOT_STARTED -> PmCyan
    LessonStatus.IN_PROGRESS -> PmGold
    LessonStatus.COMPLETED -> PmSuccess
}

// ---------------------------------------------------------------------------
// Страница курса
// ---------------------------------------------------------------------------

data class LessonRowUi(
    val lesson: Lesson,
    val status: LessonStatus,
    val exerciseSolved: Boolean,
)

data class CourseDetailUi(
    val course: Course? = null,
    val rows: List<LessonRowUi> = emptyList(),
    val done: Int = 0,
    val total: Int = 0,
    val percent: Int = 0,
)

class CourseDetailViewModel(container: AppContainer, courseId: String) : ViewModel() {

    val state: StateFlow<CourseDetailUi> = combine(
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
    ) { lessonProgress, exerciseProgress ->
        val allStatuses = Progression.lessonStatuses(
            container.content.allLessons(),
            lessonProgress.associateBy { it.lessonId },
        )
        val solved = exerciseProgress.filter { it.solvedAt != null }.map { it.exerciseId }.toSet()
        val lessons = container.content.lessonsOf(courseId)
        val rows = lessons.map { lesson ->
            val exercise = container.content.exerciseOfLesson(lesson.id)
            LessonRowUi(
                lesson = lesson,
                status = allStatuses[lesson.id] ?: LessonStatus.LOCKED,
                exerciseSolved = exercise != null && exercise.id in solved,
            )
        }
        val done = rows.count { it.status == LessonStatus.COMPLETED }
        CourseDetailUi(
            course = container.content.course(courseId),
            rows = rows,
            done = done,
            total = rows.size,
            percent = Progression.percent(done, rows.size),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourseDetailUi())
}

@Composable
fun CourseDetailScreen(
    courseId: String,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf(key = "course-$courseId") { CourseDetailViewModel(container, courseId) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val course = ui.course
    val palette = LocalPyPalette.current

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = course?.title.orEmpty(), onBack = onBack)
        if (course == null) {
            EmptyState(
                emoji = "❓",
                title = stringResource(R.string.course_not_found),
                message = "",
            )
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlowCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge(emoji = course.emoji, diameter = 52.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = course.title,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusChip(text = course.level, color = PmCyan)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = course.description,
                        color = palette.textSecondary,
                        fontSize = 14.sp,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.course_outcomes_title),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    course.learnOutcomes.forEach { outcome ->
                        Text(
                            text = "• $outcome",
                            color = palette.textSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.course_progress_line, ui.done, ui.total),
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(R.string.percent_format, ui.percent),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    GradientProgress(progress = ui.percent / 100f, brush = PrimaryGradient)
                }
            }
            item {
                Text(
                    text = stringResource(R.string.course_lessons_title),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(ui.rows, key = { it.lesson.id }) { row ->
                LessonRow(row = row, onClick = { onOpenLesson(row.lesson.id) })
            }
        }
    }
}

@Composable
private fun LessonRow(row: LessonRowUi, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    val locked = row.status == LessonStatus.LOCKED
    GlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (locked) 0.55f else 1f),
        onClick = if (locked) null else onClick,
        padding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (row.status == LessonStatus.COMPLETED) PmSuccess else PmPrimary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (row.status == LessonStatus.COMPLETED) "✓" else row.lesson.number.toString(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.lesson.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = row.lesson.summary,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(text = lessonStatusLabel(row.status), color = lessonStatusColor(row.status))
                    if (row.exerciseSolved) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusChip(text = stringResource(R.string.task_solved_chip), color = PmGold)
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (locked) "🔒" else "›",
                color = palette.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
