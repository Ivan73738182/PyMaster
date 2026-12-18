package com.ivangames.pymaster.ui.notifications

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.ivangames.pymaster.domain.AppNotification
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.common.formatDateTime
import com.ivangames.pymaster.ui.common.vmOf
import com.ivangames.pymaster.ui.components.AppTopBar
import com.ivangames.pymaster.ui.components.EmptyState
import com.ivangames.pymaster.ui.components.GlowCard
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmCyan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationsUi(
    val items: List<AppNotification> = emptyList(),
    /** Уведомления, которые были непрочитанными в момент открытия экрана. */
    val freshIds: Set<Long> = emptySet(),
    /** true, когда снимок непрочитанных уже снят. До этого пустой список не показываем. */
    val loaded: Boolean = false,
)

class NotificationsViewModel(private val container: AppContainer) : ViewModel() {

    private val freshIds = MutableStateFlow<Set<Long>>(emptySet())
    private val loaded = MutableStateFlow(false)

    val state: StateFlow<NotificationsUi> = combine(
        container.progress.observeNotifications(),
        freshIds,
        loaded,
    ) { items, fresh, isLoaded ->
        NotificationsUi(
            items = items.sortedByDescending { it.createdAt },
            freshIds = fresh,
            loaded = isLoaded,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUi())

    init {
        viewModelScope.launch {
            // Сначала запоминаем, что было непрочитанным, и только потом помечаем всё прочитанным.
            // Иначе подсветка пропала бы ещё до того, как пользователь её увидит.
            val unread = container.progress.observeNotifications().first()
                .filter { !it.isRead }
                .map { it.id }
                .toSet()
            freshIds.value = unread
            container.progress.markNotificationsRead()
            loaded.value = true
        }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = vmOf { NotificationsViewModel(container) }
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = stringResource(R.string.notifications_title), onBack = onBack)

        if (ui.loaded && ui.items.isEmpty()) {
            EmptyState(
                emoji = "🔔",
                title = stringResource(R.string.notifications_empty_title),
                message = stringResource(R.string.notifications_empty_message),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(ui.items, key = { it.id }) { notification ->
                    NotificationCard(
                        item = notification,
                        isFresh = notification.id in ui.freshIds,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(item: AppNotification, isFresh: Boolean) {
    val palette = LocalPyPalette.current
    GlowCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isFresh) PmCyan else Color.Transparent),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.text,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatDateTime(item.createdAt),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
