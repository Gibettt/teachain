package com.example.teh.data.model

// ====== DATA CLASSES (Request/Response) ======
data class RoleCheckRequest(val address: String, val role: String)
data class RoleCheckResponse(val allowed: Boolean, val message: String?)

data class RevokeRoleRequest(val account: String, val roleName: String)
data class HasRoleRequest(val address: String, val roleName: String)
data class HasRoleResponse(val has: Boolean, val message: String? = null)
data class TransferOwnershipRequest(val newOwner: String)