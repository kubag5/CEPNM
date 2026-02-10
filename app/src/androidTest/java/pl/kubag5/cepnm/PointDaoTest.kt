package pl.kubag5.cepnm

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.kubag5.cepnm.data.AppDatabase
import pl.kubag5.cepnm.data.Point
import pl.kubag5.cepnm.data.PointDao

@RunWith(AndroidJUnit4::class)
class PointDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: PointDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.pointDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndRead() = runBlocking {
        val id = dao.insert(Point(title = "A", description = "B", lat = 1.0, lon = 2.0))
        val loaded = dao.getById(id)
        assertNotNull(loaded)
        assertEquals("A", loaded?.title)
    }

    @Test
    fun getAllSortedByNewest() = runBlocking {
        dao.insert(Point(title = "A", description = "B", lat = 1.0, lon = 2.0, createdAt = 1))
        dao.insert(Point(title = "C", description = "D", lat = 3.0, lon = 4.0, createdAt = 2))
        val list = dao.getAllOnce()
        assertEquals(2, list.size)
        assertEquals(2, list[0].createdAt)
    }
}
