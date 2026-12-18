package com.ivangames.pymaster.ui.practice

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ivangames.pymaster.AppContainer
import com.ivangames.pymaster.R
import com.ivangames.pymaster.core.CheckResult
import com.ivangames.pymaster.core.Progression
import com.ivangames.pymaster.data.settings.AppSettings
import com.ivangames.pymaster.domain.Exercise
import com.ivangames.pymaster.domain.ExerciseProgress
import com.ivangames.pymaster.domain.Lesson
import com.ivangames.pymaster.domain.LessonProgress
import com.ivangames.pymaster.domain.LessonStatus
import com.ivangames.pymaster.domain.Reward
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.ruPlural
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.CodeBlock
import com.ivangames.pymaster.ui.components.CodeEditor
import com.ivangames.pymaster.ui.components.CodeQuickKeys
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.GradientButton
import com.ivangames.pymaster.ui.components.OutlineButton
import com.ivangames.pymaster.ui.components.StatusChip
import com.ivangames.pymaster.ui.components.insertAtCursor
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmCyan
import com.ivangames.pymaster.ui.theme.PmError
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmLavender
import com.ivangames.pymaster.ui.theme.PmSuccess
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Задержка перед автосохранением черновика, чтобы не писать в базу на каждую букву. */
private const val DRAFT_DELAY_MS = 700L

/** Результат последней проверки. */
sealed interface ExerciseFeedback {
    data object Idle : ExerciseFeedback

    data class Failed(val problems: List<String>, val attempt: Int) : ExerciseFeedback

    /** firstTime = false означает, что задание уже было засчитано раньше и XP повторно не начислен. */
    data class Passed(val xp: Int, val firstTime: Boolean) : ExerciseFeedback
}

data class ExerciseUi(
    val exercise: Exercise?,
    val positionInCourse: Int,
    val totalInCourse: Int,
    val lessonId: String?,
    val solved: Boolean,
    val attempts: Int,
    val nextExerciseId: String?,
    val showHints: Boolean,
    val autoSave: Boolean,
)

class ExerciseViewModel(
    private val container: AppContainer,
    private val exerciseId: String,
) : ViewModel() {

    private val exercise: Exercise? = container.content.exercise(exerciseId)
    private val lessons: List<Lesson> = container.content.allLessons()
    private val lesson: Lesson? = exercise?.let { current ->
        lessons.firstOrNull { it.id == current.lessonId }
    }
    private val orderedExercises: List<Exercise> =
        lessons.mapNotNull { container.content.exerciseOfLesson(it.id) }
    private val courseExercises: List<Exercise> = lesson?.let { current ->
        lessons
            .filter { it.courseId == current.courseId }
            .mapNotNull { container.content.exerciseOfLesson(it.id) }
    }.orEmpty()

    /** Код, с которого открывается редактор: черновик или шаблон. null — ещё не загружено. */
    private val _startCode = MutableStateFlow<String?>(null)
    val startCode: StateFlow<String?> = _startCode.asStateFlow()

    private val _feedback = MutableStateFlow<ExerciseFeedback>(ExerciseFeedback.Idle)
    val feedback: StateFlow<ExerciseFeedback> = _feedback.asStateFlow()

    val state: StateFlow<ExerciseUi> = combine(
        container.progress.observeLessonProgress(),
        container.progress.observeExerciseProgress(),
        container.settings.settings,
    ) { lessonProgress, exerciseProgress, settings ->
        buildUi(lessonProgress, exerciseProgress, settings)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        buildUi(emptyList(), emptyList(), AppSettings()),
    )

    private var autoSaveEnabled = true
    private var savedCode: String? = null
    private var currentCode: String = ""
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            autoSaveEnabled = container.settings.settings.first().autoSaveProgress
            val saved = container.progress.observeExerciseProgress().first()
                .firstOrNull { it.exerciseId == exerciseId }
            val initial = saved?.draft?.takeIf { it.isNotBlank() } ?: exercise?.starterCode.orEmpty()
            currentCode = initial
            savedCode = initial
            _startCode.value = initial
        }
    }

    /** Вызывается при каждом изменении текста. Черновик пишется с задержкой. */
    fun onCodeChanged(text: String) {
        currentCode = text
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(DRAFT_DELAY_MS)
            if (autoSaveEnabled) persist(text, force = false)
        }
    }

    /** Кнопка «Сохранить» — записывает черновик сразу. */
    fun saveDraftNow() {
        saveJob?.cancel()
        val text = currentCode
        viewModelScope.launch { persist(text, force = true) }
    }

    /** Если экран закрыли раньше таймера, последние правки всё равно сохраняются. */
    override fun onCleared() {
        val text = currentCode
        if (autoSaveEnabled && savedCode != null && text != savedCode) {
            container.appScope.launch { container.progress.saveDraft(exerciseId, text) }
        }
        super.onCleared()
    }

    /**
     * Проверка решения по шаблонам. Код не выполняется.
     * XP начисляется только при первом успешном засчитывании (это делает репозиторий).
     */
    suspend fun check() {
        val current = exercise ?: return
        val code = currentCode
        saveJob?.cancel()
        persist(code, force = true)
        container.progress.recordAttempt(exerciseId)
        val attempts = container.progress.observeExerciseProgress().first()
            .firstOrNull { it.exerciseId == exerciseId }?.attempts ?: 0

        when (val result = container.checker.check(current, code)) {
            is CheckResult.Failed -> {
                _feedback.value = ExerciseFeedback.Failed(result.problems, attempts)
            }
            CheckResult.Passed -> {
                val rewards = container.progress.solveExercise(exerciseId, current.title, current.xpReward)
                container.publishRewards(rewards)
                _feedback.value = ExerciseFeedback.Passed(
                    xp = current.xpReward,
                    firstTime = rewards.any { it is Reward.XpGained },
                )
            }
        }
    }

    private suspend fun persist(text: String, force: Boolean) {
        if (savedCode == null) return
        if (!force && text == savedCode) return
        container.progress.saveDraft(exerciseId, text)
        savedCode = text
    }

    private fun buildUi(
        lessonProgress: List<LessonProgress>,
        exerciseProgress: List<ExerciseProgress>,
        settings: AppSettings,
    ): ExerciseUi {
        val statuses = Progression.lessonStatuses(lessons, lessonProgress.associateBy { it.lessonId })
        val row = exerciseProgress.firstOrNull { it.exerciseId == exerciseId }
        val nextId = orderedExercises
            .dropWhile { it.id != exerciseId }
            .drop(1)
            .firstOrNull { statuses[it.lessonId] != LessonStatus.LOCKED }
            ?.id
        return ExerciseUi(
            exercise = exercise,
            positionInCourse = courseExercises.indexOfFirst { it.id == exerciseId } + 1,
            totalInCourse = courseExercises.size,
            lessonId = lesson?.id,
            solved = row?.solvedAt != null,
            attempts = row?.attempts ?: 0,
            nextExerciseId = nextId,
            showHints = settings.showHints,
            autoSave = settings.autoSaveProgress,
        )
    }
}

@Composable
fun ExerciseScreen(
    exerciseId: String,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = vmOf(key = "exercise-$exerciseId") { ExerciseViewModel(container, exerciseId) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val loadedCode by viewModel.startCode.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val exercise = ui.exercise
    val startText = loadedCode

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = if (exercise != null) {
                stringResource(R.string.exercise_title_format, ui.positionInCourse, ui.totalInCourse)
            } else {
                ""
            },
            onBack = onBack,
        )

        if (exercise == null) {
            EmptyState(
                emoji = "🔍",
                title = stringResource(R.string.exercise_not_found),
                message = "",
            )
            return@Column
        }
        if (startText == null) return@Column

        ExerciseBody(
            exercise = exercise,
            ui = ui,
            initialCode = startText,
            feedback = feedback,
            onCodeChanged = viewModel::onCodeChanged,
            onCheck = { scope.launch { viewModel.check() } },
            onSaveDraft = {
                viewModel.saveDraftNow()
                Toast.makeText(context, R.string.draft_saved, Toast.LENGTH_SHORT).show()
            },
            onNext = onOpenExercise,
            onOpenLesson = onOpenLesson,
        )
    }
}

@Composable
private fun ExerciseBody(
    exercise: Exercise,
    ui: ExerciseUi,
    initialCode: String,
    feedback: ExerciseFeedback,
    onCodeChanged: (String) -> Unit,
    onCheck: () -> Unit,
    onSaveDraft: () -> Unit,
    onNext: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    var field by remember(initialCode) { mutableStateOf(TextFieldValue(initialCode)) }
    var hintOpen by rememberSaveable { mutableStateOf(false) }
    var solutionOpen by rememberSaveable { mutableStateOf(false) }

    fun update(value: TextFieldValue) {
        field = value
        onCodeChanged(value.text)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                TaskCard(exercise = exercise, solved = ui.solved, attempts = ui.attempts)
            }
            item {
                ConditionCard(text = exercise.condition)
            }
            if (hintOpen && ui.showHints) {
                item {
                    HintCard(text = exercise.hint)
                }
            }
            item {
                EditorHeader(
                    autoSave = ui.autoSave,
                    onTemplate = { update(TextFieldValue(exercise.starterCode)) },
                    onClear = { update(TextFieldValue("")) },
                    onSave = onSaveDraft,
                )
            }
            item {
                CodeEditor(
                    value = field,
                    onValueChange = { update(it) },
                )
            }
            item {
                CodeQuickKeys(onInsert = { snippet -> update(field.insertAtCursor(snippet)) })
            }
            if (feedback is ExerciseFeedback.Failed) {
                item {
                    FailedCard(feedback = feedback)
                }
            }
            if (ui.solved || feedback is ExerciseFeedback.Passed) {
                item {
                    OutlineButton(
                        text = stringResource(if (solutionOpen) R.string.solution_hide else R.string.solution_show),
                        onClick = { solutionOpen = !solutionOpen },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (solutionOpen) {
                    item {
                        CodeBlock(code = exercise.solution)
                    }
                }
            }
        }

        ActionBar(
            feedback = feedback,
            showHintButton = ui.showHints,
            hintOpen = hintOpen,
            onToggleHint = { hintOpen = !hintOpen },
            onCheck = onCheck,
            nextExerciseId = ui.nextExerciseId,
            lessonId = ui.lessonId,
            onNext = onNext,
            onOpenLesson = onOpenLesson,
        )
    }
}

@Composable
private fun TaskCard(exercise: Exercise, solved: Boolean, attempts: Int) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Text(
            text = exercise.title,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(text = exercise.difficulty.label, color = difficultyColor(exercise.difficulty))
            Spacer(modifier = Modifier.width(8.dp))
            StatusChip(text = stringResource(R.string.xp_chip, exercise.xpReward), color = PmGold)
        }
        if (solved || attempts > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (solved) {
                    StatusChip(text = stringResource(R.string.task_solved_chip), color = PmSuccess)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                if (attempts > 0) {
                    StatusChip(
                        text = "$attempts ${ruPlural(attempts, "попытка", "попытки", "попыток")}",
                        color = PmCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConditionCard(text: String) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Text(
            text = stringResource(R.string.exercise_condition_title),
            color = PmCyan,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = text,
            color = palette.textPrimary,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
    }
}

@Composable
private fun HintCard(text: String) {
    val palette = LocalPyPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PmGold.copy(alpha = 0.10f))
            .border(1.dp, PmGold.copy(alpha = 0.5f), shape)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.hint_title),
            color = PmGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = text,
            color = palette.textPrimary,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        )
    }
}

@Composable
private fun EditorHeader(
    autoSave: Boolean,
    onTemplate: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
) {
    val palette = LocalPyPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.exercise_editor_title),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onTemplate) {
                Text(text = stringResource(R.string.editor_template), color = PmLavender, fontSize = 13.sp)
            }
            TextButton(onClick = onClear) {
                Text(text = stringResource(R.string.editor_clear), color = PmLavender, fontSize = 13.sp)
            }
            TextButton(onClick = onSave) {
                Text(text = stringResource(R.string.editor_save), color = PmCyan, fontSize = 13.sp)
            }
        }
        Text(
            text = stringResource(if (autoSave) R.string.draft_autosave_on else R.string.draft_autosave_off),
            color = palette.textSecondary,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun FailedCard(feedback: ExerciseFeedback.Failed) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Text(
            text = stringResource(R.string.exercise_failed_title),
            color = PmError,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.exercise_attempt_format, feedback.attempt),
            color = palette.textSecondary,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        feedback.problems.forEach { problem ->
            Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(text = "•", color = PmError, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = problem,
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ActionBar(
    feedback: ExerciseFeedback,
    showHintButton: Boolean,
    hintOpen: Boolean,
    onToggleHint: () -> Unit,
    onCheck: () -> Unit,
    nextExerciseId: String?,
    lessonId: String?,
    onNext: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val passed = feedback as? ExerciseFeedback.Passed
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        AnimatedVisibility(
            visible = passed != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (passed != null) {
                SuccessPanel(
                    passed = passed,
                    nextExerciseId = nextExerciseId,
                    lessonId = lessonId,
                    onNext = onNext,
                    onOpenLesson = onOpenLesson,
                )
            }
        }
        AnimatedVisibility(
            visible = passed == null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showHintButton) {
                    OutlineButton(
                        text = stringResource(if (hintOpen) R.string.hint_hide else R.string.hint_show),
                        onClick = onToggleHint,
                        modifier = Modifier.weight(1f),
                    )
                }
                GradientButton(
                    text = stringResource(R.string.exercise_check),
                    onClick = onCheck,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}

@Composable
private fun SuccessPanel(
    passed: ExerciseFeedback.Passed,
    nextExerciseId: String?,
    lessonId: String?,
    onNext: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val palette = LocalPyPalette.current
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PmSuccess.copy(alpha = 0.12f))
            .border(1.5f.dp, PmSuccess.copy(alpha = 0.7f), shape)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .scale(pop.value)
                    .clip(CircleShape)
                    .background(PmSuccess),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "✓", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.exercise_success_title),
                    color = PmSuccess,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                )
                Text(
                    text = stringResource(R.string.exercise_success_text),
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (passed.firstTime) {
            Text(
                text = stringResource(R.string.xp_gained_big, passed.xp),
                color = PmGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
            )
        } else {
            Text(
                text = stringResource(R.string.exercise_xp_already),
                color = palette.textSecondary,
                fontSize = 13.sp,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (nextExerciseId != null) {
                GradientButton(
                    text = stringResource(R.string.exercise_next),
                    onClick = { onNext(nextExerciseId) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (lessonId != null) {
                OutlineButton(
                    text = stringResource(R.string.exercise_to_lesson),
                    onClick = { onOpenLesson(lessonId) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
