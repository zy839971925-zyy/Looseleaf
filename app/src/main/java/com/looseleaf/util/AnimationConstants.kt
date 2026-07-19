package com.looseleaf.util

/**
 * iOS-standard animation constants — spring curves, card stack, and duration tokens.
 */
object AnimationConstants {

    // Page transitions
    const val NAVIGATION_ENTER_DURATION = 400
    const val NAVIGATION_EXIT_DURATION = 350
    const val NAVIGATION_POP_ENTER_DURATION = 300
    const val NAVIGATION_POP_EXIT_DURATION = 400

    // Card stack (iOS-style overlapping cards)
    const val CARD_STACK_RADIUS = 16f
    const val CARD_STACK_SCALE_FACTOR = 0.06f
    const val CARD_STACK_SCALE = 0.06f           // kept for backward compatibility
    const val CARD_STACK_OFFSET_DP = 32f
    const val CARD_STACK_TRANSLATION_X = 32f     // kept for backward compatibility
    const val CARD_STACK_ROTATION = 3f
    const val CARD_STACK_ALPHA_STEP = 0.15f
    const val CARD_STACK_WIDTH_FRACTION = 0.72f
    const val CARD_STACK_ITEM_SPACING_DP = 12f
    const val CARD_STACK_MAX_DISTANCE = 2f

    // iOS spring curves
    const val SPRING_STIFFNESS = 300f
    const val SPRING_DAMPING = 7f
    const val SPRING_STIFFNESS_LOW = 200f
    const val SPRING_DAMPING_LOW = 5f

    // Durations (ms)
    const val FADE_DURATION = 250
    const val MICRO_DURATION = 150
    const val DEFAULT_DURATION = 250
    const val FAST_DURATION = 150
    const val SHORT_MOTION_MS = 180
    const val LONG_MOTION_MS = 400
    const val PROGRESS_ANIMATION_DURATION = 600
}
