package com.example.gpic.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gpic.model.GalleryItem
import com.example.gpic.model.PhotoEntity
import com.example.gpic.repository.PhotoRepository
import com.example.gpic.utils.DateFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GalleryViewModel(
    private val photoRepository: PhotoRepository
) : ViewModel() {

    private val pendingDeletionIds = mutableSetOf<Long>()

    val items: StateFlow<List<GalleryItem>> = photoRepository.observeAll()
        .map { photos -> groupPhotosByDate(photos) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    fun deleteMissingPhoto(photo: PhotoEntity) {
        if (!pendingDeletionIds.add(photo.id)) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                photoRepository.delete(photo)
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

    private fun groupPhotosByDate(photos: List<PhotoEntity>): List<GalleryItem> {
        if (photos.isEmpty()) return emptyList()

        val result = mutableListOf<GalleryItem>()
        var currentHeader: String? = null
        for (photo in photos) {
            val headerDate = DateFormatters.formatHeaderDate(photo.capturedAt)
            if (headerDate != currentHeader) {
                currentHeader = headerDate
                result.add(GalleryItem.Header(headerDate))
            }
            result.add(GalleryItem.Photo(photo))
        }
        return result
    }
}
