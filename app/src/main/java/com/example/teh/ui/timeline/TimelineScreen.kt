package com.example.teh.ui.timeline

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.teh.data.model.ScanResponse
import com.example.teh.data.model.StepDto

@Composable
fun TimelineContent(
    data: ScanResponse
) {
    val batch = data.batch
    val steps = data.steps.sortedBy { it.blockNum ?: 0L }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp)
    ) {
        if (batch != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Detail Batch")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("ID Batch: ${batch.id}")
                    Text("Owner: ${batch.owner ?: "-"}")
                    Text("Status: ${batch.status ?: "-"}")
                    Text("CID: ${batch.cid ?: "-"}")
                    Text("Tx Awal: ${batch.createdTx ?: "-"}")
                    Text("Block Awal: ${batch.createdBlock ?: 0L}")
                    Text("Dibuat: ${batch.createdAt ?: "-"}")
                }
            }
        }

        Text("Timeline Proses")

        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(steps) { step ->
                StepItem(step)
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun StepItem(step: StepDto) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        Text("Step: ${step.stepType}")
        Text("Aktor: ${step.actor ?: "-"}")
        Text("Waktu: ${step.ts ?: "-"}")
        Text("Block: ${step.blockNum ?: 0L} (${step.blockTime ?: "-"})")
        Text("Tx: ${step.txHash ?: "-"}")
        if (step.cid != null) {
            Text("CID: ${step.cid}")
        }
    }
}
