package com.m57.hermescontrol.ui.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.m57.hermescontrol.theme.phoneEntrance as themeEntrance

// Retain the original import for landing and full-bleed chat.
@Composable
internal fun Modifier.phoneEntrance(step: Int = 0): Modifier = themeEntrance(step)
