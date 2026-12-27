package ua.kpi.powerforecast.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.kpi.powerforecast.domain.ConsumerType

/** Проміжний шар між ViewModel і DAO: ViewModel не знає, що дані лежать у Room. */
class EnergyRepository(private val dao: EnergyDao) {

    /** SQLite розрізняє регістр кирилиці, тому пошук виконується засобами Kotlin. */
    fun search(query: String): Flow<List<ConsumerSummary>> =
        dao.summaries().map { items -> items.filter { it.name.contains(query.trim(), ignoreCase = true) } }

    fun consumer(id: Long): Flow<Consumer?> = dao.consumer(id)

    fun readings(consumerId: Long): Flow<List<Reading>> = dao.readings(consumerId)

    suspend fun addConsumer(name: String, type: ConsumerType, limitKwh: Double): Long =
        dao.insert(Consumer(name = name.trim(), type = type, limitKwh = limitKwh))

    suspend fun updateConsumer(consumer: Consumer) = dao.update(consumer)

    suspend fun deleteConsumer(id: Long) = dao.deleteConsumer(id)

    suspend fun addReading(consumerId: Long, energyKwh: Double) =
        dao.insert(Reading(consumerId = consumerId, energyKwh = energyKwh))

    suspend fun updateReading(reading: Reading) = dao.update(reading)

    suspend fun deleteReading(reading: Reading) = dao.delete(reading)
}
