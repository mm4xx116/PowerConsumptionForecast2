package ua.kpi.powerforecast

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ua.kpi.powerforecast.data.EnergyDatabase
import ua.kpi.powerforecast.data.EnergyRepository
import ua.kpi.powerforecast.domain.ConsumerType

/** Перевіряє запити Room на базі в оперативній пам'яті. */
@RunWith(RobolectricTestRunner::class)
class EnergyRepositoryTest {

    private lateinit var database: EnergyDatabase
    private lateinit var repository: EnergyRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), EnergyDatabase::class.java).build()
        repository = EnergyRepository(database.dao())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun summaryContainsCountAndAverage() = runBlocking {
        val id = repository.addConsumer("Школа", ConsumerType.PUBLIC, 200.0)
        repository.addReading(id, 100.0)
        repository.addReading(id, 140.0)
        val item = repository.search("").first().single()
        assertEquals(2, item.readingCount)
        assertEquals(120.0, item.averageKwh, 1e-9)
    }

    @Test
    fun searchFindsPartOfName() = runBlocking {
        repository.addConsumer("Завод", ConsumerType.INDUSTRY, 900.0)
        repository.addConsumer("Школа", ConsumerType.PUBLIC, 200.0)
        assertEquals(listOf("Завод"), repository.search("вод").first().map { it.name })
    }

    @Test
    fun updateAndDelete() = runBlocking {
        val id = repository.addConsumer("Офіс", ConsumerType.COMMERCIAL, 80.0)
        repository.updateConsumer(repository.consumer(id).first()!!.copy(name = "Офіс 2"))
        assertEquals("Офіс 2", repository.consumer(id).first()!!.name)

        repository.addReading(id, 50.0)
        repository.updateReading(repository.readings(id).first().single().copy(energyKwh = 55.0))
        assertEquals(55.0, repository.readings(id).first().single().energyKwh, 1e-9)

        repository.deleteConsumer(id)
        assertNull(repository.consumer(id).first())
        assertTrue(repository.readings(id).first().isEmpty())
    }
}
