package org.udmurtlang.learn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.udmurtlang.learn.core.common.ProvideUiLanguage
import org.udmurtlang.learn.core.designsystem.ZecheburTheme
import org.udmurtlang.learn.domain.model.Streak
import org.udmurtlang.learn.domain.model.UiLanguage
import org.udmurtlang.learn.feature.menu.StreakCalendarDialog
import java.time.LocalDate

class StreakCalendarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun monthChangesWithSwipeAndButtons() {
        compose.setContent {
            ProvideUiLanguage(UiLanguage.RUSSIAN, syncWithAndroid = false) {
                ZecheburTheme {
                    StreakCalendarDialog(
                        streak = Streak(),
                        observeMonthActivity = { flowOf(emptyList()) },
                        onDismiss = {},
                        today = LocalDate.of(2026, 1, 10),
                    )
                }
            }
        }

        compose.onNodeWithText("Январь 2026").assertIsDisplayed()
        compose.onNodeWithContentDescription("Следующий месяц").assertIsNotEnabled()

        compose.onNodeWithTag("streak_calendar_pager").performTouchInput { swipeRight() }
        compose.onNodeWithText("Декабрь 2025").assertIsDisplayed()

        compose.onNodeWithContentDescription("Предыдущий месяц").performClick()
        compose.onNodeWithText("Ноябрь 2025").assertIsDisplayed()
        compose.onNodeWithContentDescription("Следующий месяц").performClick()
        compose.onNodeWithText("Декабрь 2025").assertIsDisplayed()
    }
}
