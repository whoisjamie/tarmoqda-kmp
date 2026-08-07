package uz.tarmoqda.app

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaIcons
import uz.tarmoqda.core.designsystem.TarmoqdaSizes
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.onboarding_discover_body
import uz.tarmoqda.resources.onboarding_discover_title
import uz.tarmoqda.resources.onboarding_next
import uz.tarmoqda.resources.onboarding_profile_body
import uz.tarmoqda.resources.onboarding_profile_title
import uz.tarmoqda.resources.onboarding_progress_body
import uz.tarmoqda.resources.onboarding_progress_title
import uz.tarmoqda.resources.onboarding_skip
import uz.tarmoqda.resources.onboarding_start
import uz.tarmoqda.resources.onboarding_step

private data class OnboardingSlide(
    val icon: ImageVector,
    val title: StringResource,
    val body: StringResource,
)

private val slides = listOf(
    OnboardingSlide(TarmoqdaIcons.Briefcase, Res.string.onboarding_discover_title, Res.string.onboarding_discover_body),
    OnboardingSlide(TarmoqdaIcons.User, Res.string.onboarding_profile_title, Res.string.onboarding_profile_body),
    OnboardingSlide(TarmoqdaIcons.Checklist, Res.string.onboarding_progress_title, Res.string.onboarding_progress_body),
)

/**
 * Three-slide first-run value proposition, shown after language selection so its copy is already
 * localized — previously the same content appeared above the language picker in English regardless
 * of what the user could read.
 *
 * Each slide corresponds to one of the product's three promises, which previously appeared as three
 * cramped bullet lines on the language screen. Swiping and the Next button drive the same pager, so
 * the control and the gesture can never disagree about which slide is showing.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val lastPage = pagerState.currentPage == slides.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = TarmoqdaSizes.minimumTouchTarget),
            horizontalArrangement = Arrangement.End,
        ) {
            // Skipping is only offered while there is something left to skip.
            if (!lastPage) {
                TextButton(onClick = onFinish) { Text(stringResource(Res.string.onboarding_skip)) }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            val slide = slides[page]
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = TarmoqdaSpacing.lg)
                    .semantics {
                        contentDescription = "${page + 1} / ${slides.size}"
                    },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        modifier = Modifier.padding(TarmoqdaSpacing.lg).size(44.dp),
                    )
                }
                Spacer(Modifier.height(TarmoqdaSpacing.xl))
                Text(
                    text = stringResource(slide.title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(TarmoqdaSpacing.sm))
                Text(
                    text = stringResource(slide.body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(TarmoqdaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageIndicator(
                current = pagerState.currentPage,
                total = slides.size,
                modifier = Modifier.padding(bottom = TarmoqdaSpacing.md),
            )
            TarmoqdaButton(
                text = stringResource(if (lastPage) Res.string.onboarding_start else Res.string.onboarding_next),
                onClick = {
                    if (lastPage) {
                        onFinish()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Progress dots. Announced as a single "step N of M" rather than as three separate decorations,
 * so a screen reader reports position once instead of reading anonymous dots.
 */
@Composable
private fun PageIndicator(current: Int, total: Int, modifier: Modifier = Modifier) {
    val announcement = stringResource(Res.string.onboarding_step, current + 1, total)
    Row(
        modifier.semantics { contentDescription = announcement },
        horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs + 2.dp),
    ) {
        repeat(total) { index ->
            val active = index == current
            val width by animateDpAsState(if (active) 22.dp else 7.dp, label = "indicator")
            Box(
                Modifier
                    .width(width)
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
            )
        }
    }
}
