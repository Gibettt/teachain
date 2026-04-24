package com.example.teh.data.repository

import com.example.teh.data.local.db.TraceDao
import com.example.teh.data.local.db.entities.BatchEntity
import com.example.teh.data.local.db.entities.StepEntity
import com.example.teh.data.model.BatchDto
import com.example.teh.data.model.ScanResponse
import com.example.teh.data.model.StepDto
import com.example.teh.data.remote.api.TraceabilityApi
import com.example.teh.data.remote.dto.AddStepRequest
import com.example.teh.data.remote.dto.ApiResponseDto
import com.example.teh.data.remote.dto.TxDataDto
import java.io.IOException

class TraceRepository(
    private val api: TraceabilityApi,
    private val dao: TraceDao
) {

    // Wrapper untuk bawa info: data ini dari server atau dari cache (offline)
    data class ScanWithSource(
        val data: ScanResponse,
        val fromCache: Boolean
    )

    // Dipakai tempat lain (misal Detail) yang cuma butuh data
    suspend fun scanBatch(id: String): ScanResponse {
        return scanBatchInternal(id).data
    }

    // Dipakai ScanViewModel (butuh info fromCache)
    suspend fun scanBatchWithSource(id: String): ScanWithSource {
        return scanBatchInternal(id)
    }

    // Implementasi inti scan + fallback ke Room
    private suspend fun scanBatchInternal(id: String): ScanWithSource {
        return try {
            val resp = api.scanBatch(id)

            val data = resp.data
                ?: throw IllegalStateException(resp.message ?: "Data scan kosong dari server")

            val batchDto = data.batch
                ?: throw IllegalStateException("Batch null dari server")

            // Simpan ke cache lokal
            cacheScanData(data)

            ScanWithSource(
                data = data,
                fromCache = false
            )
        } catch (e: Exception) {
            // Kalau API gagal → coba ambil dari Room
            val local = dao.getBatchWithSteps(id)
                ?: throw IllegalStateException(
                    when (e) {
                        is IOException -> "Tidak bisa terhubung ke server dan tidak ada data offline untuk ID $id"
                        else -> "Data untuk ID $id tidak tersedia: ${e.message}"
                    }
                )

            val data = ScanResponse(
                batch = local.batch.toModel(),
                steps = local.steps.map { it.toModel() }
            )

            ScanWithSource(
                data = data,
                fromCache = true
            )
        }
    }

    // LIST batch untuk halaman batch list
    suspend fun getBatches(): List<BatchDto> {
        val resp = api.getBatches()
        if (!resp.success) {
            throw IllegalStateException(resp.message ?: "Gagal mengambil daftar batch")
        }
        return resp.data ?: emptyList()
    }

    //trace
    suspend fun addStep(
        batchId: String,
        body: AddStepRequest
    ): ApiResponseDto<TxDataDto> {
        return api.addStep(batchId = batchId, body = body)
    }


    // Simpan hasil scan ke Room
    private suspend fun cacheScanData(data: ScanResponse) {
        val batchDto = data.batch ?: return
        val stepsDto = data.steps

        val batchEntity = BatchEntity(
            id = batchDto.id,
            owner = batchDto.owner ?: "",
            cid = batchDto.cid ?: "",
            status = batchDto.status ?: "",
            createdTx = batchDto.createdTx ?: "",
            createdBlock = batchDto.createdBlock ?: 0L,
            createdAt = batchDto.createdAt ?: ""
        )

        val stepEntities = stepsDto.map { dto ->
            StepEntity(
                id = dto.id,
                batchId = dto.batchId,
                stepType = dto.stepType,
                actor = dto.actor ?: "",
                timestamp = dto.ts ?: "",
                cid = dto.cid,
                txHash = dto.txHash ?: "",
                blockNum = dto.blockNum ?: 0L,
                blockTime = dto.blockTime ?: ""
            )
        }

        dao.upsertBatch(batchEntity)
        dao.deleteStepsByBatch(batchDto.id)
        dao.upsertSteps(stepEntities)
    }

    // Mapper Entity → DTO lama kamu
    private fun BatchEntity.toModel() = BatchDto(
        id = id,
        owner = owner,
        cid = cid,
        status = status,
        createdTx = createdTx,
        createdBlock = createdBlock,
        createdAt = createdAt
    )

    private fun StepEntity.toModel() = StepDto(
        id = id,
        batchId = batchId,
        stepType = stepType,
        actor = actor,
        ts = timestamp,
        cid = cid,
        txHash = txHash,
        blockNum = blockNum,
        blockTime = blockTime
    )

    suspend fun addStep(
        batchId: String,
        stepType: String,
        cid: String?,
        newLotId: String?,
        quantity: Long?,
        isFinalStep: Boolean
    ): ApiResponseDto<TxDataDto> {

        val body = AddStepRequest(
            stepType = stepType,
            cid = cid,
            ts = System.currentTimeMillis(),
            newLotId = newLotId,
            quantity = quantity?.toString(),   // kirim ke backend sebagai String
            isFinalStep = isFinalStep
        )

        return api.addStep(
            batchId = batchId,
            body = body
        )
    }
}