package com.m57.hermescontrol.ui.chat

import android.animation.ValueAnimator
import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.m57.hermescontrol.data.local.AuthManager
import com.m57.hermescontrol.theme.CatCoats
import com.m57.hermescontrol.theme.CatSparkle
import com.m57.hermescontrol.theme.CatWave
import com.m57.hermescontrol.theme.CatZ
import com.m57.hermescontrol.theme.MessengerTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

internal enum class MascotState(
    val cycle: Int,
) {
    Still(0),
    Idle(6000),
    Working(1400),
    Listening(2200),
    Offline(3000),
    Happy(1600),
}

/** The winged cat that belongs to the default bot. */
internal const val HERMES_CAT = 0

/** Cats shared out between the other bots. */
internal val CAT_COUNT = CatCoats.size - 1

/** The cat a bot would like: fixed per profile name, moved along by the local shuffle [variant]. */
internal fun preferredCat(
    profile: String,
    variant: Int,
): Int =
    if (profile ==
        AuthManager.DEFAULT_PROFILE_ID
    ) {
        HERMES_CAT
    } else {
        1 + (profile.hashCode() + variant).mod(CAT_COUNT)
    }

/**
 * Gives each bot its preferred cat unless another bot already has it, in which case it takes the next
 * free one. Bots are settled in name order so the result doesn't depend on how the list is sorted,
 * and a bot only shares a cat once every cat is taken.
 */
internal fun assignCats(variants: Map<String, Int>): Map<String, Int> {
    val taken = mutableSetOf<Int>()
    return variants.keys.sorted().associateWith { profile ->
        val preferred = preferredCat(profile, variants.getValue(profile))
        if (preferred == HERMES_CAT) return@associateWith HERMES_CAT
        val cat =
            (0 until CAT_COUNT)
                .map { 1 + (preferred - 1 + it).mod(CAT_COUNT) }
                .firstOrNull { it !in taken } ?: preferred
        cat.also { taken += it }
    }
}

/**
 * The cat a new bot gets when its name gives [profile] and Shuffle was pressed [shuffles] times: its
 * preferred cat if free, then the free cats in turn. Returns the cat and the shuffle offset to store
 * so the list shows the same cat once the bot exists.
 */
internal fun newBotCat(
    profile: String,
    shuffles: Int,
    taken: Collection<Int>,
): Pair<Int, Int> {
    val preferred = preferredCat(profile, 0)
    if (preferred == HERMES_CAT) return HERMES_CAT to 0
    val all = (1..CAT_COUNT).toList()
    val free = all.filter { it !in taken }.ifEmpty { all }
    val start = (0 until CAT_COUNT).map { 1 + (preferred - 1 + it).mod(CAT_COUNT) }.first { it in free }
    val cat = free[(free.indexOf(start) + shuffles).mod(free.size)]
    return cat to (cat - preferred).mod(CAT_COUNT)
}

private object CatArt {
    // A four-point sparkle centred on the origin, drawn beside the head while the bot works.
    val sparkle =
        Path().apply {
            moveTo(0f, -5.5f)
            quadraticTo(1.1f, -1.1f, 5.5f, 0f)
            quadraticTo(1.1f, 1.1f, 0f, 5.5f)
            quadraticTo(-1.1f, 1.1f, -5.5f, 0f)
            quadraticTo(-1.1f, -1.1f, 0f, -5.5f)
            close()
        }

    // A little "z" glyph, drawn from its top-left corner.
    val zGlyph =
        Path().apply {
            moveTo(0f, 0f)
            lineTo(7f, 0f)
            lineTo(0f, 11f)
            lineTo(7f, 11f)
        }

    val zStroke = Stroke(width = 2.2f, cap = StrokeCap.Round)
    val waveStroke = Stroke(width = 1.5f, cap = StrokeCap.Round)
}

/**
 * A bot's cat. [cat] comes from [assignCats] or [newBotCat]. Idle cats breathe and blink, working
 * cats bob and twinkle, listening cats prick their ears, and offline cats doze under a
 * drifting "z". Nothing moves when animations are off or the screen isn't in front. [phaseOverride]
 * pins the loop to one phase, for previews only.
 */
@Composable
internal fun PhoneMascot(
    cat: Int,
    name: String,
    state: MascotState,
    modifier: Modifier,
    phaseOverride: Float? = null,
) {
    val coat = CatCoats[cat.mod(CatCoats.size)]
    val open = ImageBitmap.imageResource(coat.open)
    val closed = ImageBitmap.imageResource(coat.closed)
    val seed = remember(cat, name) { phaseSeed(cat, name) }
    val blink = remember(cat, name) { blinkTimes(cat, name) }
    val resumed =
        LocalLifecycleOwner.current.lifecycle
            .currentStateAsState()
            .value == Lifecycle.State.RESUMED
    val animating = state.cycle > 0 && resumed && ValueAnimator.areAnimatorsEnabled()
    val phase =
        if (animating) {
            rememberInfiniteTransition(label = "cat").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(tween(state.cycle, easing = LinearEasing), RepeatMode.Restart),
                label = "cat phase",
            )
        } else {
            null
        }

    fun progress() = phaseOverride ?: phase?.let { (it.value + seed) % 1f } ?: 0f

    Canvas(
        modifier
            .graphicsLayer {
                alpha = if (state == MascotState.Offline) 0.55f else 1f
                transformOrigin = TransformOrigin(0.5f, 0.9f)
                val p = progress()
                val wave = sin(p * 2f * PI.toFloat())
                when (state) {
                    MascotState.Idle -> {
                        scaleY = 1f + 0.018f * sin(p * 4f * PI.toFloat())
                        rotationZ = spike(p, 0.2f, 0.08f) * 2.4f
                    }

                    MascotState.Working -> {
                        translationY = -abs(wave) * size.height * 0.025f
                        rotationZ = wave * 1.2f
                    }

                    MascotState.Listening -> {
                        scaleY = 1.035f + wave * 0.015f
                        rotationZ = 4f + wave * 1.5f
                    }

                    MascotState.Happy -> {
                        translationY = -abs(wave) * size.height * 0.04f
                    }

                    else -> {
                        Unit
                    }
                }
            }.semantics { contentDescription = name },
    ) {
        val p = progress()
        val asleep = state == MascotState.Offline || (state == MascotState.Idle && blink.any { abs(p - it) < 0.012f })
        val side = size.minDimension.toInt()
        drawImage(
            image = if (asleep) closed else open,
            dstOffset = IntOffset((size.width.toInt() - side) / 2, (size.height.toInt() - side) / 2),
            dstSize = IntSize(side, side),
            filterQuality = FilterQuality.Medium,
        )
        val unit = size.minDimension / 100f
        translate((size.width - side) / 2f, (size.height - side) / 2f) {
            scale(unit, unit, pivot = Offset.Zero) {
                val wave = sin(p * 2f * PI.toFloat())
                when (state) {
                    MascotState.Working -> drawSparkles(CatArt, wave)
                    MascotState.Listening -> drawSoundWave(CatArt, wave)
                    MascotState.Offline -> drawZs(CatArt, p)
                    else -> Unit
                }
            }
        }
    }
}

/** A short bump inside a looping phase: 1 at [at], falling to 0 over [width] either side. */
private fun spike(
    p: Float,
    at: Float,
    width: Float,
) = (1f - abs(p - at) / width).coerceAtLeast(0f)

/** A stable per-bot seed so cats in a list don't blink or breathe in unison. */
private fun mascotSeed(
    cat: Int,
    name: String,
): Long = cat.toLong() * 0x9E3779B1L xor name.hashCode().toLong() * 0x5DEECE66DL

private fun phaseSeed(
    cat: Int,
    name: String,
): Float = ((mascotSeed(cat, name).ushr(11) and 0xFFFF) / 65536f)

/** Two or three blink times per idle loop, irregular but with a minimum gap so they stay calm. */
private fun blinkTimes(
    cat: Int,
    name: String,
): FloatArray {
    val random = Random(mascotSeed(cat, name) xor 0x123456789L)
    val count = 2 + random.nextInt(2)
    // One blink in each equal slot of the loop, placed randomly inside it. Slots keep blinks apart without
    // retrying, so no seed can stall here (a retry loop could spin forever once an early blink fell late).
    val slot = 0.76f / count
    return FloatArray(count) { 0.12f + slot * it + slot * (0.1f + random.nextFloat() * 0.6f) }
}

private fun DrawScope.drawSparkles(
    art: CatArt,
    wave: Float,
) {
    val twinkle = 0.4f + 0.6f * (0.5f + 0.5f * wave)
    translate(91f, 18f) {
        rotate(18f * wave, pivot = Offset.Zero) { drawPath(art.sparkle, CatSparkle, alpha = twinkle) }
    }
    translate(10f, 15f) {
        rotate(-18f * wave, pivot = Offset.Zero) { drawPath(art.sparkle, CatSparkle, alpha = 1f - twinkle) }
    }
}

private fun DrawScope.drawSoundWave(
    art: CatArt,
    wave: Float,
) {
    val pulse = 0.5f + 0.5f * wave
    drawArc(
        CatWave,
        startAngle = -50f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(78f, 2f),
        size = Size(20f, 20f),
        alpha = 0.25f + 0.55f * pulse,
        style = art.waveStroke,
    )
    drawArc(
        CatWave,
        startAngle = -50f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(83f, 7f),
        size = Size(13f, 13f),
        alpha = 0.25f + 0.55f * (1f - pulse),
        style = art.waveStroke,
    )
}

private fun DrawScope.drawZs(
    art: CatArt,
    p: Float,
) {
    // Two "z"s half a loop apart so one is always drifting up while the other fades in.
    for (k in 0..1) {
        val t = (p + k * 0.5f) % 1f
        val alpha = (1f - t) * (if (k == 0) 0.6f else 0.45f)
        val x = 74f + k * 12f + 3f * sin((p + k * 0.5f) * 2f * PI.toFloat())
        val y = 23f - t * 21f
        val s = if (k == 0) 1f else 0.72f
        translate(x, y) {
            scale(s, s, pivot = Offset.Zero) {
                drawPath(art.zGlyph, CatZ, alpha = alpha, style = art.zStroke)
            }
        }
    }
}

@Preview(name = "Day", widthDp = 440, heightDp = 980)
@Preview(name = "Night", widthDp = 440, heightDp = 980, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MascotsPreview() {
    MessengerTheme {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val states =
                    listOf(
                        MascotState.Still,
                        MascotState.Working,
                        MascotState.Listening,
                        MascotState.Offline,
                        MascotState.Happy,
                    )
                Row(Modifier.fillMaxWidth()) {
                    states.forEach { Text(it.name, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall) }
                }
                for (cat in CatCoats.indices) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        states.forEach { state ->
                            Column(Modifier.weight(1f)) { PhoneMascot(cat, "Cat $cat", state, Modifier.size(64.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Day", widthDp = 460, heightDp = 900)
@Preview(name = "Night", widthDp = 460, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MascotSizePreview() {
    MessengerTheme {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (size in intArrayOf(28, 56, 120)) {
                    Text("$size dp", style = MaterialTheme.typography.labelSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val columns = if (size == 120) 3 else 5
                        val rows =
                            listOf(
                                Triple("still", MascotState.Still, 0f),
                                Triple("blink", MascotState.Idle, blinkTimes(0, "blink").first()),
                                Triple("work", MascotState.Working, 0.35f),
                                Triple("listen", MascotState.Listening, 0.5f),
                                Triple("sleep", MascotState.Offline, 0.4f),
                                Triple("happy", MascotState.Happy, 0.25f),
                            )
                        for (i in 0 until columns) {
                            val (label, state, phase) = rows[i]
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                PhoneMascot(0, label, state, Modifier.size(size.dp), phaseOverride = phase)
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
