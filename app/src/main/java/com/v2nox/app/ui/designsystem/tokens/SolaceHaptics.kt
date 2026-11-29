package com.v2nox.app.ui.designsystem.tokens

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

enum class SolaceHaptics(private val type: HapticFeedbackType) {
    Activate(HapticFeedbackType.Confirm),
    Deactivate(HapticFeedbackType.ToggleOff),
    Select(HapticFeedbackType.SegmentTick);

    fun perform(feedback: HapticFeedback) = feedback.performHapticFeedback(type)
}
