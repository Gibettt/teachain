package com.example.teh.feature.batch

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.teh.data.model.StepDto

@Composable
fun ScanBatchScreen(
    viewModel: BatchViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var batchIdInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Scan Batch (manual input dulu)")

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = batchIdInput,
            onValueChange = { batchIdInput = it },
            label = { Text("Batch ID (bytes32)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                val trimmed = batchIdInput.trim()
                if (trimmed.isNotEmpty()) {
                    viewModel.scanBatch(trimmed)
                }
            }
        ) {
            Text("Ambil Data Batch")
        }

        Spacer(modifier = Modifier.height(16.dp))

        when {
            uiState.isLoading -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                Text(
                    text = "Error: ${uiState.error}",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            uiState.scanResult != null -> {
                val result = uiState.scanResult

                Text("Detail Batch:")
                Spacer(modifier = Modifier.height(4.dp))
                Text("ID: ${result?.batch?.id ?: "-"}")
                Text("Owner: ${result?.batch?.owner ?: "-"}")
                Text("Status: ${result?.batch?.status ?: "-"}")
                Text("CID: ${result?.batch?.cid ?: "-"}")

                Spacer(modifier = Modifier.height(12.dp))

                Text("Timeline Step:")
                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                ) {
                    items(result?.steps ?: emptyList()) { step ->
                        StepItem(step = step)
                    }
                }
            }
        }
    }
}

@Composable
fun StepItem(step: StepDto) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(text = "Step: ${step.stepType}")
        Text(text = "Aktor: ${step.actor ?: "-"}")
        Text(text = "Block: ${step.blockNum ?: 0}")
        Text(
            text = "CID: ${step.cid ?: "-"}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
