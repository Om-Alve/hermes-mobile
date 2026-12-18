@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.m57.hermescontrol.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.m57.hermescontrol.R
import com.m57.hermescontrol.theme.Motion
import com.m57.hermescontrol.ui.chat.display.LocalOpenScreen
import kotlinx.coroutines.delay
import com.m57.hermescontrol.ui.common.ExpressiveButton as Button

/** Only settled assistant messages can offer draft editing. Gateway requests remain read-only here. */
@Composable
internal fun ReplyCardContent(
    card: ReplyCard,
    onDraft: ((String) -> Unit)? = null,
    query: String = "",
    landing: SearchLanding? = null,
) {
    key(card) {
        var answers by rememberSaveable {
            val initial =
                card.blocks
                    .mapIndexedNotNull { index, block ->
                        if (block is ReplyBlock.Field) index to block.initial else null
                    }.toMap()
            mutableStateOf(initial)
        }
        val type = MaterialTheme.typography
        val colors = MaterialTheme.colorScheme
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(card.title, style = type.titleLarge, fontWeight = FontWeight.SemiBold)
            HorizontalDivider()
            card.blocks.forEachIndexed { index, block ->
                val target = landing?.takeIf { it.block == index }
                val detailOffset =
                    if (block is ReplyBlock.Details && target != null) {
                        (target.range.first - block.label.length - 1).takeIf { it in block.text.indices }
                    } else {
                        null
                    }
                val requester = remember { BringIntoViewRequester() }
                LaunchedEffect(target) {
                    if (target != null && !target.positioned && detailOffset == null) {
                        androidx.compose.runtime.withFrameNanos { }
                        requester.bringIntoView()
                        target.positioned = true
                    }
                }
                Column(Modifier.fillMaxWidth().bringIntoViewRequester(requester)) {
                    when (block) {
                        ReplyBlock.Screen -> {
                            val open = LocalOpenScreen.current
                            if (open != null) {
                                Button(onClick = open, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.phone_screen))
                                }
                            }
                        }

                        is ReplyBlock.Heading -> {
                            Text(block.text, style = type.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        is ReplyBlock.Paragraph -> {
                            Text(block.text, style = type.bodyLarge)
                        }

                        is ReplyBlock.Fact -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    block.label,
                                    Modifier.weight(.40f),
                                    colors.onSurfaceVariant,
                                    style = type.bodyMedium,
                                )
                                Text(
                                    block.value,
                                    Modifier.weight(.60f),
                                    textAlign = TextAlign.End,
                                    style = type.bodyMedium,
                                )
                            }
                        }

                        is ReplyBlock.Metric -> {
                            Column {
                                Text(block.label, color = colors.onSurfaceVariant, style = type.bodyMedium)
                                Text(block.value, style = type.headlineMedium)
                            }
                        }

                        is ReplyBlock.Event -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(block.time, Modifier.weight(.32f), style = type.titleMedium)
                                Box(
                                    Modifier
                                        .padding(
                                            top = 8.dp,
                                        ).size(7.dp)
                                        .background(colors.onSurfaceVariant, CircleShape),
                                )
                                Text(block.text, Modifier.weight(.68f), style = type.bodyLarge)
                            }
                        }

                        is ReplyBlock.Details -> {
                            var expanded by rememberSaveable { mutableStateOf(false) }
                            LaunchedEffect(target) { if (target != null && !target.positioned) expanded = true }
                            val open = expanded || (query.isNotBlank() && block.text.contains(query, ignoreCase = true))
                            val rotation by animateFloatAsState(
                                if (open) 180f else 0f,
                                Motion.nudge(),
                                label = "details",
                            )
                            val description =
                                stringResource(
                                    if (open) {
                                        R.string.analytics_details_expanded
                                    } else {
                                        R.string.analytics_details_collapsed
                                    },
                                )
                            Column {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .semantics { stateDescription = description }
                                        .clickable { expanded = !expanded }
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(block.label, Modifier.weight(1f), style = type.titleMedium)
                                    Icon(
                                        Icons.Default.ExpandMore,
                                        null,
                                        Modifier.graphicsLayer { rotationZ = rotation },
                                    )
                                }
                                if (open && target != null && detailOffset != null) {
                                    val wordRequester = remember { BringIntoViewRequester() }
                                    var bounds by remember(
                                        target,
                                    ) { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
                                    Text(
                                        block.text,
                                        Modifier.bringIntoViewRequester(wordRequester),
                                        style = type.bodyMedium,
                                        onTextLayout = { bounds = it.getBoundingBox(detailOffset) },
                                    )
                                    LaunchedEffect(bounds, target) {
                                        if (bounds != null && !target.positioned) {
                                            wordRequester.bringIntoView(bounds)
                                            target.positioned = true
                                        }
                                    }
                                } else {
                                    AnimatedVisibility(
                                        visible = open,
                                        enter = expandVertically(Motion.nudge()) + fadeIn(Motion.quick()),
                                        exit = shrinkVertically(Motion.nudge()) + fadeOut(Motion.quick()),
                                    ) { Text(block.text, style = type.bodyMedium) }
                                }
                            }
                        }

                        is ReplyBlock.Bars -> {
                            ComparisonBars(block)
                        }

                        is ReplyBlock.Choice -> {
                            if (onDraft == null) {
                                Text(block.words().joinToString("\n"))
                            } else {
                                ChoiceInput(block, answers[index].orEmpty()) { value ->
                                    answers = answers + (index to value)
                                }
                            }
                        }

                        is ReplyBlock.Field -> {
                            if (onDraft == null) {
                                Text(block.words().joinToString("\n"))
                            } else {
                                OutlinedTextField(
                                    value = answers[index].orEmpty(),
                                    onValueChange = { if (it.length <= 2000) answers = answers + (index to it) },
                                    label = { Text(block.label) },
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 6,
                                )
                            }
                        }
                    }
                }
            }
            if (onDraft != null && card.blocks.any { it is ReplyBlock.Choice || it is ReplyBlock.Field }) {
                val draft = card.draft(answers)
                var lastAdded by rememberSaveable { mutableStateOf<String?>(null) }
                var acknowledged by remember(answers) { mutableStateOf(false) }
                if (acknowledged) {
                    LaunchedEffect(answers) {
                        delay(1800)
                        acknowledged = false
                    }
                }
                Button(
                    onClick = {
                        if (draft != lastAdded) {
                            lastAdded = draft
                            acknowledged = true
                            onDraft(draft)
                        }
                    },
                    enabled = draft.isNotBlank() && draft != lastAdded,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(if (acknowledged) R.string.phone_card_added else R.string.phone_card_add)) }
            }
        }
    }
}

@Composable
private fun ChoiceInput(
    block: ReplyBlock.Choice,
    answer: String,
    onChange: (String) -> Unit,
) {
    val selected = remember(answer) { answer.lines().toSet() }
    Column(if (block.multiple) Modifier else Modifier.selectableGroup()) {
        Text(block.label, style = MaterialTheme.typography.titleMedium)
        block.options.forEach { option ->
            val checked = option in selected
            val highlight by animateColorAsState(
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (checked) 0.07f else 0f),
                animationSpec = Motion.quick(),
                label = "choice",
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(highlight)
                    .then(
                        if (block.multiple) {
                            Modifier.toggleable(checked, role = Role.Checkbox) { enabled ->
                                val updated = if (enabled) selected + option else selected - option
                                onChange(block.options.filter { it in updated }.joinToString("\n"))
                            }
                        } else {
                            Modifier.selectable(checked, role = Role.RadioButton) {
                                if (!checked) onChange(option)
                            }
                        },
                    ).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (block.multiple) Checkbox(checked, onCheckedChange = null) else RadioButton(checked, onClick = null)
                Text(option, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun ComparisonBars(block: ReplyBlock.Bars) {
    val maximum = block.points.maxOf { it.value }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        block.points.forEach { point ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(point.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(point.value.toString().removeSuffix(".0"), style = MaterialTheme.typography.labelLarge)
            }
            val fraction = if (maximum == 0.0) 0f else (point.value / maximum).toFloat()
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(
                        7.dp,
                    ).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(
                            fraction,
                        ).height(7.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
    }
}
