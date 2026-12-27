package ua.kpi.powerforecast.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ua.kpi.powerforecast.domain.ConsumerType

/** Об'єкт, який споживає електроенергію. */
@Entity(tableName = "consumers")
data class Consumer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: ConsumerType,
    val limitKwh: Double
)

/**
 * Добовий показник лічильника. Зв'язок «один до багатьох» із таблицею consumers:
 * після видалення об'єкта його показники видаляються автоматично (CASCADE).
 */
@Entity(
    tableName = "readings",
    foreignKeys = [ForeignKey(Consumer::class, ["id"], ["consumerId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("consumerId")]
)
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val consumerId: Long,
    val energyKwh: Double
)

/** Рядок списку: об'єкт разом з обчисленими в SQL кількістю показників і середнім споживанням. */
data class ConsumerSummary(
    val id: Long,
    val name: String,
    val type: ConsumerType,
    val limitKwh: Double,
    val readingCount: Int,
    val averageKwh: Double
)

/** Запити, що повертають Flow, Room виконує повторно після кожної зміни таблиць. */
@Dao
interface EnergyDao {

    @Query(
        """
        SELECT c.id, c.name, c.type, c.limitKwh, COUNT(r.id) AS readingCount, IFNULL(AVG(r.energyKwh), 0) AS averageKwh
        FROM consumers c LEFT JOIN readings r ON r.consumerId = c.id
        GROUP BY c.id ORDER BY c.name
        """
    )
    fun summaries(): Flow<List<ConsumerSummary>>

    @Query("SELECT * FROM consumers WHERE id = :id")
    fun consumer(id: Long): Flow<Consumer?>

    @Query("SELECT * FROM readings WHERE consumerId = :consumerId ORDER BY id")
    fun readings(consumerId: Long): Flow<List<Reading>>

    @Insert
    suspend fun insert(consumer: Consumer): Long

    @Update
    suspend fun update(consumer: Consumer)

    @Query("DELETE FROM consumers WHERE id = :id")
    suspend fun deleteConsumer(id: Long)

    @Insert
    suspend fun insert(reading: Reading)

    @Update
    suspend fun update(reading: Reading)

    @Delete
    suspend fun delete(reading: Reading)
}

@Database(entities = [Consumer::class, Reading::class], version = 1, exportSchema = false)
abstract class EnergyDatabase : RoomDatabase() {

    abstract fun dao(): EnergyDao

    companion object {
        @Volatile
        private var instance: EnergyDatabase? = null

        /** Одна база на весь застосунок. */
        fun get(context: Context): EnergyDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, EnergyDatabase::class.java, "energy.db")
                .build().also { instance = it }
        }
    }
}
