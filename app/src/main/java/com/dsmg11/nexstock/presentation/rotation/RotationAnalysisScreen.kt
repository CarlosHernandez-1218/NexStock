package com.dsmg11.nexstock.presentation.rotation

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// HU12 (MOV-81 y MOV-82): la IA propone la rotación según las ventas y sugiere devoluciones;
// el usuario acepta o rechaza cada propuesta.
@Composable
fun RotationAnalysisScreen(
    onBack: () -> Unit,
    onOpenReturns: () -> Unit,
    viewModel: RotationAnalysisViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.onMessageShown()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text("Rotación con IA", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "La IA revisa las ventas de los últimos 90 días, propone el nivel de rotación de cada producto " +
                "y señala los de baja rotación que conviene devolver al proveedor.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FilledTonalButton(
            onClick = viewModel::onAnalyze,
            enabled = !uiState.isAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isAnalyzing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Analizando con IA…")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (uiState.analyzed) "Volver a analizar" else "Analizar rotación con IA")
            }
        }

        if (uiState.analyzed && uiState.rows.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    "${uiState.pendingChanges.size} cambios de rotación · ${uiState.returnSuggestions} devoluciones sugeridas",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.pendingChanges.isNotEmpty()) {
                    TextButton(onClick = viewModel::onApplyAll) { Text("Aplicar todos") }
                }
            }
        }

        when {
            !uiState.analyzed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Toca \"Analizar rotación con IA\" para empezar.\nNecesitas ventas registradas en Salidas.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            uiState.rows.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No quedan sugerencias por revisar", style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                items(uiState.rows, key = { it.product.code }) { row ->
                    RotationCard(
                        row = row,
                        isApplying = row.product.code in uiState.applying,
                        onApply = { viewModel.onApply(row) },
                        onDismiss = { viewModel.onDismiss(row) },
                        onOpenReturns = onOpenReturns
                    )
                }
            }
        }
    }
}

@Composable
private fun RotationCard(
    row: RotationRow,
    isApplying: Boolean,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    onOpenReturns: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.product.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "${row.product.code} · Stock ${row.product.stock} ${row.product.unit} · Mínimo ${row.product.minStock}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (row.changesRotation)
                    "Rotación: ${row.product.rotation.shortName} → ${row.advice.suggestedRotation.shortName}"
                else "Rotación: se mantiene en ${row.product.rotation.shortName}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (row.changesRotation) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
            if (row.advice.suggestReturn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.AssignmentReturn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Sugerencia: devolver o depurar con el proveedor",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Text("IA: ${row.advice.reason}", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                if (row.changesRotation) {
                    FilledTonalButton(onClick = onApply, enabled = !isApplying) {
                        Text(if (isApplying) "Aplicando…" else "Aplicar")
                    }
                }
                if (row.advice.suggestReturn) {
                    OutlinedButton(onClick = onOpenReturns) { Text("Ir a devoluciones") }
                }
                TextButton(onClick = onDismiss) { Text(if (row.changesRotation || row.advice.suggestReturn) "Rechazar" else "Ocultar") }
            }
        }
    }
}
