package com.example.ui.picker

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiSpotlightRepository
import com.example.data.AppSettings
import com.example.data.DetectedPerson
import com.example.data.DetectionResult
import com.example.data.PickHistoryEntity
import com.example.data.PickHistoryRepository
import com.example.data.PickMode
import com.example.data.PickStatus
import com.example.data.SettingsRepository
import com.example.util.BitmapUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val TAG = "CameraPickerVM"

enum class PickerPhase {
    LIVE_CAMERA,
    ANALYZING,
    ROULETTE,
    RESULT,
    ERROR,
}

sealed interface PickerHapticEvent {
    data object Tick : PickerHapticEvent
    data object Winner : PickerHapticEvent
}

data class WinnerDisplayItem(
    val person: DetectedPerson,
    val portrait: Bitmap?,
)

data class PickerUiState(
    val phase: PickerPhase = PickerPhase.LIVE_CAMERA,
    val capturedBitmap: Bitmap? = null,
    val detectionResult: DetectionResult? = null,
    val highlightedIds: Set<Int> = emptySet(),
    val selectedPeople: List<WinnerDisplayItem> = emptyList(),
    val pickedIdsInRound: Set<Int> = emptySet(),
    val overridePickMode: PickMode? = null,
    val overrideNoRepeat: Boolean? = null,
    val errorMessage: String? = null,
    val isSavedCurrentPick: Boolean = false,
    val warmupQuestion: String = "",
    val isLoadingWarmup: Boolean = false,
    val warmupError: String? = null,
    val timerTotalSeconds: Int = 60,
    val timerRemainingSeconds: Int = 60,
    val isTimerRunning: Boolean = false,
    val useFrontCamera: Boolean = false,
    val torchEnabled: Boolean = false,
)

class CameraPickerViewModel(
    application: Application,
    private val aiRepository: AiSpotlightRepository,
    private val historyRepository: PickHistoryRepository,
    private val settingsRepository: SettingsRepository,
) : AndroidViewModel(application) {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    private val _uiState = MutableStateFlow(PickerUiState())
    val uiState: StateFlow<PickerUiState> = _uiState.asStateFlow()

    private val _hapticEvents = MutableSharedFlow<PickerHapticEvent>(extraBufferCapacity = 16)
    val hapticEvents: SharedFlow<PickerHapticEvent> = _hapticEvents.asSharedFlow()

    private var activeJob: Job? = null
    private var timerJob: Job? = null
    private var warmupJob: Job? = null

    fun currentPickMode(): PickMode = _uiState.value.overridePickMode ?: settings.value.pickMode
    fun currentNoRepeat(): Boolean = _uiState.value.overrideNoRepeat ?: settings.value.noRepeatInRound

    fun toggleCameraFacing() {
        _uiState.update {
            val nextFront = !it.useFrontCamera
            it.copy(
                useFrontCamera = nextFront,
                torchEnabled = if (nextFront) false else it.torchEnabled
            )
        }
    }

    fun toggleTorch() {
        _uiState.update {
            if (it.useFrontCamera) it else it.copy(torchEnabled = !it.torchEnabled)
        }
    }

    fun setPickMode(mode: PickMode) {
        _uiState.update { it.copy(overridePickMode = mode) }
        viewModelScope.launch { settingsRepository.updatePickMode(mode) }
    }

    fun toggleNoRepeat() {
        val next = !currentNoRepeat()
        _uiState.update { it.copy(overrideNoRepeat = next) }
        viewModelScope.launch { settingsRepository.updateNoRepeat(next) }
    }

    fun onGalleryImageSelected(uri: Uri) {
        activeJob?.cancel()
        stopTimer()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = PickerPhase.ANALYZING,
                    capturedBitmap = null,
                    detectionResult = null,
                    selectedPeople = emptyList(),
                    highlightedIds = emptySet(),
                    pickedIdsInRound = emptySet(),
                    errorMessage = null,
                    isSavedCurrentPick = false,
                    warmupQuestion = "",
                    warmupError = null,
                )
            }
            val bitmap = BitmapUtils.loadAndNormalizeFromUri(getApplication(), uri)
            if (bitmap == null) {
                _uiState.update {
                    it.copy(
                        phase = PickerPhase.ERROR,
                        errorMessage = "Không thể mở ảnh đã chọn. Vui lòng thử ảnh khác."
                    )
                }
                return@launch
            }
            analyzeBitmap(bitmap)
        }
    }

    fun onCameraBitmapCaptured(bitmap: Bitmap) {
        activeJob?.cancel()
        stopTimer()
        activeJob = viewModelScope.launch {
            analyzeBitmap(bitmap)
        }
    }

    private suspend fun analyzeBitmap(bitmap: Bitmap) {
        _uiState.update {
            it.copy(
                phase = PickerPhase.ANALYZING,
                capturedBitmap = bitmap,
                detectionResult = null,
                selectedPeople = emptyList(),
                highlightedIds = emptySet(),
                pickedIdsInRound = emptySet(),
                errorMessage = null,
                isSavedCurrentPick = false,
                warmupQuestion = "",
                warmupError = null,
                timerTotalSeconds = settings.value.timerSeconds,
                timerRemainingSeconds = settings.value.timerSeconds,
                isTimerRunning = false,
            )
        }

        try {
            val result = aiRepository.detectPeople(
                bitmap = bitmap,
                subject = settings.value.subject
            )
            if (result.people.isEmpty()) {
                _uiState.update {
                    it.copy(
                        phase = PickerPhase.ERROR,
                        detectionResult = result,
                        errorMessage = "AI chưa phát hiện rõ ai trong ảnh. Hãy chụp gần hơn, đủ sáng hơn hoặc thử chọn ảnh khác."
                    )
                }
                return
            }

            _uiState.update { it.copy(detectionResult = result) }
            runRandomPickWithOptionalRoulette(result.people, bitmap)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI detection timed out", e)
            _uiState.update {
                it.copy(
                    phase = PickerPhase.ERROR,
                    errorMessage = "Quá thời gian kết nối AI. Vui lòng kiểm tra mạng và thử lại."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI detection failed", e)
            _uiState.update {
                it.copy(
                    phase = PickerPhase.ERROR,
                    errorMessage = e.localizedMessage
                        ?.takeIf { msg -> msg.isNotBlank() }
                        ?: "Không thể phân tích ảnh lúc này. Vui lòng thử lại."
                )
            }
        }
    }

    fun retryAnalyzeCurrentBitmap() {
        val bitmap = _uiState.value.capturedBitmap ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            analyzeBitmap(bitmap)
        }
    }

    fun rotateCapturedBitmap() {
        val bitmap = _uiState.value.capturedBitmap ?: return
        activeJob?.cancel()
        stopTimer()
        val rotated = BitmapUtils.rotate90Clockwise(bitmap)
        activeJob = viewModelScope.launch {
            analyzeBitmap(rotated)
        }
    }

    fun rerollFromSamePhoto() {
        val state = _uiState.value
        val result = state.detectionResult ?: return
        val bitmap = state.capturedBitmap ?: return
        if (result.people.isEmpty()) return

        activeJob?.cancel()
        warmupJob?.cancel()
        stopTimer()
        activeJob = viewModelScope.launch {
            runRandomPickWithOptionalRoulette(result.people, bitmap)
        }
    }

    fun resetRound() {
        _uiState.update { it.copy(pickedIdsInRound = emptySet()) }
        rerollFromSamePhoto()
    }

    fun manuallySelectPerson(person: DetectedPerson) {
        val bitmap = _uiState.value.capturedBitmap ?: return
        activeJob?.cancel()
        warmupJob?.cancel()
        stopTimer()

        val portrait = BitmapUtils.cropPersonPortrait(
            bitmap,
            person.box.yMin,
            person.box.xMin,
            person.box.yMax,
            person.box.xMax
        )
        val seconds = settings.value.timerSeconds
        _uiState.update {
            it.copy(
                phase = PickerPhase.RESULT,
                highlightedIds = setOf(person.id),
                selectedPeople = listOf(WinnerDisplayItem(person, portrait)),
                pickedIdsInRound = if (currentNoRepeat()) it.pickedIdsInRound + person.id else it.pickedIdsInRound,
                isSavedCurrentPick = false,
                warmupQuestion = "",
                warmupError = null,
                timerTotalSeconds = seconds,
                timerRemainingSeconds = seconds,
                isTimerRunning = false,
            )
        }
        if (settings.value.enableHaptics) {
            _hapticEvents.tryEmit(PickerHapticEvent.Winner)
        }
    }

    private suspend fun runRandomPickWithOptionalRoulette(
        allPeople: List<DetectedPerson>,
        bitmap: Bitmap,
    ) {
        val mode = currentPickMode()
        val noRepeat = currentNoRepeat()
        val alreadyPicked = if (noRepeat) _uiState.value.pickedIdsInRound else emptySet()
        var pool = allPeople.filterNot { it.id in alreadyPicked }
        var didResetPool = false

        if (pool.isEmpty()) {
            pool = allPeople
            didResetPool = true
        }

        val targetCount = mode.count.coerceAtMost(pool.size)
        val winners = pool.shuffled(Random.Default).take(targetCount)
        val winnerIds = winners.map { it.id }.toSet()

        if (settings.value.enableRoulette && allPeople.size > 1) {
            _uiState.update {
                it.copy(
                    phase = PickerPhase.ROULETTE,
                    isSavedCurrentPick = false,
                    warmupQuestion = "",
                    warmupError = null,
                    selectedPeople = emptyList(),
                )
            }

            val totalSteps = (allPeople.size * 2).coerceIn(10, 18)
            val rouletteOrder = MutableList(totalSteps) { index ->
                if (index == totalSteps - 1) {
                    winnerIds
                } else {
                    val samplePool = if (mode == PickMode.PAIR && pool.size >= 2) {
                        allPeople.shuffled(Random.Default).take(2).map { it.id }.toSet()
                    } else {
                        setOf(allPeople[index % allPeople.size].id)
                    }
                    samplePool
                }
            }

            rouletteOrder.forEachIndexed { step, ids ->
                _uiState.update { it.copy(highlightedIds = ids) }
                if (settings.value.enableHaptics) {
                    _hapticEvents.tryEmit(PickerHapticEvent.Tick)
                }
                val progress = step.toFloat() / totalSteps.coerceAtLeast(1)
                val stepDelayMs = (65L + (progress * progress * 210L).toLong())
                delay(stepDelayMs)
            }
        }

        val winnerItems = winners.map { person ->
            val portrait = runCatching {
                BitmapUtils.cropPersonPortrait(
                    bitmap,
                    person.box.yMin,
                    person.box.xMin,
                    person.box.yMax,
                    person.box.xMax
                )
            }.getOrNull()
            WinnerDisplayItem(person, portrait)
        }

        val updatedPickedRound = when {
            !noRepeat -> emptySet()
            didResetPool -> winnerIds
            else -> _uiState.value.pickedIdsInRound + winnerIds
        }
        val seconds = settings.value.timerSeconds

        _uiState.update {
            it.copy(
                phase = PickerPhase.RESULT,
                highlightedIds = winnerIds,
                selectedPeople = winnerItems,
                pickedIdsInRound = updatedPickedRound,
                isSavedCurrentPick = false,
                warmupQuestion = "",
                warmupError = null,
                timerTotalSeconds = seconds,
                timerRemainingSeconds = seconds,
                isTimerRunning = false,
            )
        }

        if (settings.value.enableHaptics) {
            _hapticEvents.tryEmit(PickerHapticEvent.Winner)
        }

        if (settings.value.autoWarmupQuestion && winners.isNotEmpty()) {
            generateWarmupQuestion()
        }
    }

    fun generateWarmupQuestion() {
        val state = _uiState.value
        val firstWinner = state.selectedPeople.firstOrNull()?.person ?: return
        warmupJob?.cancel()
        warmupJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingWarmup = true,
                    warmupQuestion = "",
                    warmupError = null
                )
            }
            try {
                val question = aiRepository.generateWarmupQuestion(
                    subject = settings.value.subject,
                    studentLabel = if (state.selectedPeople.size > 1) {
                        state.selectedPeople.joinToString(" & ") { it.person.label }
                    } else {
                        firstWinner.label
                    }
                ) { partial ->
                    _uiState.update { it.copy(warmupQuestion = partial) }
                }
                _uiState.update {
                    it.copy(
                        isLoadingWarmup = false,
                        warmupQuestion = question
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Warmup question timed out", e)
                _uiState.update {
                    it.copy(
                        isLoadingWarmup = false,
                        warmupError = "Quá thời gian tạo câu hỏi. Vui lòng thử lại."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Warmup question failed", e)
                _uiState.update {
                    it.copy(
                        isLoadingWarmup = false,
                        warmupError = e.localizedMessage ?: "Không thể tạo câu hỏi."
                    )
                }
            }
        }
    }

    fun saveCurrentPick(customName: String, status: PickStatus) {
        val state = _uiState.value
        if (state.selectedPeople.isEmpty()) return
        val totalPeople = state.detectionResult?.people?.size ?: state.selectedPeople.size
        val pickModeLabel = if (state.selectedPeople.size > 1) PickMode.PAIR.name else PickMode.SINGLE.name
        val currentSettings = settings.value

        viewModelScope.launch {
            state.selectedPeople.forEachIndexed { index, winner ->
                val avatarPath = winner.portrait?.let { bmp ->
                    BitmapUtils.saveAvatarToInternal(getApplication(), bmp)
                }
                val finalName = when {
                    customName.isNotBlank() && state.selectedPeople.size == 1 -> customName.trim()
                    customName.isNotBlank() -> "${customName.trim()} (${index + 1})"
                    else -> winner.person.label
                }
                historyRepository.insert(
                    PickHistoryEntity(
                        displayName = finalName,
                        aiLabel = winner.person.label,
                        appearance = winner.person.appearance,
                        seatPosition = winner.person.seatPosition,
                        subject = currentSettings.subject,
                        className = currentSettings.className,
                        status = status.storageKey,
                        pickMode = pickModeLabel,
                        peopleCountInFrame = totalPeople,
                        warmupQuestion = state.warmupQuestion,
                        avatarPath = avatarPath,
                    )
                )
            }
            _uiState.update { it.copy(isSavedCurrentPick = true) }
        }
    }

    fun toggleTimer() {
        val state = _uiState.value
        if (state.isTimerRunning) {
            stopTimer()
            return
        }
        val startFrom = if (state.timerRemainingSeconds <= 0) state.timerTotalSeconds else state.timerRemainingSeconds
        _uiState.update {
            it.copy(timerRemainingSeconds = startFrom, isTimerRunning = true)
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.timerRemainingSeconds > 0) {
                delay(1000L)
                _uiState.update { cur ->
                    val next = (cur.timerRemainingSeconds - 1).coerceAtLeast(0)
                    cur.copy(
                        timerRemainingSeconds = next,
                        isTimerRunning = next > 0
                    )
                }
            }
            if (settings.value.enableHaptics) {
                _hapticEvents.tryEmit(PickerHapticEvent.Winner)
            }
        }
    }

    fun resetTimer() {
        stopTimer()
        _uiState.update {
            it.copy(timerRemainingSeconds = it.timerTotalSeconds)
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(isTimerRunning = false) }
    }

    fun backToLiveCamera() {
        activeJob?.cancel()
        warmupJob?.cancel()
        stopTimer()
        _uiState.update {
            it.copy(
                phase = PickerPhase.LIVE_CAMERA,
                capturedBitmap = null,
                detectionResult = null,
                highlightedIds = emptySet(),
                selectedPeople = emptyList(),
                pickedIdsInRound = emptySet(),
                errorMessage = null,
                isSavedCurrentPick = false,
                warmupQuestion = "",
                warmupError = null,
                isLoadingWarmup = false,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
        timerJob?.cancel()
        warmupJob?.cancel()
    }
}
