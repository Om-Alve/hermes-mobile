@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.m57.hermescontrol.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

object Motion {
    @Composable
    fun <T> quick() = MaterialTheme.motionScheme.fastEffectsSpec<T>()

    @Composable
    fun <T> reveal() = MaterialTheme.motionScheme.defaultEffectsSpec<T>()

    @Composable
    fun <T> nudge() = MaterialTheme.motionScheme.fastSpatialSpec<T>()

    @Composable
    fun <T> move() = MaterialTheme.motionScheme.defaultSpatialSpec<T>()

    fun <T> enter() = tween<T>(160, easing = FastOutSlowInEasing)

    fun <T> exit() = tween<T>(120, easing = FastOutSlowInEasing)

    val maxRise = 10.dp

    fun staggerMillis(step: Int) = step.coerceIn(0, 3) * 35L

    @Composable
    fun reduced() = LocalInspectionMode.current || !ValueAnimator.areAnimatorsEnabled()
}

val MotionDefaults = Motion

val LocalMotion = staticCompositionLocalOf { Motion }
