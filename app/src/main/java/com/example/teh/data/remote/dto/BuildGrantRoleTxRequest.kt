package com.example.teh.data.remote.dto

data class BuildGrantRoleTxRequest(
    val caller: String,
    val account: String,
    val roleName: String
)