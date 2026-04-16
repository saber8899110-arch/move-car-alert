package com.example.nc_app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 提醒记录 DAO
 */
@Dao
interface AlertRecordDao {

    @Insert
    suspend fun insert(record: AlertRecord): Long

    @Update
    suspend fun update(record: AlertRecord)

    @Query("SELECT * FROM alert_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<AlertRecord>>

    @Query("SELECT * FROM alert_records ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentRecords(limit: Int): Flow<List<AlertRecord>>

    @Query("SELECT * FROM alert_records WHERE id = :id")
    suspend fun getRecordById(id: Long): AlertRecord?

    @Query("DELETE FROM alert_records WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("DELETE FROM alert_records")
    suspend fun deleteAllRecords()

    @Query("SELECT COUNT(*) FROM alert_records")
    fun getRecordCount(): Flow<Int>

    @Query("SELECT * FROM alert_records WHERE isHandled = 0 ORDER BY timestamp DESC")
    fun getUnhandledRecords(): Flow<List<AlertRecord>>
}
