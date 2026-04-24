package com.example.teh.data.remote.api

import com.example.teh.data.model.IpfsPinResponse
import com.example.teh.data.model.ScanResponse
import com.example.teh.data.model.BatchDto
import com.example.teh.data.model.ProposeTransferRequest
import com.example.teh.data.model.StepDto
import com.example.teh.data.model.RevokeRoleRequest
import com.example.teh.data.model.HasRoleRequest
import com.example.teh.data.model.HasRoleResponse
import com.example.teh.data.model.RoleCheckRequest
import com.example.teh.data.model.TransferOwnershipRequest
import com.example.teh.data.model.AcceptTransferRequest
import com.example.teh.data.model.RoleCheckResponse
import com.example.teh.data.remote.dto.AddStepRequest
import com.example.teh.data.remote.dto.ApiResponseDto
import com.example.teh.data.remote.dto.BuildGrantRoleTxRequest
import com.example.teh.data.remote.dto.BuildRevokeRoleTxRequest
import com.example.teh.data.remote.dto.BuildTransferOwnershipTxRequest
import com.example.teh.data.remote.dto.CreateBatchRequest
import com.example.teh.data.remote.dto.HasRoleData
import com.example.teh.data.remote.dto.TxBuildDto
import com.example.teh.data.remote.dto.TxDataDto
import com.example.teh.data.remote.dto.ValidStepDto
import okhttp3.MultipartBody
import retrofit2.http.*

interface TraceabilityApi {

    @Multipart
    @POST("ipfs/pin")
    suspend fun pinToIpfs(
        @Part file: MultipartBody.Part
    ): IpfsPinResponse

    data class IncomingResponse(
        val incoming: List<IncomingTransfer>
    )

    data class IncomingTransfer(
        val transferId: String,
        val lotId: String,
        val from: String,
        val to: String
    )

    data class GrantRoleRequestTx(
        val caller: String,
        val account: String,
        val roleName: String
    )

    data class BuiltTx(
        val to: String,
        val data: String,
        val value: String = "0x0"
    )

    data class BuiltTxResponse(
        val success: Boolean,
        val message: String?,
        val data: BuiltTx?
    )


    //GET
    @GET("batches")
    suspend fun getBatches(): ApiResponseDto<List<BatchDto>>

    @GET("batches/{id}")
    suspend fun getBatch(@Path("id") batchId: String): BatchDto

    @GET("batches/{id}/steps")
    suspend fun getBatchSteps(@Path("id") batchId: String): List<StepDto>

    @GET("scan/{id}")
    suspend fun scanBatch(@Path("id") id: String): ApiResponseDto<ScanResponse>

    @GET("transfers/incoming/{address}")
    suspend fun getIncomingTransfers(@Path("address") address: String): IncomingResponse



    //POST
    @POST("batches")
    suspend fun createBatch(@Body body: CreateBatchRequest): ApiResponseDto<TxDataDto>

    @POST("admin/grant-role")
    suspend fun grantRole(
        @Body body: com.example.teh.data.model.GrantRoleRequest
    ): ApiResponseDto<TxDataDto>

    @POST("batches/{id}/steps")
    suspend fun addStep(
        @Path("id") batchId: String,
        @Body body: AddStepRequest
    ): ApiResponseDto<TxDataDto>

    @POST("admin/propose-transfer")
    suspend fun proposeTransfer(
        @Body body: ProposeTransferRequest
    ): ApiResponseDto<TxDataDto>


    @POST("admin/accept-transfer")
    suspend fun acceptTransfer(
        @Body body: AcceptTransferRequest
    ): ApiResponseDto<TxDataDto>

    @POST("roles/check")
    suspend fun checkRole(
        @Body body: RoleCheckRequest
    ): RoleCheckResponse

    // --- ADMIN ENDPOINTS ---
    @POST("admin/revoke-role")
    suspend fun revokeRole(@Body body: RevokeRoleRequest
    ): ApiResponseDto<TxDataDto>

    @POST("admin/has-role")
    suspend fun hasRoleApi(@Body body: HasRoleRequest
    ): HasRoleResponse

    @GET("admin/valid-steps")
    suspend fun getValidSteps(
    ): ApiResponseDto<List<String>>

    @POST("admin/transfer-ownership")
    suspend fun transferOwnership(@Body body: TransferOwnershipRequest
    ): ApiResponseDto<TxDataDto>

    @POST("tx/grant-role")
    suspend fun buildGrantRoleTx(@Body body: BuildGrantRoleTxRequest): ApiResponseDto<TxBuildDto>

    // === WRITE TX (ditandatangani di HP) ===
    @POST("tx/revoke-role")
    suspend fun buildRevokeRoleTx(
        @Body body: BuildRevokeRoleTxRequest
    ): ApiResponseDto<TxBuildDto>

    @POST("tx/transfer-ownership")
    suspend fun buildTransferOwnershipTx(
        @Body body: BuildTransferOwnershipTxRequest
    ): ApiResponseDto<TxBuildDto>

    // === READ ONLY ===
    @POST("tx/has-role")
    suspend fun hasRoleTx(
        @Body body: HasRoleRequest
    ): ApiResponseDto<HasRoleData>

    @GET("tx/valid-steps")
    suspend fun getValidStepsTx(): ApiResponseDto<List<ValidStepDto>>
}