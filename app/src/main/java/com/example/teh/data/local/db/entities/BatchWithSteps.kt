package com.example.teh.data.local.db

import androidx.room.Embedded
import androidx.room.Relation
import com.example.teh.data.local.db.entities.BatchEntity
import com.example.teh.data.local.db.entities.StepEntity

data class BatchWithSteps(
    @Embedded
    val batch: BatchEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "batchId"
    )
    val steps: List<StepEntity>
)
