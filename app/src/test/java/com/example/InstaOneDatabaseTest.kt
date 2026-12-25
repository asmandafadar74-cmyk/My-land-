package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DownloadedMediaEntity
import com.example.data.local.InstaOneDatabase
import com.example.data.local.toDomain
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InstaOneDatabaseTest {

    private lateinit var database: InstaOneDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, InstaOneDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertProgressCompleteAndDeleteRecord() = runTest {
        val dao = database.downloadedMediaDao()
        val entity = DownloadedMediaEntity(
            mediaId = "sample_01",
            title = "Neon City",
            creatorUsername = "studio.neon",
            kind = MediaKind.PHOTO.name,
            status = DownloadStatus.QUEUED.name,
            progressPercent = 0,
            bytesDownloaded = 0L,
            totalBytes = 1000L,
            fileName = "instaone_neon.jpg",
            relativePath = "InstaOne/Images",
            mimeType = "image/jpeg",
            mediaStoreUri = null,
            workRequestId = "work-1",
            errorMessage = null,
            createdAtMillis = 100L,
            updatedAtMillis = 100L
        )

        dao.upsert(entity)
        dao.updateProgress(
            mediaId = "sample_01",
            status = DownloadStatus.DOWNLOADING.name,
            progressPercent = 55,
            bytesDownloaded = 550L,
            totalBytes = 1000L,
            errorMessage = null,
            updatedAtMillis = 200L
        )

        val mid = dao.getById("sample_01")?.toDomain()
        assertEquals(DownloadStatus.DOWNLOADING, mid?.status)
        assertEquals(55, mid?.progressPercent)

        dao.markCompleted(
            mediaId = "sample_01",
            mediaStoreUri = "content://media/external/images/media/42",
            totalBytes = 1024L,
            updatedAtMillis = 300L
        )

        val completed = dao.observeCompleted().first()
        assertEquals(1, completed.size)
        assertEquals(100, completed.first().progressPercent)
        assertEquals("content://media/external/images/media/42", completed.first().mediaStoreUri)

        dao.deleteById("sample_01")
        assertNull(dao.getById("sample_01"))
    }
}
