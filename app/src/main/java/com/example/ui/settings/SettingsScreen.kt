package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PickMode
import com.example.data.SubjectPresets
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberSpotlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateOutlineSubtle
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealFocus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var classNameDraft by remember(settings.className) { mutableStateOf(settings.className) }
    val timerOptions = remember { listOf(30, 45, 60, 90, 120) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Class & Subject Section
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_class),
                    icon = Icons.Rounded.School
                ) {
                    OutlinedTextField(
                        value = classNameDraft,
                        onValueChange = {
                            classNameDraft = it
                            viewModel.updateClassName(it)
                        },
                        label = { Text(stringResource(R.string.settings_class_name)) },
                        placeholder = { Text(stringResource(R.string.settings_class_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberSpotlight,
                            unfocusedBorderColor = SlateOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_class_name_input")
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.settings_subject),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SubjectPresets.all.forEach { subject ->
                            FilterChip(
                                selected = settings.subject == subject,
                                onClick = { viewModel.updateSubject(subject) },
                                label = { Text(subject) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberContainer,
                                    selectedLabelColor = AmberOnContainer
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            // Picker Behavior Section
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_picker),
                    icon = Icons.Rounded.Casino
                ) {
                    Text(
                        text = stringResource(R.string.settings_pick_mode),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.pickMode == PickMode.SINGLE,
                            onClick = { viewModel.updatePickMode(PickMode.SINGLE) },
                            label = { Text(stringResource(R.string.mode_single)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberOnContainer,
                                selectedLeadingIconColor = AmberBright
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                        FilterChip(
                            selected = settings.pickMode == PickMode.PAIR,
                            onClick = { viewModel.updatePickMode(PickMode.PAIR) },
                            label = { Text(stringResource(R.string.mode_pair)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberOnContainer,
                                selectedLeadingIconColor = AmberBright
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }

                    HorizontalDivider(
                        color = SlateOutlineSubtle,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    SettingsToggleRow(
                        icon = Icons.Rounded.Shuffle,
                        title = stringResource(R.string.settings_no_repeat_title),
                        description = stringResource(R.string.settings_no_repeat_desc),
                        checked = settings.noRepeatInRound,
                        onCheckedChange = viewModel::updateNoRepeat,
                        testTag = "toggle_no_repeat"
                    )
                    HorizontalDivider(
                        color = SlateOutlineSubtle,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.Casino,
                        title = stringResource(R.string.settings_roulette_title),
                        description = stringResource(R.string.settings_roulette_desc),
                        checked = settings.enableRoulette,
                        onCheckedChange = viewModel::updateRoulette,
                        testTag = "toggle_roulette"
                    )
                    HorizontalDivider(
                        color = SlateOutlineSubtle,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.settings_haptic_title),
                        description = stringResource(R.string.settings_haptic_desc),
                        checked = settings.enableHaptics,
                        onCheckedChange = viewModel::updateHaptics,
                        testTag = "toggle_haptics"
                    )
                    HorizontalDivider(
                        color = SlateOutlineSubtle,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.settings_auto_question_title),
                        description = stringResource(R.string.settings_auto_question_desc),
                        checked = settings.autoWarmupQuestion,
                        onCheckedChange = viewModel::updateAutoWarmup,
                        testTag = "toggle_auto_warmup"
                    )
                }
            }

            // Timer Duration Section
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_timer_label),
                    icon = Icons.Rounded.Timer
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        timerOptions.forEach { seconds ->
                            FilterChip(
                                selected = settings.timerSeconds == seconds,
                                onClick = { viewModel.updateTimerSeconds(seconds) },
                                label = { Text("${seconds}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberContainer,
                                    selectedLabelColor = AmberOnContainer
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            // Privacy Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, TealFocus.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = TealFocus,
                            modifier = Modifier.size(22.dp).padding(top = 2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.settings_section_privacy),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_privacy_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AmberSpotlight,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) AmberBright else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianNight,
                checkedTrackColor = AmberSpotlight,
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
