package com.example.gpic.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.gpic.model.PhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: PhotoEntity): Long

    @Query("SELECT * FROM photos ORDER BY capturedAt DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos ORDER BY capturedAt DESC")
    suspend fun getAll(): List<PhotoEntity>

    @Query("SELECT * FROM photos ORDER BY capturedAt DESC LIMIT 1")
    fun observeLatest(): Flow<PhotoEntity?>

    @Query("SELECT * FROM photos WHERE id = :id")
    fun observeById(id: Long): Flow<PhotoEntity?>

    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun getById(id: Long): PhotoEntity?

    @Delete
    suspend fun delete(photo: PhotoEntity)

    @Delete
    suspend fun deleteAll(photos: List<PhotoEntity>)
}
