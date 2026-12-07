package com.example.gpic.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gpic.model.PhotoEntity
import com.example.gpic.repository.PhotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PhotoDetailViewModel(
    private val photoRepository: PhotoRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val photos: StateFlow<List<PhotoEntity>> = photoRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val currentPhotoId: StateFlow<Long> = savedStateHandle.getStateFlow(
        EXTRA_PHOTO_ID,
        -1L
    )

    val currentPhoto: StateFlow<PhotoEntity?> = combine(
        photos,
        currentPhotoId
    ) { list, selectedId ->
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    fun selectPhoto(photoId: Long) {
        if (savedStateHandle.get<Long>(EXTRA_PHOTO_ID) != photoId) {
            savedStateHandle[EXTRA_PHOTO_ID] = photoId
        }
    }

    fun deletePhoto(photoEntity: PhotoEntity, deleteMediaFile: suspend () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                photoRepository.delete(photoEntity)
                withContext(Dispatchers.IO) {
                    deleteMediaFile()
                }
            }
        }
    }

    fun pruneMissingPhotos(isUriValid: (String) -> Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO + NonCancellable) {
                val allPhotos = photoRepository.getAll()
                val missing = allPhotos.filter { !isUriValid(it.uri) }
                if (missing.isNotEmpty()) {
                    photoRepository.deleteAll(missing)
                }
            }
        }
    }

    companion object {
        const val EXTRA_PHOTO_ID = "extra_photo_id"
    }
}
