package com.example.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodDao {
  @Query("SELECT * FROM period_records WHERE deletedAtEpochMs IS NULL ORDER BY startDateIso ASC")
  fun observeActivePeriods(): Flow<List<PeriodRecordEntity>>

  @Query("SELECT * FROM period_records WHERE deletedAtEpochMs IS NULL ORDER BY startDateIso ASC")
  suspend fun getActivePeriodsOnce(): List<PeriodRecordEntity>

  @Query("SELECT * FROM period_records")
  suspend fun getAllPeriodsIncludingDeleted(): List<PeriodRecordEntity>

  @Query("SELECT * FROM period_records WHERE syncStatus = 'PENDING'")
  suspend fun getPendingSyncPeriods(): List<PeriodRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: PeriodRecordEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<PeriodRecordEntity>)

  @Query("UPDATE period_records SET deletedAtEpochMs = :deletedAt, updatedAtEpochMs = :updatedAt, syncStatus = 'PENDING' WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

  @Query("UPDATE period_records SET syncStatus = 'SYNCED', userId = :userId WHERE id = :id")
  suspend fun markSynced(id: String, userId: String)

  @Query("DELETE FROM period_records")
  suspend fun deleteAll()
}

@Dao
interface DailyLogDao {
  @Query("SELECT * FROM daily_logs WHERE deletedAtEpochMs IS NULL ORDER BY dateIso DESC")
  fun observeActiveDailyLogs(): Flow<List<DailyLogEntity>>

  @Query("SELECT * FROM daily_logs WHERE deletedAtEpochMs IS NULL ORDER BY dateIso DESC")
  suspend fun getActiveDailyLogsOnce(): List<DailyLogEntity>

  @Query("SELECT * FROM daily_logs")
  suspend fun getAllDailyLogsIncludingDeleted(): List<DailyLogEntity>

  @Query("SELECT * FROM daily_logs WHERE syncStatus = 'PENDING'")
  suspend fun getPendingSyncDailyLogs(): List<DailyLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: DailyLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<DailyLogEntity>)

  @Query("UPDATE daily_logs SET deletedAtEpochMs = :deletedAt, updatedAtEpochMs = :updatedAt, syncStatus = 'PENDING' WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

  @Query("UPDATE daily_logs SET syncStatus = 'SYNCED', userId = :userId WHERE id = :id")
  suspend fun markSynced(id: String, userId: String)

  @Query("DELETE FROM daily_logs")
  suspend fun deleteAll()
}

@Dao
interface CustomReminderDao {
  @Query("SELECT * FROM custom_reminders ORDER BY hour ASC, minute ASC")
  fun observeReminders(): Flow<List<CustomReminderEntity>>

  @Query("SELECT * FROM custom_reminders ORDER BY hour ASC, minute ASC")
  suspend fun getRemindersOnce(): List<CustomReminderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: CustomReminderEntity)

  @Query("DELETE FROM custom_reminders WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM custom_reminders")
  suspend fun deleteAll()
}

@Database(
  entities = [PeriodRecordEntity::class, DailyLogEntity::class, CustomReminderEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class HerCycleDatabase : RoomDatabase() {
  abstract fun periodDao(): PeriodDao
  abstract fun dailyLogDao(): DailyLogDao
  abstract fun customReminderDao(): CustomReminderDao

  companion object {
    @Volatile
    private var INSTANCE: HerCycleDatabase? = null

    fun getInstance(context: Context): HerCycleDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          HerCycleDatabase::class.java,
          "hercycle_local.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
