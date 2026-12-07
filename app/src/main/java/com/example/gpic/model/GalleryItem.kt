package com.example.gpic.model

sealed interface GalleryItem {
    data class Header(val date: String) : GalleryItem
    data class Photo(val photo: PhotoEntity) : GalleryItem
}
