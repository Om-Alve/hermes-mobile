package com.m57.hermescontrol.ui.chat

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m57.hermescontrol.R
import com.m57.hermescontrol.applock.AlertDialog
import com.m57.hermescontrol.profilelock.ProfileLock
import com.m57.hermescontrol.ui.common.ExpressiveTextButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal fun ChatUiState.canChangeChat(
    target: ChatUiState,
    locked: Boolean,
) = !locked && isConnected && !isAgentTyping && !isMainTurnBusy && !isSending && !isLoading &&
    currentSessionId != null && currentSessionId == target.currentSessionId &&
    composerGeneration == target.composerGeneration && composerScope == target.composerScope

internal class PhoneChatAction {
    private val running = MutableStateFlow(false)
    val busy = running.asStateFlow()

    suspend fun run(
        delete: Boolean,
        allowed: () -> Boolean,
        remove: suspend () -> Boolean,
        reset: () -> Unit,
        finished: (Boolean) -> Unit,
    ) {
        if (!allowed() || !running.compareAndSet(false, true)) return
        try {
            val success = !delete || remove()
            if (success) reset()
            finished(success)
        } finally {
            running.value = false
        }
    }
}

@Composable
internal fun PhoneChatActions(
    chat: ChatViewModel,
    state: ChatUiState,
    bot: PhoneBot,
    menu: Boolean,
    onChanged: (Boolean) -> Unit,
) {
    val policy by ProfileLock.state.collectAsStateWithLifecycle()
    if (policy.locked || state.composerScope?.activeProfileId != bot.profile.name) return
    val busy by chat.changingChat.collectAsStateWithLifecycle()
    var choice by remember(state.composerGeneration) { mutableStateOf<Boolean?>(null) }
    var failed by remember(choice) { mutableStateOf(false) }
    val enabled = !busy && state.canChangeChat(state, policy.locked)
    val error = MaterialTheme.colorScheme.error
    for (delete in listOf(false, true)) {
        val label = stringResource(if (delete) R.string.phone_delete_chat else R.string.phone_clear_chat)
        val content = @Composable {
            Text(label, color = if (delete && enabled) error else androidx.compose.material3.LocalContentColor.current)
        }
        val modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        if (menu) {
            DropdownMenuItem(text = content, onClick = { choice = delete }, enabled = enabled, modifier = modifier)
        } else {
            ExpressiveTextButton(onClick = { choice = delete }, enabled = enabled, modifier = modifier) { content() }
        }
    }
    if (state.isAgentTyping || state.isMainTurnBusy || state.isSending) {
        Text(stringResource(R.string.phone_wait_turn), Modifier.padding(16.dp))
    }
    val delete = choice ?: return
    val dismiss = { if (!busy) choice = null }
    AlertDialog(
        onDismissRequest = dismiss,
        title = {
            Text(
                stringResource(if (delete) R.string.phone_delete_title else R.string.phone_clear_title, bot.name),
            )
        },
        text = {
            Text(
                stringResource(if (delete) R.string.phone_delete_body else R.string.phone_clear_body, bot.name) +
                    if (failed) "\n\n" + stringResource(R.string.phone_delete_failed) else "",
            )
        },
        confirmButton = {
            ExpressiveTextButton(
                enabled = enabled,
                onClick = {
                    chat.changePhoneChat(state, delete) { success ->
                        failed = !success
                        if (success) {
                            choice = null
                            onChanged(delete)
                        }
                    }
                },
            ) {
                Text(
                    stringResource(if (delete) R.string.action_delete else R.string.action_clear),
                    color = if (delete) error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = dismiss, enabled = !busy) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
