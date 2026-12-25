package com.example.ui.picker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PickStatus
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberSpotlight
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.SlateContainerHigh
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealFocus

@Composable
fun WinnerResultCard(
    uiState: PickerUiState,
    onReroll: () -> Unit,
    onResetRound: () -> Unit,
    onNewPhoto: () -> Unit,
    onGenerateWarmup: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSavePick: (name: String, status: PickStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    val winners = uiState.selectedPeople
    val totalPeople = uiState.detectionResult?.people?.size ?: winners.size
    val isPair = winners.size > 1
    val allCalledInRound = uiState.pickedIdsInRound.size >= totalPeople && totalPeople > 1

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = SlateSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, AmberSpotlight.copy(alpha = 0.28f)),
        tonalElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drag handle visual accent
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SlateOutline)
            )

            // Top badge + round progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AmberContainer,
                    border = BorderStroke(1.dp, AmberSpotlight.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AmberBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isPair) {
                                stringResource(R.string.result_pair_badge)
                            } else {
                                stringResource(R.string.result_picked_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberOnContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (totalPeople > 1) {
                    Text(
                        text = stringResource(
                            R.string.result_round_progress,
                            uiState.pickedIdsInRound.size,
                            totalPeople
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Picked person(s) row with cropped close-up portrait
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                winners.forEach { winner ->
                    WinnerPersonRow(winner = winner)
                }
            }

            // Callout message from AI
            val callout = uiState.detectionResult?.calloutMessage
            if (!callout.isNullOrBlank()) {
                Text(
                    text = "“$callout”",
                    style = MaterialTheme.typography.bodySmall,
                    color = TealFocus,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Timer bar + controls
            TimerStrip(
                remainingSeconds = uiState.timerRemainingSeconds,
                totalSeconds = uiState.timerTotalSeconds,
                isRunning = uiState.isTimerRunning,
                onToggle = onToggleTimer,
                onReset = onResetTimer
            )

            // AI warm-up question section
            WarmupQuestionBlock(
                question = uiState.warmupQuestion,
                isLoading = uiState.isLoadingWarmup,
                errorMessage = uiState.warmupError,
                onGenerate = onGenerateWarmup
            )

            // Primary actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = if (allCalledInRound) onResetRound else onReroll,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberSpotlight,
                        contentColor = ObsidianNight
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("reroll_button")
                ) {
                    Icon(
                        imageVector = if (allCalledInRound) Icons.Rounded.RestartAlt else Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (allCalledInRound) {
                            stringResource(R.string.result_reset_round)
                        } else {
                            stringResource(R.string.result_reroll)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    enabled = !uiState.isSavedCurrentPick,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isSavedCurrentPick) EmeraldReady.copy(alpha = 0.6f) else SlateOutline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (uiState.isSavedCurrentPick) EmeraldContainer else SlateContainer,
                        contentColor = if (uiState.isSavedCurrentPick) EmeraldOnContainer else MaterialTheme.colorScheme.onSurface,
                        disabledContainerColor = EmeraldContainer,
                        disabledContentColor = EmeraldOnContainer,
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_pick_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isSavedCurrentPick) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isSavedCurrentPick) {
                            stringResource(R.string.result_saved)
                        } else {
                            stringResource(R.string.result_save)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }

            // Secondary row: New photo + tap hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onNewPhoto,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("new_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.result_new_photo),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (totalPeople > 1) {
                    Text(
                        text = stringResource(R.string.result_tap_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        SavePickDialog(
            defaultLabel = if (winners.size == 1) winners.first().person.label else "",
            isPair = winners.size > 1,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, status ->
                onSavePick(name, status)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun WinnerPersonRow(winner: WinnerDisplayItem) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateContainer,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(AmberSpotlight.copy(alpha = 0.5f), TealFocus.copy(alpha = 0.25f))
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (winner.portrait != null) {
                    Image(
                        bitmap = winner.portrait.asImageBitmap(),
                        contentDescription = winner.person.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = AmberSpotlight,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AmberSpotlight)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "#${winner.person.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianNight,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = winner.person.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = winner.person.appearance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = AmberBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = winner.person.seatPosition,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberOnContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerStrip(
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
) {
    val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formatted = "%02d:%02d".format(minutes, seconds)
    val urgent = remainingSeconds in 1..10

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = if (urgent) CoralError else TealFocus,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (urgent) CoralError else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.testTag("timer_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (isRunning) R.string.result_timer_pause else R.string.result_timer_start
                        ),
                        tint = AmberBright
                    )
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("timer_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.result_timer_reset),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = if (urgent) CoralError else AmberSpotlight,
                trackColor = SlateContainerHigh,
            )
        }
    }
}

@Composable
private fun WarmupQuestionBlock(
    question: String,
    isLoading: Boolean,
    errorMessage: String?,
    onGenerate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (question.isBlank() && !isLoading) {
            OutlinedButton(
                onClick = onGenerate,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TealFocus.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TealFocus),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("warmup_question_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.result_warmup_btn),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        AnimatedVisibility(
            visible = isLoading || question.isNotBlank() || !errorMessage.isNullOrBlank(),
            enter = expandVertically() + fadeIn()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (!errorMessage.isNullOrBlank()) MaterialTheme.colorScheme.errorContainer else SlateContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (!errorMessage.isNullOrBlank()) CoralError.copy(alpha = 0.4f) else TealFocus.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLoading && question.isBlank()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TealFocus
                        )
                        Text(
                            text = stringResource(R.string.result_warmup_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onGenerate) {
                            Text(stringResource(R.string.error_retry))
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = TealFocus,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onGenerate) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.result_warmup_btn),
                                tint = TealFocus,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavePickDialog(
    defaultLabel: String,
    isPair: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, PickStatus) -> Unit,
) {
    var nameInput by remember { mutableStateOf(defaultLabel) }
    var selectedStatus by remember { mutableStateOf(PickStatus.ANSWERED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Text(
                text = if (isPair) "Lưu cặp học sinh" else "Lưu lượt trả bài",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.result_note_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_name_input")
                )
                Text(
                    text = "Trạng thái trả bài",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PickStatus.entries.forEach { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status },
                            label = { Text(status.labelVi) },
                            leadingIcon = if (selectedStatus == status) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberOnContainer,
                                selectedLeadingIconColor = AmberBright
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nameInput, selectedStatus) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberSpotlight,
                    contentColor = ObsidianNight
                ),
                modifier = Modifier.testTag("save_dialog_confirm")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
