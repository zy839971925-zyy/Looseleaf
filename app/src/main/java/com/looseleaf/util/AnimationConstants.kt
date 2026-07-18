package com.looseleaf.util

/**
 * 动画常量 - 对标 iOS 系统动画参数
 */
object AnimationConstants {

    // 页面转场
    const val NAVIGATION_ENTER_DURATION = 400
    const val NAVIGATION_EXIT_DURATION = 350
    const val NAVIGATION_POP_ENTER_DURATION = 300
    const val NAVIGATION_POP_EXIT_DURATION = 400

    // 卡片堆叠动画
    const val CARD_STACK_RADIUS = 16f
    const val CARD_STACK_SCALE = 0.06f
    const val CARD_STACK_TRANSLATION_X = 32f
    const val CARD_STACK_ROTATION = 3f
    const val CARD_STACK_ALPHA_STEP = 0.15f

    // 弹性弹簧效果
    const val SPRING_STIFFNESS = 300f
    const val SPRING_DAMPING = 7f

    // 通用缓动
    const val DEFAULT_DURATION = 250
    const val FAST_DURATION = 150

    // 进度条动画
    const val PROGRESS_ANIMATION_DURATION = 600
}
