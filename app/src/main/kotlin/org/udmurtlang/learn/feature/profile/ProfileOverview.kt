package org.udmurtlang.learn.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.udmurtlang.learn.R
import org.udmurtlang.learn.core.designsystem.Ornament
import org.udmurtlang.learn.core.designsystem.UdmOrnament
import org.udmurtlang.learn.core.designsystem.ZcOrange
import org.udmurtlang.learn.core.designsystem.ZcPurple
import org.udmurtlang.learn.core.designsystem.ZcRed
import org.udmurtlang.learn.core.designsystem.ZcTeal
import org.udmurtlang.learn.core.designsystem.brandAccent
import org.udmurtlang.learn.core.designsystem.components.profileDisplayName

@Composable
internal fun ProfileOverview(state: ProfileState, onEdit: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val name = profileDisplayName(state.profile).ifBlank { "?" }
    val accent = brandAccent(ZcRed)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(58.dp)
                        .background(scheme.primaryContainer, CircleShape)
                        .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Ornament(
                        kind = UdmOrnament.STAR,
                        modifier = Modifier.size(45.dp),
                        color = scheme.onPrimaryContainer.copy(alpha = 0.15f),
                    )
                    Text(
                        text = name.substring(0, name.offsetByCodePoints(0, 1)).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onPrimaryContainer,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(name, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                    state.profile?.takeIf { !it.isGuest }?.let {
                        Text(
                            text = it.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (state.profile != null) {
                    IconButton(onClick = onEdit) {
                        Box(
                            modifier = Modifier.size(36.dp)
                                .background(scheme.surfaceVariant, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Edit, stringResource(R.string.profile_name), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            HorizontalDivider(color = scheme.outlineVariant)
            ProfileMetrics(state.stats)
        }
    }
}

private data class ProfileMetric(
    val value: Int,
    @StringRes val label: Int,
    val icon: ImageVector,
    val accent: Color,
)

@Composable
private fun ProfileMetrics(stats: ProfileSummary?) {
    val metrics = listOf(
        ProfileMetric(stats?.wordsKnown ?: 0, R.string.profile_stat_words, Icons.Filled.MenuBook, ZcPurple),
        ProfileMetric(stats?.gamesPlayed ?: 0, R.string.profile_stat_games, Icons.Filled.SportsEsports, ZcTeal),
        ProfileMetric(stats?.currentStreak ?: 0, R.string.profile_stat_days, Icons.Filled.LocalFireDepartment, ZcOrange),
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minRowWidth = 224.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        if (maxWidth >= minRowWidth) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                metrics.forEach { metric -> MetricTile(metric, horizontal = false, modifier = Modifier.weight(1f)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                metrics.forEach { metric -> MetricTile(metric, horizontal = true, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun MetricTile(metric: ProfileMetric, horizontal: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val color = lerp(scheme.surfaceVariant, metric.accent, 0.10f)
    val iconTint = lerp(scheme.onSurface, metric.accent, 0.28f)
    val icon: @Composable () -> Unit = {
        Icon(metric.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
    }
    val value: @Composable () -> Unit = {
        Text(metric.value.toString(), style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
    }
    val label: @Composable (Modifier) -> Unit = {
        Text(
            text = stringResource(metric.label),
            modifier = it,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            textAlign = if (horizontal) TextAlign.Start else TextAlign.Center,
        )
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = color) {
        if (horizontal) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon()
                label(Modifier.weight(1f))
                value()
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                icon()
                value()
                label(Modifier)
            }
        }
    }
}
