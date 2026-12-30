package org.udmurtlang.learn

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.udmurtlang.learn.core.designsystem.ZecheburTheme
import org.udmurtlang.learn.domain.model.Achievement
import org.udmurtlang.learn.domain.model.AchievementSlugs
import org.udmurtlang.learn.domain.model.Profile
import org.udmurtlang.learn.feature.profile.ProfileAchievements
import org.udmurtlang.learn.feature.profile.ProfileContent
import org.udmurtlang.learn.feature.profile.ProfileIntent
import org.udmurtlang.learn.feature.profile.ProfileState
import org.udmurtlang.learn.feature.profile.ProfileSummary

class ProfileLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fiveAwardsFillTwoColumnsOnPhonesAndOneRowOnWideScreens() {
        val width = mutableStateOf(360.dp)
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(width.value, 860.dp))) {
                ZecheburTheme(darkTheme = true) {
                    ProfileAchievements(setOf(AchievementSlugs.FIRST_WORD))
                }
            }
        }

        val firstNode = compose.onNodeWithText("Первое слово")
        val secondNode = compose.onNodeWithText("3 дня подряд")
        val lastNode = compose.onNodeWithText("10 игр сыграно")
        firstNode.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Открыто"))
        secondNode.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Закрыто"))
        compose.onNodeWithContentDescription("Открыто 1 из 5").assertIsDisplayed()

        val first = firstNode.getUnclippedBoundsInRoot()
        val second = secondNode.getUnclippedBoundsInRoot()
        val last = lastNode.getUnclippedBoundsInRoot()
        assertEquals(first.top.value, second.top.value, 1f)
        assertEquals((first.right - first.left).value, (second.right - second.left).value, 1f)
        assertEquals(first.left.value, last.left.value, 1f)
        assertEquals(second.right.value, last.right.value, 1f)
        assertTrue(last.top > first.top)

        compose.runOnIdle { width.value = 700.dp }
        assertEquals(firstNode.getUnclippedBoundsInRoot().top.value, lastNode.getUnclippedBoundsInRoot().top.value, 1f)
    }

    @Test
    fun largeTypeKeepsTheFullProfileScrollableAndActionsUsable() {
        var openedStats = false
        var lastIntent: ProfileIntent? = null
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 650.dp)) then
                    DeviceConfigurationOverride.FontScale(1.8f),
            ) {
                ZecheburTheme(darkTheme = false) {
                    ProfileContent(
                        state = ProfileState(
                            profile = Profile("guest", "", "Гость", "", isGuest = true),
                            achievements = listOf(Achievement(AchievementSlugs.FIRST_WORD, unlockedAt = 1)),
                            stats = ProfileSummary(wordsKnown = 14, currentStreak = 2, gamesPlayed = 0),
                        ),
                        onBack = {},
                        onOpenStats = { openedStats = true },
                        onIntent = { lastIntent = it },
                    )
                }
            }
        }

        compose.onNodeWithText("Первое слово").performScrollTo().assertIsDisplayed()
        val first = compose.onNodeWithText("Первое слово").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("3 дня подряд").getUnclippedBoundsInRoot()
        assertEquals(first.left.value, second.left.value, 1f)
        assertTrue(second.top > first.top)

        compose.onNodeWithText("Статистика").performScrollTo().performClick()
        compose.onNodeWithText("Удалить аккаунт").performScrollTo().performClick()
        assertTrue(openedStats)
        assertEquals(ProfileIntent.DeleteAccount, lastIntent)
    }
}
