package com.example.teh.data.local.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "steps")
data class StepEntity(
    @PrimaryKey
    val id: String,
    val batchId: String,
    val stepType: String,
    val actor: String,
    val timestamp: String,
    val cid: String?,
    val txHash: String,
    val blockNum: Long,
    val blockTime: String
)
