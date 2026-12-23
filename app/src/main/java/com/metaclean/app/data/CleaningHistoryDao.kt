package com.metaclean.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CleaningHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: CleaningBatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<CleaningItemEntity>)

    @Query("SELECT * FROM cleaning_batches ORDER BY finishedAtMs DESC")
    fun observeAllBatches(): Flow<List<CleaningBatchEntity>>

    @Query("SELECT * FROM cleaning_batches ORDER BY finishedAtMs DESC LIMIT :limit")
    fun observeRecentBatches(limit: Int): Flow<List<CleaningBatchEntity>>

    @Query("SELECT * FROM cleaning_batches WHERE batchId = :batchId LIMIT 1")
    suspend fun getBatch(batchId: String): CleaningBatchEntity?

    @Query("SELECT * FROM cleaning_items WHERE batchId = :batchId ORDER BY id ASC")
    suspend fun getItemsForBatch(batchId: String): List<CleaningItemEntity>

    @Query("DELETE FROM cleaning_batches")
    suspend fun clearAll()
}
