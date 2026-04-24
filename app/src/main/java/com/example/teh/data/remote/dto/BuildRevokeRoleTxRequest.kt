package com.example.teh.data.remote.dto

data class BuildRevokeRoleTxRequest(
    val caller: String,
    val account: String,
    val roleName: String
)
