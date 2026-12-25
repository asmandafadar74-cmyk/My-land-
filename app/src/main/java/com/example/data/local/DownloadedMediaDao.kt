package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadedMediaDao {

    @Query("SELECT * FROM downloaded_media ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<DownloadedMediaEntity>>

    @Query("SELECT * FROM downloaded_media WHERE status = 'COMPLETED' ORDER BY updatedAtMillis DESC")
    fun observeCompleted(): Flow<List<DownloadedMediaEntity>>

    @Query("SELECT * FROM downloaded_media WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getById(mediaId: String): DownloadedMediaEntity?

    @Query("SELECT * FROM downloaded_media WHERE mediaId = :mediaId LIMIT 1")
    fun observeById(mediaId: String): Flow<DownloadedMediaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedMediaEntity)

    @Query(
        """
        UPDATE downloaded_media
        SET status = :status,
            progressPercent = :progressPercent,
            bytesDownloaded = :bytesDownloaded,
            totalBytes = :totalBytes,
            errorMessage = :errorMessage,
            updatedAtMillis = :updatedAtMillis
        WHERE mediaId = :mediaId
        """
    )
    suspend fun updateProgress(
        mediaId: String,
        status: String,
        progressPercent: Int,
        bytesDownloaded: Long,
        totalBytes: Long,
        errorMessage: String?,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE downloaded_media
        SET status = 'COMPLETED',
            progressPercent = 100,
            bytesDownloaded = :totalBytes,
            totalBytes = :totalBytes,
            mediaStoreUri = :mediaStoreUri,
            errorMessage = NULL,
            updatedAtMillis = :updatedAtMillis
        WHERE mediaId = :mediaId
        """
    )
    suspend fun markCompleted(
        mediaId: String,
        mediaStoreUri: String,
        totalBytes: Long,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE downloaded_media
        SET status = :status,
            errorMessage = :errorMessage,
            updatedAtMillis = :updatedAtMillis
        WHERE mediaId = :mediaId
        """
    )
    suspend fun updateStatus(
        mediaId: String,
        status: String,
        errorMessage: String?,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM downloaded_media WHERE mediaId = :mediaId")
    suspend fun deleteById(mediaId: String)

    @Query("DELETE FROM downloaded_media WHERE status = 'COMPLETED' AND mediaStoreUri IS NULL")
    suspend fun cleanupOrphaned()
}
