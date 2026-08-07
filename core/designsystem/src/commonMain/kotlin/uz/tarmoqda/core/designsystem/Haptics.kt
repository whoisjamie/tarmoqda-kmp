package uz.tarmoqda.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Named haptic moments, so screens ask for "a submission succeeded" rather than picking a raw
 * feedback constant. Keeping the vocabulary small is deliberate — haptics stop meaning anything if
 * every tap buzzes.
 *
 * Compose Multiplatform routes these to the platform generator on both Android and iOS, so no
 * expect/actual is needed.
 */
@Immutable
class TarmoqdaHaptics internal constructor(private val delegate: HapticFeedback) {

    /** A destructive or state-changing switch: bookmark on, filter applied. */
    fun toggleOn() = delegate.performHapticFeedback(HapticFeedbackType.ToggleOn)

    fun toggleOff() = delegate.performHapticFeedback(HapticFeedbackType.ToggleOff)

    /** An action the backend accepted: application submitted, message sent, profile saved. */
    fun success() = delegate.performHapticFeedback(HapticFeedbackType.Confirm)

    /** An action that failed or was refused. */
    fun failure() = delegate.performHapticFeedback(HapticFeedbackType.Reject)

    /** A gesture crossed the point where releasing will do something — e.g. pull-to-refresh. */
    fun threshold() = delegate.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)

    /** A long-press opened a contextual affordance. */
    fun longPress() = delegate.performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun rememberTarmoqdaHaptics(): TarmoqdaHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { TarmoqdaHaptics(feedback) }
}
