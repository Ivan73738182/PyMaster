package com.ivangames.pymaster.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ivangames.pymaster.AppContainer
import com.ivangames.pymaster.R
import com.ivangames.pymaster.data.settings.AppSettings
import com.ivangames.pymaster.domain.DataCounts
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.components.SectionTitle
import com.ivangames.pymaster.ui.profile.NameDialog
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmError
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmPrimary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Настройки. Каждый переключатель сразу пишет значение в DataStore,
 * а экран читает его обратно из того же потока, поэтому состояние всегда совпадает с сохранённым.
 */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setDarkTheme(value: Boolean) = write { container.settings.setDarkTheme(value) }

    fun setNotifications(value: Boolean) = write { container.settings.setNotifications(value) }

    fun setAutoSave(value: Boolean) = write { container.settings.setAutoSaveProgress(value) }

    fun setAutoNext(value: Boolean) = write { container.settings.setAutoNextLesson(value) }

    fun setShowHints(value: Boolean) = write { container.settings.setShowHints(value) }

    fun setConfirmComplete(value: Boolean) = write { container.settings.setConfirmLessonComplete(value) }

    fun setUserName(name: String) = write { container.settings.setUserName(name) }

    /** Разрешено ли системе показывать уведомления приложения прямо сейчас. */
    fun systemNotificationsAllowed(): Boolean = container.notifier.hasPermission()

    suspend fun loadCounts(): DataCounts = container.progress.counts()

    /** Удаляет все учебные данные. Имя и настройки остаются. */
    fun resetProgress(onDone: () -> Unit) {
        viewModelScope.launch {
            container.progress.resetAll()
            container.settings.clearLearningFields()
            onDone()
        }
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { SettingsViewModel(container) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalPyPalette.current

    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "—"
    }

    // Состояние системного разрешения. Обновляем при каждом возврате в приложение,
    // потому что пользователь мог поменять его в настройках телефона.
    var systemAllowed by remember { mutableStateOf(viewModel.systemNotificationsAllowed()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemAllowed = viewModel.systemNotificationsAllowed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        systemAllowed = viewModel.systemNotificationsAllowed()
    }

    var nameDialog by rememberSaveable { mutableStateOf(false) }
    var resetDialog by rememberSaveable { mutableStateOf(false) }
    var countsDialog by rememberSaveable { mutableStateOf(false) }
    var counts by remember { mutableStateOf<DataCounts?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = stringResource(R.string.settings_title), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionTitle(text = stringResource(R.string.settings_section_profile)) }
            item {
                ActionRow(
                    title = stringResource(R.string.settings_name),
                    hint = settings.userName,
                    onClick = { nameDialog = true },
                )
            }

            item { SectionTitle(text = stringResource(R.string.settings_section_appearance)) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_dark_theme),
                    subtitle = stringResource(R.string.settings_dark_theme_hint),
                    checked = settings.darkTheme,
                    onChange = viewModel::setDarkTheme,
                )
            }
            item {
                InfoRow(
                    title = stringResource(R.string.settings_language),
                    value = stringResource(R.string.settings_language_value),
                    hint = stringResource(R.string.settings_language_hint),
                )
            }

            item { SectionTitle(text = stringResource(R.string.settings_section_learning)) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_autosave),
                    subtitle = stringResource(R.string.settings_autosave_hint),
                    checked = settings.autoSaveProgress,
                    onChange = viewModel::setAutoSave,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_hints),
                    subtitle = stringResource(R.string.settings_hints_hint),
                    checked = settings.showHints,
                    onChange = viewModel::setShowHints,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_confirm_complete),
                    subtitle = stringResource(R.string.settings_confirm_complete_hint),
                    checked = settings.confirmLessonComplete,
                    onChange = viewModel::setConfirmComplete,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_auto_next),
                    subtitle = stringResource(R.string.settings_auto_next_hint),
                    checked = settings.autoNextLesson,
                    onChange = viewModel::setAutoNext,
                )
            }

            item { SectionTitle(text = stringResource(R.string.settings_section_notifications)) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_notifications),
                    subtitle = stringResource(R.string.settings_notifications_hint),
                    checked = settings.notifications,
                    onChange = { enabled ->
                        viewModel.setNotifications(enabled)
                        if (enabled && !postNotificationsGranted(context)) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }
            if (settings.notifications && !systemAllowed) {
                item { WarningRow(text = stringResource(R.string.settings_notifications_blocked)) }
            }

            item { SectionTitle(text = stringResource(R.string.settings_section_data)) }
            item {
                ActionRow(
                    title = stringResource(R.string.settings_data_view),
                    hint = stringResource(R.string.settings_data_view_hint),
                    onClick = {
                        scope.launch {
                            counts = viewModel.loadCounts()
                            countsDialog = true
                        }
                    },
                )
            }
            item {
                ActionRow(
                    title = stringResource(R.string.settings_reset),
                    hint = stringResource(R.string.settings_reset_hint),
                    danger = true,
                    onClick = { resetDialog = true },
                )
            }

            item { SectionTitle(text = stringResource(R.string.settings_section_about)) }
            item {
                InfoRow(
                    title = stringResource(R.string.app_name),
                    value = versionName,
                    hint = stringResource(R.string.settings_local_note),
                )
            }
        }
    }

    if (nameDialog) {
        NameDialog(
            current = settings.userName,
            onDismiss = { nameDialog = false },
            onConfirm = { newName ->
                viewModel.setUserName(newName)
                nameDialog = false
            },
        )
    }

    if (countsDialog) {
        AlertDialog(
            onDismissRequest = { countsDialog = false },
            title = { Text(text = stringResource(R.string.settings_data_title)) },
            text = {
                val current = counts
                if (current != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CountLine(stringResource(R.string.data_lessons_started), current.lessonsStarted)
                        CountLine(stringResource(R.string.data_lessons_completed), current.lessonsCompleted)
                        CountLine(stringResource(R.string.data_exercise_drafts), current.drafts)
                        CountLine(stringResource(R.string.data_xp_records), current.xpRecords)
                        CountLine(stringResource(R.string.data_achievements), current.achievements)
                        CountLine(stringResource(R.string.data_favorites), current.favorites)
                        CountLine(stringResource(R.string.data_notifications), current.notifications)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { countsDialog = false }) {
                    Text(text = stringResource(R.string.dialog_close))
                }
            },
        )
    }

    if (resetDialog) {
        AlertDialog(
            onDismissRequest = { resetDialog = false },
            title = { Text(text = stringResource(R.string.settings_reset_title)) },
            text = { Text(text = stringResource(R.string.settings_reset_text), color = palette.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetProgress {
                            Toast.makeText(context, R.string.settings_reset_done, Toast.LENGTH_SHORT).show()
                        }
                        resetDialog = false
                    },
                ) {
                    Text(text = stringResource(R.string.settings_reset_confirm), color = PmError)
                }
            },
            dismissButton = {
                TextButton(onClick = { resetDialog = false }) {
                    Text(text = stringResource(R.string.dialog_cancel))
                }
            },
        )
    }
}

/** Android 13+ требует отдельного разрешения на уведомления. Ниже оно не нужно. */
private fun postNotificationsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Text(text = subtitle, color = palette.textSecondary, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedTrackColor = PmPrimary),
            )
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String, hint: String? = null) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                if (hint != null) {
                    Text(text = hint, color = palette.textSecondary, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    hint: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (danger) PmError else palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Text(text = hint, color = palette.textSecondary, fontSize = 12.sp)
            }
            if (!danger) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = palette.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun WarningRow(text: String) {
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
        Text(text = text, color = PmGold, fontSize = 13.sp)
    }
}

@Composable
private fun CountLine(label: String, value: Int) {
    val palette = LocalPyPalette.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value.toString(),
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
    }
}
