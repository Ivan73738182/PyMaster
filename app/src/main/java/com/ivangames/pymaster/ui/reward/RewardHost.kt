package com.ivangames.pymaster.ui.reward

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivangames.pymaster.R
import com.ivangames.pymaster.core.RewardBus
import com.ivangames.pymaster.domain.Reward
import com.ivangames.pymaster.ui.components.EmojiBadge
import com.ivangames.pymaster.ui.theme.CyanGradient
import com.ivangames.pymaster.ui.theme.GoldGradient
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PrimaryGradient
import kotlinx.coroutines.delay

/**
 * Показывает награды по очереди поверх экрана: XP, достижения, новый уровень.
 * Карточка исчезает сама через несколько секунд или по нажатию.
 */
@Composable
fun RewardHost(bus: RewardBus, modifier: Modifier = Modifier) {
    val queue = remember { mutableStateListOf<Reward>() }
    var current by remember { mutableStateOf<Reward?>(null) }
    var shown by remember { mutableStateOf<Reward?>(null) }

    LaunchedEffect(bus) {
        bus.events.collect { queue.add(it) }
    }

    LaunchedEffect(current, queue.size) {
        if (current == null && queue.isNotEmpty()) {
            val next = queue.removeAt(0)
            shown = next
            current = next
        }
    }

    LaunchedEffect(current) {
        if (current != null) {
            delay(2600)
            current = null
        }
    }

    AnimatedVisibility(
        visible = current != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
    ) {
        shown?.let { reward ->
            RewardCard(reward = reward, onClick = { current = null })
        }
    }
}

@Composable
private fun RewardCard(reward: Reward, onClick: () -> Unit) {
    val palette = LocalPyPalette.current
    val shape = RoundedCornerShape(22.dp)

    val label = when (reward) {
        is Reward.XpGained -> stringResource(R.string.reward_label_xp)
        is Reward.AchievementUnlocked -> stringResource(R.string.reward_label_achievement)
        is Reward.LevelUp -> stringResource(R.string.reward_label_level)
    }
    val emoji = when (reward) {
        is Reward.XpGained -> "⭐"
        is Reward.AchievementUnlocked -> reward.achievement.emoji
        is Reward.LevelUp -> "🎉"
    }
    val subtitle = when (reward) {
        is Reward.XpGained -> "+${reward.amount} XP · ${reward.subtitle}"
        is Reward.AchievementUnlocked -> reward.achievement.description
        is Reward.LevelUp -> stringResource(R.string.reward_level_hint, reward.level)
    }
    val accent: Brush = when (reward) {
        is Reward.XpGained -> GoldGradient
        is Reward.AchievementUnlocked -> PrimaryGradient
        is Reward.LevelUp -> CyanGradient
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(palette.surface)
            .border(BorderStroke(1.5.dp, accent), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmojiBadge(emoji = emoji, brush = accent, diameter = 52.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = reward.title,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
