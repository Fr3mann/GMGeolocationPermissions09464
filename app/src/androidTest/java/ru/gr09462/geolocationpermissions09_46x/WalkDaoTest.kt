package ru.gr09462.geolocationpermissions09_46x

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.gr09462.geolocationpermissions09_46x.data.db.AppDatabase
import ru.gr09462.geolocationpermissions09_46x.data.db.TrackPoint
import ru.gr09462.geolocationpermissions09_46x.data.db.Walk

@RunWith(AndroidJUnit4::class)
class WalkDaoTest {
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun relationReadsPointsAndCascadeDeletesThem() = runBlocking {
        val dao = database.walkDao()
        val walkId = dao.insertWalk(Walk(title = "Тестовая прогулка", startedAt = 100L))
        dao.insertPoint(TrackPoint(walkId = walkId, lat = 55.75, lon = 37.61, createdAt = 200L))
        dao.insertPoint(TrackPoint(walkId = walkId, lat = 55.76, lon = 37.62, createdAt = 300L))

        val relation = dao.observeWalkWithPoints(walkId).first()
        assertNotNull(relation)
        assertEquals(2, relation?.points?.size)
        assertEquals(2, dao.pointCount(walkId))

        dao.deleteWalk(requireNotNull(relation).walk)

        assertNull(dao.observeWalkWithPoints(walkId).first())
        assertEquals(0, dao.pointCount(walkId))
    }

    @Test
    fun walksListContainsOnlyRelatedPoints() = runBlocking {
        val dao = database.walkDao()
        val firstWalkId = dao.insertWalk(Walk(title = "Первая", startedAt = 100L))
        val secondWalkId = dao.insertWalk(Walk(title = "Вторая", startedAt = 200L))
        dao.insertPoint(TrackPoint(walkId = firstWalkId, lat = 1.0, lon = 2.0, createdAt = 300L))
        dao.insertPoint(TrackPoint(walkId = secondWalkId, lat = 3.0, lon = 4.0, createdAt = 400L))
        dao.insertPoint(TrackPoint(walkId = secondWalkId, lat = 5.0, lon = 6.0, createdAt = 500L))

        val walks = dao.observeWalksWithPoints().first().associateBy { it.walk.id }

        assertEquals(1, walks[firstWalkId]?.points?.size)
        assertEquals(2, walks[secondWalkId]?.points?.size)
    }
}
