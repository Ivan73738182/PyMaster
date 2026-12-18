package com.ivangames.pymaster.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.data.settings.AppSettings
import com.ivangames.pymaster.domain.Exercise
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.domain.TheoryBlock
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.CodeBlock
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientButton
import com.ivangames.pymaster.ui.components.GradientProgress
import com.ivangames.pymaster.ui.components.OutlineButton
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmCyan
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmPrimary
import com.ivangames.pymaster.ui.theme.PmSuccess
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Состояние экрана урока. Статичные поля (текст урока) есть сразу, прогресс приходит из базы. */
data class LessonUi(
    val lesson: Lesson? = null,
    val courseTitle: String = "",
    val pathTotal: Int = 0,
    val coursePercent: Int = 0,
    val status: LessonStatus = LessonStatus.NOT_STARTED,
    val favorite: Boolean = false,
    val exercise: Exercise? = null,
    val exerciseSolved: Boolean = false,
    val nextLessonId: String? = null,
    val confirmComplete: Boolean = true,
    val autoNext: Boolean = false,
)

class LessonViewModel(
    private val container: AppContainer,
    private val lessonId: String,
) : ViewModel() {

    private val lesson: Lesson? = container.content.lesson(lessonId)
    private val allLessons: List<Lesson> = container.content.allLessons()
    private val courseLessons: List<Lesson> =
        lesson?.let { container.content.lessonsOf(it.courseId) }.orEmpty()
    private val courseTitle: String =
        lesson?.let { container.content.course(it.courseId)?.title }.orEmpty()
    private val exercise: Exercise? = lesson?.let { container.content.exerciseOfLesson(it.id) }
    private val nextLessonId: String? = lesson?.let { current ->
        val index = allLessons.indexOfFirst { it.id == current.id }
        allLessons.getOrNull(index + 1)?.id
    }

    val state: StateFlow<LessonUi> = combine(
        container.progress.observeLessonProgress(),
        container.progress.observeFavorites(),
        container.progress.observeExerciseProgress(),
        container.settings.settings,
    ) { lessonProgress, favorites, exerciseProgress, settings ->
        buildUi(lessonProgress, favorites, exerciseProgress, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildUi(emptyList(), emptyList(), emptyList(), AppSettings()))

    init {
        // Открытие доступного урока отмечает его как «в процессе» и запоминает как последний.
        viewModelScope.launch {
            if (lesson == null) return@launch
            val progress = container.progress.observeLessonProgress().first()
            val statuses = Progression.lessonStatuses(allLessons, progress.associateBy { it.lessonId })
            if (statuses[lessonId] != LessonStatus.LOCKED) {
                container.progress.startLesson(lessonId)
                if (container.settings.settings.first().autoSaveProgress) {
                    container.settings.setLastLesson(lessonId)
                }
            }
        }
    }

    private fun buildUi(
        lessonProgress: List<LessonProgress>,
        favorites: List<String>,
        exerciseProgress: List<ExerciseProgress>,
        settings: AppSettings,
    ): LessonUi {
        if (lesson == null) return LessonUi()
        val statuses = Progression.lessonStatuses(allLessons, lessonProgress.associateBy { it.lessonId })
        val doneInCourse = courseLessons.count { statuses[it.id] == LessonStatus.COMPLETED }
        val exerciseId = exercise?.id
        return LessonUi(
            lesson = lesson,
            courseTitle = courseTitle,
            pathTotal = allLessons.size,
            coursePercent = Progression.percent(doneInCourse, courseLessons.size),
            status = statuses[lessonId] ?: LessonStatus.LOCKED,
            favorite = lessonId in favorites,
            exercise = exercise,
            exerciseSolved = exerciseId != null && exerciseProgress.any {
                it.exerciseId == exerciseId && it.solvedAt != null
            },
            nextLessonId = nextLessonId,
            confirmComplete = settings.confirmLessonComplete,
            autoNext = settings.autoNextLesson,
        )
    }

    fun toggleFavorite() {
        viewModelScope.launch { container.progress.toggleFavorite(lessonId) }
    }

    /** Отмечает урок пройденным и публикует награды. Возвращает id следующего урока, если он есть. */
    suspend fun completeLesson(): String? {
        val rewards = container.progress.completeLesson(lessonId)
        container.publishRewards(rewards)
        return nextLessonId
    }
}

@Composable
fun LessonScreen(
    lessonId: String,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf(key = "lesson-$lessonId") { LessonViewModel(container, lessonId) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val palette = LocalPyPalette.current
    var tab by rememberSaveable { mutableStateOf(0) }
    var showConfirm by remember { mutableStateOf(false) }
    val lesson = ui.lesson

    fun complete() {
        scope.launch {
            val next = viewModel.completeLesson()
            if (ui.autoNext && next != null) onOpenLesson(next)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = if (lesson != null) {
                stringResource(R.string.lesson_title_format, lesson.number, ui.pathTotal)
            } else {
                ""
            },
            onBack = onBack,
            trailing = {
                if (lesson != null) {
                    IconButton(onClick = viewModel::toggleFavorite) {
                        Icon(
                            imageVector = if (ui.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(
                                if (ui.favorite) R.string.lesson_favorite_remove else R.string.lesson_favorite_add,
                            ),
                            tint = if (ui.favorite) PmGold else palette.textPrimary,
                        )
                    }
                }
            },
        )

        if (lesson == null) {
            EmptyState(
                emoji = "🔍",
                title = stringResource(R.string.lesson_not_found),
                message = "",
            )
            return@Column
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ui.courseTitle,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.percent_format, ui.coursePercent),
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            GradientProgress(progress = ui.coursePercent / 100f, height = 6.dp)
        }

        TabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            contentColor = PmPrimary,
        ) {
            listOf(
                R.string.lesson_tab_theory,
                R.string.lesson_tab_example,
                R.string.lesson_tab_practice,
            ).forEachIndexed { index, titleRes ->
                Tab(
                    selected = tab == index,
                    onClick = { tab = index },
                    text = {
                        Text(
                            text = stringResource(titleRes),
                            fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (ui.status == LessonStatus.LOCKED) {
                item {
                    GlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.lesson_locked_message),
                            color = palette.textSecondary,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
            when (tab) {
                0 -> theoryItems(lesson)
                1 -> exampleItems(lesson)
                else -> practiceItems(ui, onOpenExercise)
            }
        }

        BottomAction(
            status = ui.status,
            nextLessonId = ui.nextLessonId,
            onBack = onBack,
            onNext = onOpenLesson,
            onComplete = {
                if (ui.confirmComplete) {
                    showConfirm = true
                } else {
                    complete()
                }
            },
        )
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(text = stringResource(R.string.lesson_complete_confirm_title)) },
            text = { Text(text = stringResource(R.string.lesson_complete_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        complete()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.lesson_confirm_yes),
                        color = PmPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text(text = stringResource(R.string.dialog_cancel))
                }
            },
        )
    }
}

@Composable
private fun BottomAction(
    status: LessonStatus,
    nextLessonId: String?,
    onBack: () -> Unit,
    onNext: (String) -> Unit,
    onComplete: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        when (status) {
            LessonStatus.LOCKED -> OutlineButton(
                text = stringResource(R.string.lesson_back_to_course),
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            )
            LessonStatus.COMPLETED -> {
                StatusChip(text = stringResource(R.string.lesson_completed_banner), color = PmSuccess)
                Spacer(modifier = Modifier.height(12.dp))
                if (nextLessonId != null) {
                    GradientButton(
                        text = stringResource(R.string.lesson_next),
                        onClick = { onNext(nextLessonId) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlineButton(
                        text = stringResource(R.string.lesson_back_to_course),
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            else -> GradientButton(
                text = stringResource(R.string.lesson_complete),
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun LazyListScope.theoryItems(lesson: Lesson) {
    item {
        HeroCard(lesson = lesson)
    }
    items(lesson.theory) { block ->
        when (block) {
            is TheoryBlock.Text -> ParagraphText(block.text)
            is TheoryBlock.Code -> CodeBlock(code = block.code)
            is TheoryBlock.Tip -> TipCard(block.text)
        }
    }
}

private fun LazyListScope.exampleItems(lesson: Lesson) {
    item {
        SectionHeader(text = stringResource(R.string.lesson_example_title))
    }
    item {
        CodeBlock(code = lesson.example.code)
    }
    item {
        SectionHeader(text = stringResource(R.string.lesson_example_explanation_title))
    }
    itemsIndexed(lesson.example.explanation) { index, text ->
        ExplanationRow(number = index + 1, text = text)
    }
    val output = lesson.example.output
    if (output != null) {
        item {
            SectionHeader(text = stringResource(R.string.lesson_example_output_title))
        }
        item {
            CodeBlock(code = output)
        }
    }
}

private fun LazyListScope.practiceItems(ui: LessonUi, onOpenExercise: (String) -> Unit) {
    item {
        SectionHeader(text = stringResource(R.string.lesson_practice_title))
    }
    item {
        val exercise = ui.exercise
        if (exercise == null) {
            EmptyState(
                emoji = "🧩",
                title = stringResource(R.string.lesson_practice_none),
                message = "",
            )
        } else {
            PracticeCard(
                exercise = exercise,
                solved = ui.exerciseSolved,
                locked = ui.status == LessonStatus.LOCKED,
                onOpen = { onOpenExercise(exercise.id) },
            )
        }
    }
}

@Composable
private fun HeroCard(lesson: Lesson) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
        Text(
            text = lesson.title,
            color = palette.textPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = lesson.summary,
            color = palette.textSecondary,
            fontSize = 14.sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(text = "💡", fontSize = 18.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = stringResource(R.string.lesson_simple_title),
                    color = PmCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = lesson.simpleExplanation,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )
            }
        }
    }
}

@Composable
private fun ParagraphText(text: String) {
    val palette = LocalPyPalette.current
    Text(
        text = text,
        color = palette.textPrimary,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun TipCard(text: String) {
    val palette = LocalPyPalette.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PmGold.copy(alpha = 0.10f))
            .border(1.dp, PmGold.copy(alpha = 0.5f), shape)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(text = "✨", fontSize = 16.sp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.lesson_tip_label),
                color = PmGold,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = text,
                color = palette.textPrimary,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    val palette = LocalPyPalette.current
    Text(
        text = text,
        color = palette.textPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun ExplanationRow(number: Int, text: String) {
    val palette = LocalPyPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(50))
                .background(PmPrimary.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = palette.textSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PracticeCard(
    exercise: Exercise,
    solved: Boolean,
    locked: Boolean,
    onOpen: () -> Unit,
) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
        Text(
            text = exercise.title,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(text = exercise.difficulty.label, color = PmCyan)
            Spacer(modifier = Modifier.width(8.dp))
            StatusChip(text = stringResource(R.string.xp_chip, exercise.xpReward), color = PmGold)
            if (solved) {
                Spacer(modifier = Modifier.width(8.dp))
                StatusChip(text = stringResource(R.string.task_solved_chip), color = PmSuccess)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.lesson_practice_hint),
            color = palette.textSecondary,
            fontSize = 13.sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        GradientButton(
            text = stringResource(
                if (solved) R.string.lesson_practice_open_again else R.string.lesson_practice_open,
            ),
            onClick = onOpen,
            enabled = !locked,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
