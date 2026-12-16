package com.example.droidscope.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :id")
    fun observe(id: Long): Flow<ReportEntity?>

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    suspend fun all(): List<ReportEntity>

    @Insert
    suspend fun insert(report: ReportEntity): Long

    @Query("DELETE FROM reports WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM reports")
    suspend fun clear()
}

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM snapshots ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SnapshotEntity>>

    @Query("SELECT MAX(timestamp) FROM snapshots")
    suspend fun lastTimestamp(): Long?

    @Insert
    suspend fun insert(snapshot: SnapshotEntity)

    @Query("DELETE FROM snapshots WHERE timestamp < :before")
    suspend fun pruneOlderThan(before: Long)

    @Query("DELETE FROM snapshots")
    suspend fun clear()
}
