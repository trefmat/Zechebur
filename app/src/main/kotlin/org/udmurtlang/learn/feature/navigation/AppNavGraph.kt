package org.udmurtlang.learn.feature.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.udmurtlang.learn.core.designsystem.AppearanceSelection
import org.udmurtlang.learn.core.media.WordSpeaker
import org.udmurtlang.learn.feature.auth.AuthScreen
import org.udmurtlang.learn.feature.learning.TopicListScreen
import org.udmurtlang.learn.feature.learning.WordCardsScreen
import org.udmurtlang.learn.feature.games.GamesHubScreen
import org.udmurtlang.learn.feature.games.GamesHubViewModel
import org.udmurtlang.learn.feature.games.GameRoute
import org.udmurtlang.learn.feature.games.ResultScreen
import org.udmurtlang.learn.feature.menu.MenuScreen
import org.udmurtlang.learn.feature.onboarding.OnboardingScreen
import org.udmurtlang.learn.feature.profile.ProfileScreen
import org.udmurtlang.learn.feature.settings.SettingsScreen
import org.udmurtlang.learn.feature.splash.SplashScreen
import org.udmurtlang.learn.feature.stats.StatsScreen
import org.udmurtlang.learn.feature.wordofday.WordOfDayScreen

private const val NAV_FADE_MS = 155

@Composable
fun AppNavGraph(
    wordSpeaker: WordSpeaker,
    onAppearanceChange: (AppearanceSelection, () -> Unit) -> Unit,
    appearanceChanging: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    val changeAppearance by rememberUpdatedState(onAppearanceChange)
    val changingAppearance by rememberUpdatedState(appearanceChanging)
    DisposableEffect(navController, wordSpeaker) {
        val listener = NavController.OnDestinationChangedListener { _, _, _ -> wordSpeaker.stop() }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clipToBounds(),
        enterTransition = { fadeIn(tween(NAV_FADE_MS)) },
        exitTransition = { fadeOut(tween(NAV_FADE_MS)) },
        popEnterTransition = { fadeIn(tween(NAV_FADE_MS)) },
        popExitTransition = { fadeOut(tween(NAV_FADE_MS)) },
        predictivePopEnterTransition = { fadeIn(tween(NAV_FADE_MS)) },
        predictivePopExitTransition = { fadeOut(tween(NAV_FADE_MS)) },
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = { route -> navController.navigate(route) { popUpTo(Routes.SPLASH) { inclusive = true } } })
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(Routes.AUTH) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                },
            )
        }
        composable(Routes.AUTH) {
            AuthScreen(onAuthenticated = {
                navController.navigate(Routes.MENU) { popUpTo(Routes.AUTH) { inclusive = true } }
            })
        }
        composable(Routes.MENU) {
            MenuScreen(
                onOpenLearning = dropUnlessResumed { navController.navigate(Routes.TOPICS) },
                onOpenGames = dropUnlessResumed { navController.navigate(Routes.GAMES) },
                onOpenProfile = dropUnlessResumed { navController.navigate(Routes.PROFILE) },
                onOpenSettings = dropUnlessResumed { navController.navigate(Routes.SETTINGS) },
                onOpenWordOfDay = dropUnlessResumed { navController.navigate(Routes.WORD_OF_DAY) },
            )
        }
        composable(Routes.TOPICS) {
            TopicListScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenTopic = { navController.navigate(Routes.cards(it)) },
            )
        }
        composable(
            Routes.CARDS,
            arguments = listOf(navArgument("topicId") { type = NavType.StringType }),
        ) {
            WordCardsScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable(Routes.GAMES) {
            val games: GamesHubViewModel = hiltViewModel()
            val stars by games.starsByGame.collectAsStateWithLifecycle()
            GamesHubScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenGame = { navController.navigate(Routes.game(it)) },
                starsByGame = stars,
            )
        }
        composable(
            Routes.GAME,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("missed") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { gameEntry ->
            GameRoute(
                slug = gameEntry.arguments?.getString("slug").orEmpty(),
                isReview = !gameEntry.arguments?.getString("missed").isNullOrBlank(),
                onFinished = { result ->
                    if (navController.currentBackStackEntry == gameEntry) {
                        navController.navigate(Routes.result(result)) {
                            popUpTo(Routes.GAMES)
                        }
                    }
                },
                onBack = dropUnlessResumed { navController.popBackStack() },
                onSpeak = wordSpeaker::speak,
            )
        }
        composable(
            Routes.RESULT,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("score") { type = NavType.IntType },
                navArgument("correct") { type = NavType.IntType },
                navArgument("total") { type = NavType.IntType },
                navArgument("missed") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("review") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) {
            ResultScreen(
                onReviewMistakes = { slug, missed ->
                    navController.navigate(Routes.game(slug, missed)) { popUpTo(Routes.GAMES) }
                },
                onPlayAgain = { slug ->
                    navController.navigate(Routes.game(slug)) { popUpTo(Routes.GAMES) }
                },
                onBack = dropUnlessResumed { navController.popBackStack(Routes.GAMES, inclusive = false) },
                onToMenu = dropUnlessResumed { navController.popBackStack(Routes.MENU, inclusive = false) },
            )
        }
        composable(Routes.STATS) {
            StatsScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable(Routes.REPORT) {
            // Route retained for navigation state saved by older versions.
            LaunchedEffect(Unit) {
                navController.navigate(Routes.STATS) {
                    popUpTo(Routes.REPORT) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenStats = { navController.navigate(Routes.STATS) },
                onLoggedOut = {
                    navController.navigate(Routes.AUTH) { popUpTo(0) { inclusive = true } }
                },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onAppearanceChange = { selection, apply -> changeAppearance(selection, apply) },
                appearanceChanging = changingAppearance,
            )
        }
        composable(Routes.WORD_OF_DAY) {
            WordOfDayScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenTopic = { navController.navigate(Routes.cards(it)) { launchSingleTop = true } },
            )
        }
    }
}
