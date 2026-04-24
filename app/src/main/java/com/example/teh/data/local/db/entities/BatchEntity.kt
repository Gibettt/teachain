package com.example.teh.data.local.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "batches")
data class BatchEntity(
    @PrimaryKey
    val id: String,
    val owner: String,
    val cid: String,
    val status: String,
    val createdTx: String,
    val createdBlock: Long,
    val createdAt: String
)
