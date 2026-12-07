package com.example.gpic.repository

import com.example.gpic.data.local.PhotoDao
import com.example.gpic.model.PhotoEntity
import kotlinx.coroutines.flow.Flow

interface PhotoRepository {
    fun observeAll(): Flow<List<PhotoEntity>>
    suspend fun getAll(): List<PhotoEntity>
    fun observeLatest(): Flow<PhotoEntity?>
    fun observeById(id: Long): Flow<PhotoEntity?>
    suspend fun getById(id: Long): PhotoEntity?
    suspend fun insert(photo: PhotoEntity): Long
    suspend fun delete(photo: PhotoEntity)
    suspend fun deleteAll(photos: List<PhotoEntity>)
}

class PhotoRepositoryImpl(
    private val photoDao: PhotoDao
) : PhotoRepository {

    override fun observeAll(): Flow<List<PhotoEntity>> = photoDao.observeAll()

    override suspend fun getAll(): List<PhotoEntity> = photoDao.getAll()

    override fun observeLatest(): Flow<PhotoEntity?> = photoDao.observeLatest()

    override fun observeById(id: Long): Flow<PhotoEntity?> = photoDao.observeById(id)

    override suspend fun getById(id: Long): PhotoEntity? = photoDao.getById(id)

    override suspend fun insert(photo: PhotoEntity): Long = photoDao.insert(photo)

    override suspend fun delete(photo: PhotoEntity) = photoDao.delete(photo)

    override suspend fun deleteAll(photos: List<PhotoEntity>) = photoDao.deleteAll(photos)
}
