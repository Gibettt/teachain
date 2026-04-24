package com.example.teh.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.teh.data.local.db.entities.BatchEntity
import com.example.teh.data.local.db.entities.StepEntity

@Dao
interface TraceDao {

    @Transaction
    @Query("SELECT * FROM batches WHERE id = :batchId LIMIT 1")
    suspend fun getBatchWithSteps(batchId: String): BatchWithSteps?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatch(batch: BatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<StepEntity>)

    @Query("DELETE FROM steps WHERE batchId = :batchId")
    suspend fun deleteStepsByBatch(batchId: String)
}
