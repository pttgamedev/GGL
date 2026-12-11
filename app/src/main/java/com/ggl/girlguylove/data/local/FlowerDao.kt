package com.ggl.girlguylove.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FlowerDao {
    @Query("SELECT * FROM flowers ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FlowerRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(record: FlowerRecordEntity): Long
}
