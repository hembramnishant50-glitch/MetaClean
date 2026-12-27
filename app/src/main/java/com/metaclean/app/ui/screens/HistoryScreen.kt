package com.metaclean.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.theme.VaultTheme

@Composable
fun HistoryScreen(
    batches: List<CleaningBatchSummary>,
    onBack: () -> Unit,
    onOpenBatch: (String) -> Unit
) {
    val p = VaultTheme.palette

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Cleaning History",
                subtitle = if (batches.isNotEmpty()) "${batches.size} batch(es)" else null,
                onBack = onBack,
                showDivider = true
            )
        }
    ) { padding ->
        if (batches.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(p.bgCanvas)
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No cleaning batches recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.bgCanvas)
                    .padding(padding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(batches, key = { it.batchId }) { batch ->
                    RecentBatchCard(batch = batch, onClick = { onOpenBatch(batch.batchId) })
                }
            }
        }
    }
}
