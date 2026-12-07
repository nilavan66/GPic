package com.example.gpic.viewmodel

import androidx.camera.core.CameraSelector
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gpic.model.AspectRatioMode
import com.example.gpic.model.FlashMode
import com.example.gpic.model.LocationState
import com.example.gpic.model.PhotoEntity
import com.example.gpic.repository.PhotoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CameraUiState(
    val flashMode: FlashMode = FlashMode.OFF,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FULL,
    val isGridEnabled: Boolean = false,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val isCapturing: Boolean = false,
    val locationState: LocationState = LocationState.Loading,
    val latestPhoto: PhotoEntity? = null
)

class CameraViewModel(
    private val photoRepository: PhotoRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val flashModeFlow = savedStateHandle.getStateFlow(KEY_FLASH_MODE, FlashMode.OFF)
    private val aspectRatioFlow = savedStateHandle.getStateFlow(KEY_ASPECT_RATIO, AspectRatioMode.FULL)
    private val gridEnabledFlow = savedStateHandle.getStateFlow(KEY_GRID_ENABLED, false)
    private val lensFacingFlow = savedStateHandle.getStateFlow(
        KEY_LENS_FACING,
        CameraSelector.LENS_FACING_BACK
    )
    private val isCapturingFlow = MutableStateFlow(false)
    private val locationStateFlow = MutableStateFlow<LocationState>(LocationState.Loading)

    val uiState: StateFlow<CameraUiState> = combine(
        flashModeFlow,
        aspectRatioFlow,
        gridEnabledFlow,
        lensFacingFlow,
        isCapturingFlow,
        locationStateFlow,
        photoRepository.observeLatest()
    ) { values ->
        CameraUiState(
            flashMode = values[0] as FlashMode,
            aspectRatioMode = values[1] as AspectRatioMode,
            isGridEnabled = values[2] as Boolean,
            lensFacing = values[3] as Int,
            isCapturing = values[4] as Boolean,
            locationState = values[5] as LocationState,
            latestPhoto = values[6] as PhotoEntity?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CameraUiState()
    )

    fun cycleFlashMode() {
        savedStateHandle[KEY_FLASH_MODE] = flashModeFlow.value.next()
    }

    fun cycleAspectRatio() {
        savedStateHandle[KEY_ASPECT_RATIO] = aspectRatioFlow.value.next()
    }

    fun toggleGrid() {
        savedStateHandle[KEY_GRID_ENABLED] = !gridEnabledFlow.value
    }

    fun toggleLensFacing() {
        val nextLens = if (lensFacingFlow.value == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        savedStateHandle[KEY_LENS_FACING] = nextLens
    }

    fun setCapturing(capturing: Boolean) {
        isCapturingFlow.value = capturing
    }

    fun updateLocationState(state: LocationState) {
        locationStateFlow.value = state
    }

    fun saveCapturedPhoto(
        uri: String,
        displayPath: String,
        capturedAt: Long,
        sizeBytes: Long
    ) {
        val currentLocation = locationStateFlow.value as? LocationState.Available
        val entity = PhotoEntity(
            uri = uri,
            displayPath = displayPath,
            capturedAt = capturedAt,
            latitude = currentLocation?.lat,
            longitude = currentLocation?.lng,
            sizeBytes = sizeBytes
        )
        viewModelScope.launch {
            photoRepository.insert(entity)
        }
    }

    fun pruneMissingPhotos(isUriValid: (String) -> Boolean) {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.NonCancellable) {
                val allPhotos = photoRepository.getAll()
                val missing = allPhotos.filter { !isUriValid(it.uri) }
                if (missing.isNotEmpty()) {
                    photoRepository.deleteAll(missing)
                }
            }
        }
    }

    companion object {
        private const val KEY_FLASH_MODE = "flash_mode"
        private const val KEY_ASPECT_RATIO = "aspect_ratio"
        private const val KEY_GRID_ENABLED = "grid_enabled"
        private const val KEY_LENS_FACING = "lens_facing"
    }
}
