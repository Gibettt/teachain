package com.example.teh.data.remote.dto

data class TxBuildDto(
    val to: String,
    val data: String,
    val value: String = "0x0"
)