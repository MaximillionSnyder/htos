package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "activity_records")
data class ActivityRecordEntity(
    @PrimaryKey val id: String,
    val name: String,
    val activityType: Int, // Huawei Activity Type code
    val startTime: Long,   // UTC epoch millis
    val endTime: Long,     // UTC epoch millis
    val duration: Long,    // millis
    val distance: Double,  // meters
    val calories: Double,  // kcal
    val heartRate: Int,    // bpm
    val hasGps: Boolean,
    val syncStatus: String, // PENDING, SYNCING, SUCCESS, ERROR
    val syncError: String?,
    val stravaId: String?,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val activityId: String,
    val activityName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String,    // SUCCESS, ERROR
    val details: String
)

@Dao
interface ActivityRecordDao {
    @Query("SELECT * FROM activity_records ORDER BY startTime DESC")
    fun getAllRecordsFlow(): Flow<List<ActivityRecordEntity>>

    @Query("SELECT * FROM activity_records WHERE syncStatus = 'PENDING' ORDER BY startTime DESC")
    fun getPendingRecordsFlow(): Flow<List<ActivityRecordEntity>>

    @Query("SELECT * FROM activity_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: String): ActivityRecordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecords(records: List<ActivityRecordEntity>)

    @Update
    suspend fun updateRecord(record: ActivityRecordEntity)

    @Query("UPDATE activity_records SET syncStatus = :status, syncError = :error, stravaId = :stravaId WHERE id = :activityId")
    suspend fun updateSyncStatus(activityId: String, status: String, error: String?, stravaId: String?)

    @Query("DELETE FROM activity_records")
    suspend fun clearAll()
}

@Dao
interface SyncLogDao {
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 50")
    fun getAllLogsFlow(): Flow<List<SyncLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SyncLogEntity)

    @Query("DELETE FROM sync_logs")
    suspend fun clearAll()
}

@Database(entities = [ActivityRecordEntity::class, SyncLogEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun activityRecordDao(): ActivityRecordDao
    abstract fun syncLogDao(): SyncLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "healthsync_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
