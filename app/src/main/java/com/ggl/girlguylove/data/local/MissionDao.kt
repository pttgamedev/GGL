package com.ggl.girlguylove.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import kotlinx.coroutines.flow.Flow

@Dao
interface MissionDao {
    @Query("SELECT * FROM missions ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mission: MissionEntity)

    @Query(
        "UPDATE missions SET status = :status, completedAtMillis = :completedAt, ackUrl = :ackUrl WHERE id = :id"
    )
    suspend fun markCompleted(
        id: String,
        status: MissionStatus,
        completedAt: Long,
        ackUrl: String?
    )

    @Query(
        "UPDATE missions SET status = :status, completedAtMillis = :completedAt, ackUrl = :ackUrl WHERE id = :id AND status != 'COMPLETED' AND status != 'CONFIRMED'"
    )
    suspend fun markCompletedIfPending(
        id: String,
        status: MissionStatus,
        completedAt: Long,
        ackUrl: String?
    ): Int

    @Query("UPDATE missions SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: MissionStatus)

    @Query("DELETE FROM missions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM missions WHERE type = :type AND status = :status AND id != :keepId")
    suspend fun deleteStalePendingByType(
        type: MissionType,
        status: MissionStatus,
        keepId: String
    )
}
