package com.example.ui.picker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PickMode
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberSpotlight
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealFocus
import kotlinx.coroutines.launch

@Composable
fun CameraPickerScreen(
    viewModel: CameraPickerViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val effectivePickMode = uiState.overridePickMode ?: settings.pickMode
    val effectiveNoRepeat = uiState.overrideNoRepeat ?: settings.noRepeatInRound

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var cameraErrorText by remember { mutableStateOf<String?>(null) }
    val captureController = remember { CameraCaptureController() }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onGalleryImageSelected(uri)
        }
    }

    val openPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(Unit) {
        viewModel.hapticEvents.collect { event ->
            when (event) {
                PickerHapticEvent.Tick -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                PickerHapticEvent.Winner -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        when (uiState.phase) {
            PickerPhase.LIVE_CAMERA -> {
                if (hasCameraPermission) {
                    LiveCameraWorkspace(
                        controller = captureController,
                        useFrontCamera = uiState.useFrontCamera,
                        torchEnabled = uiState.torchEnabled,
                        cameraErrorText = cameraErrorText,
                        subject = settings.subject,
                        className = settings.className,
                        pickMode = effectivePickMode,
                        noRepeat = effectiveNoRepeat,
                        onToggleFlash = viewModel::toggleTorch,
                        onFlipCamera = viewModel::toggleCameraFacing,
                        onSelectPickMode = viewModel::setPickMode,
                        onToggleNoRepeat = viewModel::toggleNoRepeat,
                        onOpenGallery = openPhotoPicker,
                        onCameraError = { msg -> cameraErrorText = msg },
                        onShutterClick = {
                            if (cameraErrorText != null) {
                                openPhotoPicker()
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                captureController.capture(
                                    executor = mainExecutor,
                                    onBitmapReady = { bitmap ->
                                        viewModel.onCameraBitmapCaptured(bitmap)
                                    },
                                    onError = { err ->
                                        scope.launch { snackbarHostState.showSnackbar(err) }
                                    }
                                )
                            }
                        }
                    )
                } else {
                    CameraPermissionOnboarding(
                        permissionRequestedOnce = permissionRequestedOnce,
                        onRequestPermission = {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onOpenAppSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        },
                        onPickFromGallery = openPhotoPicker
                    )
                }
            }

            PickerPhase.ANALYZING, PickerPhase.ROULETTE, PickerPhase.RESULT, PickerPhase.ERROR -> {
                val bitmap = uiState.capturedBitmap
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top image + spotlight canvas area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (bitmap != null) {
                            FrozenSpotlightCanvas(
                                bitmap = bitmap,
                                phase = uiState.phase,
                                people = uiState.detectionResult?.people.orEmpty(),
                                highlightedIds = uiState.highlightedIds,
                                pickedIdsInRound = uiState.pickedIdsInRound,
                                onPersonTapped = viewModel::manuallySelectPerson,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianNight),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AmberSpotlight)
                            }
                        }

                        // Floating top close & scene summary chip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .align(Alignment.TopCenter),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ObsidianNight.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f))
                            ) {
                                IconButton(
                                    onClick = viewModel::backToLiveCamera,
                                    modifier = Modifier.testTag("back_to_camera_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.result_new_photo),
                                        tint = Color.White
                                    )
                                }
                            }

                            val summaryBadge = when (uiState.phase) {
                                PickerPhase.ANALYZING -> stringResource(R.string.camera_analyzing_title)
                                PickerPhase.ROULETTE -> stringResource(R.string.camera_roulette_title)
                                PickerPhase.RESULT -> {
                                    val count = uiState.detectionResult?.people?.size ?: 0
                                    "Phát hiện $count bạn"
                                }
                                else -> "Chưa hoàn tất"
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ObsidianNight.copy(alpha = 0.78f),
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.phase == PickerPhase.ERROR) CoralError.copy(alpha = 0.5f)
                                    else AmberSpotlight.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (uiState.phase == PickerPhase.ANALYZING || uiState.phase == PickerPhase.ROULETTE) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = AmberBright
                                        )
                                    } else if (uiState.phase == PickerPhase.RESULT) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = AmberBright,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = CoralError,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = summaryBadge,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (bitmap != null && (uiState.phase == PickerPhase.RESULT || uiState.phase == PickerPhase.ERROR)) {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianNight.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f))
                                ) {
                                    IconButton(
                                        onClick = viewModel::rotateCapturedBitmap,
                                        modifier = Modifier.testTag("rotate_photo_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Xoay ảnh 90 độ",
                                            tint = Color.White
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.size(48.dp))
                            }
                        }

                        // Analyzing overlay caption
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.phase == PickerPhase.ANALYZING,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianNight.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, AmberSpotlight.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = stringResource(R.string.camera_analyzing_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }

                    // Bottom Result Card or Error Card
                    AnimatedVisibility(
                        visible = uiState.phase == PickerPhase.RESULT,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                    ) {
                        WinnerResultCard(
                            uiState = uiState,
                            onReroll = viewModel::rerollFromSamePhoto,
                            onResetRound = viewModel::resetRound,
                            onNewPhoto = viewModel::backToLiveCamera,
                            onGenerateWarmup = viewModel::generateWarmupQuestion,
                            onToggleTimer = viewModel::toggleTimer,
                            onResetTimer = viewModel::resetTimer,
                            onSavePick = viewModel::saveCurrentPick,
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.phase == PickerPhase.ERROR,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                    ) {
                        ErrorBottomCard(
                            message = uiState.errorMessage ?: stringResource(R.string.error_no_people),
                            canRetry = uiState.capturedBitmap != null,
                            onRetry = viewModel::retryAnalyzeCurrentBitmap,
                            onPickGallery = openPhotoPicker,
                            onNewPhoto = viewModel::backToLiveCamera
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 140.dp)
        )
    }
}

@Composable
private fun LiveCameraWorkspace(
    controller: CameraCaptureController,
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    cameraErrorText: String?,
    subject: String,
    className: String,
    pickMode: PickMode,
    noRepeat: Boolean,
    onToggleFlash: () -> Unit,
    onFlipCamera: () -> Unit,
    onSelectPickMode: (PickMode) -> Unit,
    onToggleNoRepeat: () -> Unit,
    onOpenGallery: () -> Unit,
    onCameraError: (String) -> Unit,
    onShutterClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (cameraErrorText == null) {
            CameraPreviewView(
                controller = controller,
                useFrontCamera = useFrontCamera,
                torchEnabled = torchEnabled,
                onCameraError = onCameraError,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Friendly fallback when device/emulator has no usable camera sensor
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = AmberSpotlight,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = cameraErrorText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onOpenGallery,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberSpotlight,
                            contentColor = ObsidianNight
                        ),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.camera_pick_gallery))
                    }
                }
            }
        }

        // Top subtle gradient scrim for readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianNight.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
        )

        // Bottom gradient scrim for controls legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianNight.copy(alpha = 0.88f))
                    )
                )
        )

        // Top floating HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianNight.copy(alpha = 0.68f),
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldReady)
                    )
                    Text(
                        text = buildString {
                            append(if (className.isNotBlank()) className else "Gọi Bài AI")
                            append(" • ")
                            append(subject)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!useFrontCamera && cameraErrorText == null) {
                Surface(
                    shape = CircleShape,
                    color = if (torchEnabled) AmberSpotlight else ObsidianNight.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, if (torchEnabled) AmberBright else SlateOutline.copy(alpha = 0.65f))
                ) {
                    IconButton(
                        onClick = onToggleFlash,
                        modifier = Modifier.testTag("flash_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.camera_flash_cd),
                            tint = if (torchEnabled) ObsidianNight else Color.White
                        )
                    }
                }
            }
        }

        // Bottom control deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.camera_hint_live),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            // Quick mode selector pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePill(
                    selected = pickMode == PickMode.SINGLE,
                    label = stringResource(R.string.mode_single),
                    icon = Icons.Rounded.Person,
                    onClick = { onSelectPickMode(PickMode.SINGLE) },
                    testTag = "mode_single_chip"
                )
                ModePill(
                    selected = pickMode == PickMode.PAIR,
                    label = stringResource(R.string.mode_pair),
                    icon = Icons.Rounded.Group,
                    onClick = { onSelectPickMode(PickMode.PAIR) },
                    testTag = "mode_pair_chip"
                )
                ModePill(
                    selected = noRepeat,
                    label = stringResource(R.string.mode_no_repeat),
                    icon = Icons.Rounded.Shuffle,
                    onClick = onToggleNoRepeat,
                    testTag = "mode_norepeat_chip"
                )
            }

            // Shutter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Gallery Photo Picker (zero permission!)
                Surface(
                    shape = CircleShape,
                    color = SlateSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(
                        onClick = onOpenGallery,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("gallery_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = stringResource(R.string.camera_gallery_cd),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Iconic Spotlight Shutter Button
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .border(3.5.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(AmberBright, AmberSpotlight))
                        )
                        .clickable(onClick = onShutterClick)
                        .testTag("shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.camera_shutter_cd),
                        tint = ObsidianNight,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Flip camera
                Surface(
                    shape = CircleShape,
                    color = SlateSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(
                        onClick = onFlipCamera,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("flip_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = stringResource(R.string.camera_flip_cd),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) AmberContainer else ObsidianNight.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, if (selected) AmberSpotlight else SlateOutline.copy(alpha = 0.65f)),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AmberBright else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) AmberOnContainer else Color.White.copy(alpha = 0.9f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CameraPermissionOnboarding(
    permissionRequestedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onPickFromGallery: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_camera_hero)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E162B), ObsidianNight)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AmberSpotlight.copy(alpha = 0.35f)),
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = R.drawable.img_camera_hero,
                    contentDescription = "Minh họa gọi người trả bài bằng camera AI",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.camera_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = if (permissionRequestedOnce) onOpenAppSettings else onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberSpotlight,
                        contentColor = ObsidianNight
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("grant_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (permissionRequestedOnce) R.string.camera_permission_settings
                            else R.string.camera_permission_action
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onPickFromGallery,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, TealFocus.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealFocus),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.camera_pick_gallery),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorBottomCard(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onPickGallery: () -> Unit,
    onNewPhoto: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.35f)),
        tonalElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = CoralError,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canRetry) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberSpotlight,
                            contentColor = ObsidianNight
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.error_retry))
                    }
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chọn ảnh")
                }
            }

            OutlinedButton(
                onClick = onNewPhoto,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.result_new_photo))
            }
        }
    }
}
