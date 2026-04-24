package com.example.teh.data.remote.dto

data class BuildTransferOwnershipTxRequest(
    val caller: String,
    val newOwner: String
)
