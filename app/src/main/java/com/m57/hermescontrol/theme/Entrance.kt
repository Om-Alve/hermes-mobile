package com.m57.hermescontrol.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

@Composable
internal fun Modifier.phoneEntrance(step: Int = 0): Modifier {
    if (Motion.reduced()) return this
    val progress = remember { Animatable(0f) }
    val spec = Motion.reveal<Float>()
    LaunchedEffect(progress) {
        val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        delay((Motion.staggerMillis(step) * scale).toLong())
        progress.animateTo(1f, spec)
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = Motion.maxRise.toPx() * (1f - progress.value)
    }
}
