package org.udmurtlang.learn.feature.menu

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.udmurtlang.learn.R
import org.udmurtlang.learn.core.designsystem.ZcRed
import org.udmurtlang.learn.domain.model.DailyActivity
import org.udmurtlang.learn.domain.model.Streak
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val FirstCalendarMonth = YearMonth.of(1, 1)

@Composable
internal fun StreakCalendarDialog(
    streak: Streak,
    observeMonthActivity: (YearMonth) -> Flow<List<DailyActivity>>,
    onDismiss: () -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val lastPage = ChronoUnit.MONTHS.between(FirstCalendarMonth, YearMonth.from(today)).toInt()
    val pager = rememberPagerState(initialPage = lastPage) { lastPage + 1 }
    val scope = rememberCoroutineScope()
    val locale = LocalLocale.current.platformLocale
    val viewedMonth = FirstCalendarMonth.plusMonths(pager.currentPage.toLong())
    val monthTitle = remember(viewedMonth, locale) {
        viewedMonth.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
            .replaceFirstChar { it.uppercase(locale) }
    }
    val currentStreakDays = remember(streak) {
        val lastActiveDay = runCatching { LocalDate.parse(streak.lastActiveDay) }.getOrNull()
        if (streak.current > 0 && lastActiveDay != null) {
            lastActiveDay.minusDays(streak.current.toLong() - 1)..lastActiveDay
        } else {
            null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.current_streak),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "🔥 ${streak.current} ${stringResource(R.string.streak_days)} · " +
                        "${stringResource(R.string.best_streak)}: ${streak.best}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        enabled = pager.currentPage > 0,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.previous_month),
                        )
                    }
                    Text(
                        text = monthTitle,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                    IconButton(
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        enabled = pager.currentPage < lastPage,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.next_month),
                        )
                    }
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxWidth().testTag("streak_calendar_pager"),
                ) { page ->
                    val month = FirstCalendarMonth.plusMonths(page.toLong())
                    val activity by remember(month, observeMonthActivity) { observeMonthActivity(month) }
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val activeDays = remember(activity) {
                        activity.asSequence().filter { it.gamesPlayed > 0 || it.wordsLearned > 0 }
                            .map { it.day }.toSet()
                    }
                    CalendarMonthGrid(month, today, activeDays, currentStreakDays, locale)
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    month: YearMonth,
    today: LocalDate,
    activeDays: Set<String>,
    currentStreakDays: ClosedRange<LocalDate>?,
    locale: Locale,
) {
    val firstDay = month.atDay(1)
    val leadingEmpty = firstDay.dayOfWeek.value - 1
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val gap = 4.dp
        val cellSize = ((maxWidth - gap * 6) / 7).coerceIn(0.dp, 36.dp)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                DayOfWeek.values().forEach { day ->
                    Box(modifier = Modifier.size(cellSize), contentAlignment = Alignment.Center) {
                        Text(
                            text = day.getDisplayName(TextStyle.SHORT, locale),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            // A fixed six rows keep the dialog the same height while swiping between months.
            repeat(6) { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(7) { weekday ->
                        val day = week * 7 + weekday - leadingEmpty + 1
                        if (day in 1..month.lengthOfMonth()) {
                            val date = month.atDay(day)
                            CalendarDayCell(
                                day = date,
                                today = today,
                                active = date.toString() in activeDays || currentStreakDays?.contains(date) == true,
                                size = cellSize,
                            )
                        } else {
                            Box(modifier = Modifier.size(cellSize))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: LocalDate,
    today: LocalDate,
    active: Boolean,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) ZcRed else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .then(if (day == today) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
            color = when {
                active -> Color.White
                day.isAfter(today) -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}
