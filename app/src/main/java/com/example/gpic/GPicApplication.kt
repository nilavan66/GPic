package com.example.gpic

import android.app.Application
import com.example.gpic.data.local.AppDatabase
import com.example.gpic.repository.PhotoRepository
import com.example.gpic.repository.PhotoRepositoryImpl
import com.example.gpic.viewmodel.ViewModelFactory

class GPicApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val photoRepository: PhotoRepository by lazy {
        PhotoRepositoryImpl(database.photoDao())
    }

    val viewModelFactory: ViewModelFactory by lazy {
        ViewModelFactory(photoRepository)
    }
}
