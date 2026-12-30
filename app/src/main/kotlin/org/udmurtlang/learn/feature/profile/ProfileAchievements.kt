package org.udmurtlang.learn.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.udmurtlang.learn.R
import org.udmurtlang.learn.core.designsystem.Ornament
import org.udmurtlang.learn.core.designsystem.UdmOrnament
import org.udmurtlang.learn.core.designsystem.ZcGold
import org.udmurtlang.learn.core.designsystem.ZcOrange
import org.udmurtlang.learn.core.designsystem.ZcPurple
import org.udmurtlang.learn.core.designsystem.ZcRed
import org.udmurtlang.learn.core.designsystem.ZcTeal
import org.udmurtlang.learn.domain.model.AchievementSlugs

private data class AchievementBadge(
    val slug: String,
    val icon: ImageVector,
    @StringRes val title: Int,
    val accent: Color,
    val ornament: UdmOrnament,
)

private val badges = listOf(
    AchievementBadge(AchievementSlugs.FIRST_WORD, Icons.Filled.RecordVoiceOver, R.string.ach_first_word, ZcRed, UdmOrnament.STAR),
    AchievementBadge(AchievementSlugs.STREAK_3, Icons.Filled.LocalFireDepartment, R.string.ach_streak_3, ZcOrange, UdmOrnament.HEX),
    AchievementBadge(AchievementSlugs.STREAK_7, Icons.Filled.EmojiEvents, R.string.ach_streak_7, ZcGold, UdmOrnament.CROSS),
    AchievementBadge(AchievementSlugs.TOPICS_DONE, Icons.Filled.MenuBook, R.string.ach_topics_done, ZcTeal, UdmOrnament.ARC),
    AchievementBadge(AchievementSlugs.GAMES_10, Icons.Filled.SportsEsports, R.string.ach_games_10, ZcPurple, UdmOrnament.PINWHEEL),
)

@Composable
internal fun ProfileAchievements(unlockedSlugs: Set<String>) {
    val scheme = MaterialTheme.colorScheme
    val earned = badges.count { it.slug in unlockedSlugs }
    val countDescription = stringResource(R.string.achievements_count_description, earned, badges.size)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.achievements_title),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onBackground,
            )
            Surface(shape = CircleShape, color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer) {
                Text(
                    text = "$earned / ${badges.size}",
                    modifier = Modifier
                        .clearAndSetSemantics { contentDescription = countDescription }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            badges.forEach { badge ->
                Box(
                    Modifier.weight(1f).height(4.dp).background(
                        color = if (badge.slug in unlockedSlugs) scheme.primary else scheme.outlineVariant,
                        shape = CircleShape,
                    ),
                )
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 10.dp
            val minTile = 124.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val columns = when {
                maxWidth >= minTile * 5 + gap * 4 -> 5
                maxWidth >= minTile * 3 + gap * 2 -> 3
                maxWidth >= minTile * 2 + gap -> 2
                else -> 1
            }
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                badges.chunked(columns).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        row.forEach { badge ->
                            AchievementTile(
                                badge = badge,
                                unlocked = badge.slug in unlockedSlugs,
                                horizontal = row.size == 1,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementTile(
    badge: AchievementBadge,
    unlocked: Boolean,
    horizontal: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val status = stringResource(if (unlocked) R.string.achievement_unlocked else R.string.achievement_locked)
    val color = lerp(scheme.surface, badge.accent, if (unlocked) 0.13f else 0.025f)
    val rim = if (unlocked) lerp(scheme.outlineVariant, badge.accent, 0.62f) else scheme.outlineVariant
    val title: @Composable (Modifier) -> Unit = {
        Text(
            text = stringResource(badge.title),
            modifier = it,
            style = MaterialTheme.typography.titleSmall,
            color = if (unlocked) scheme.onSurface else scheme.onSurfaceVariant,
        )
    }

    Surface(
        modifier = modifier.semantics(mergeDescendants = true) { stateDescription = status },
        shape = RoundedCornerShape(18.dp),
        color = color,
        border = BorderStroke(1.dp, rim),
    ) {
        Box {
            if (unlocked) Ornament(
                kind = badge.ornament,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 9.dp, y = (-9).dp).size(72.dp),
                color = badge.accent.copy(alpha = 0.16f),
            )
            if (horizontal) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Medal(badge, unlocked, color)
                    title(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Medal(badge, unlocked, color)
                    title(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Medal(badge: AchievementBadge, unlocked: Boolean, tileColor: Color) {
    val scheme = MaterialTheme.colorScheme
    val face = lerp(scheme.surfaceVariant, badge.accent, if (unlocked) 0.32f else 0.07f)
    val iconTint = if (unlocked) scheme.onSurface else scheme.onSurfaceVariant
    Box(Modifier.size(50.dp)) {
        Box(
            modifier = Modifier.align(Alignment.TopStart).size(46.dp)
                .background(face, CircleShape)
                .border(1.dp, lerp(scheme.outlineVariant, badge.accent, if (unlocked) 0.75f else 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(38.dp).border(1.dp, iconTint.copy(alpha = 0.16f), CircleShape))
            Icon(badge.icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = iconTint)
        }
        Box(
            modifier = Modifier.align(Alignment.BottomEnd).size(20.dp)
                .background(if (unlocked) scheme.primaryContainer else scheme.surfaceVariant, CircleShape)
                .border(1.dp, tileColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Filled.Check else Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (unlocked) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            )
        }
    }
}
