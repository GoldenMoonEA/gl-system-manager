package com.globelink.sysmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActionLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ActionLogEntity): Long

    @Query("SELECT * FROM action_log ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 500): Flow<List<ActionLogEntity>>

    @Query("SELECT * FROM action_log WHERE actionType = :type ORDER BY timestamp DESC LIMIT :limit")
    fun observeByType(type: String, limit: Int = 200): Flow<List<ActionLogEntity>>

    @Query("SELECT * FROM action_log ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 500): List<ActionLogEntity>

    @Query("DELETE FROM action_log WHERE timestamp < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long): Int

    @Query("DELETE FROM action_log")
    suspend fun clearAll(): Int

    @Query("SELECT COUNT(*) FROM action_log")
    suspend fun count(): Int
}
