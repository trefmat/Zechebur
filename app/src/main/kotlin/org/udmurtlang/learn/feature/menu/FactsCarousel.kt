package org.udmurtlang.learn.feature.menu

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.udmurtlang.learn.R
import org.udmurtlang.learn.core.designsystem.components.FactBubble

private val factPages = listOf(
    R.string.fact_1,
    R.string.fact_2,
    R.string.fact_3,
    R.string.fact_4,
    R.string.fact_5,
    R.string.fact_6,
    R.string.fact_7,
    R.string.fact_8,
    R.string.fact_9,
    R.string.fact_10,
    R.string.fact_11,
    R.string.fact_12,
    R.string.fact_13,
    R.string.fact_14,
)
private val firstFactPage = Int.MAX_VALUE / 2 / factPages.size * factPages.size

@Composable
fun FactsCarousel(modifier: Modifier = Modifier) {
    val pager = rememberPagerState(initialPage = firstFactPage) { Int.MAX_VALUE }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val accessibility = LocalAccessibilityManager.current
    var autoplay by rememberSaveable { mutableStateOf(true) }
    val page = pager.settledPage
    val current = stringResource(factPages[page % factPages.size])
    val readingTime = (current.length * 85L + 5_000L).coerceAtLeast(12_000L)
    val pause = accessibility?.calculateRecommendedTimeoutMillis(readingTime, containsText = true) ?: readingTime

    LaunchedEffect(lifecycle, autoplay, page, pause, pager.isScrollInProgress) {
        if (autoplay && !pager.isScrollInProgress) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(pause)
                scope.launch {
                    pager.animateScrollToPage((page + 1).coerceAtMost(pager.pageCount - 1), animationSpec = tween(230))
                }
            }
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.facts_title),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { autoplay = !autoplay }) {
                Icon(
                    if (autoplay) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    stringResource(if (autoplay) R.string.facts_pause else R.string.facts_play),
                )
            }
        }
        HorizontalPager(
            state = pager,
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth(),
        ) { factPage ->
            FactBubble(
                text = stringResource(factPages[factPage % factPages.size]),
                modifier = Modifier.heightIn(min = 128.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                scope.launch { pager.animateScrollToPage((pager.targetPage - 1).coerceAtLeast(0), animationSpec = tween(230)) }
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.back))
            }
            Text("${page % factPages.size + 1} / ${factPages.size}", style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = {
                scope.launch {
                    pager.animateScrollToPage((pager.targetPage + 1).coerceAtMost(pager.pageCount - 1), animationSpec = tween(230))
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next))
            }
        }
    }
}
