package com.dsmg11.nexstock.presentation.sales

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.presentation.catalog.rememberBarcodeScanner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// MOV-78: historial de salidas de mercadería (ventas)
@Composable
fun SalesScreen(
    onBack: () -> Unit,
    viewModel: SalesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var initialCode by remember { mutableStateOf<String?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmDemo by remember { mutableStateOf(false) }

    val openScanner = rememberBarcodeScanner(
        onScanned = viewModel::onBarcodeScanned,
        onError = viewModel::onScannerError
    )

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.onMessageShown()
        }
    }
    // Un producto escaneado abre el formulario con ese producto ya elegido
    LaunchedEffect(uiState.scannedCode) {
        uiState.scannedCode?.let { code ->
            initialCode = code
            showForm = true
            viewModel.onScannedHandled()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text("Salidas", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (uiState.canRegister) {
                IconButton(onClick = openScanner) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear producto")
                }
                Button(onClick = {
                    initialCode = null
                    showForm = true
                }) { Text("Registrar") }
            }
            if (uiState.canLoadDemoData) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Cargar datos de demostración") },
                            onClick = {
                                showMenu = false
                                confirmDemo = true
                            }
                        )
                    }
                }
            }
        }

        Text(
            "Últimos 30 días: ${uiState.unitsLast30Days} unidades vendidas · ${uiState.sales.size} salidas en 90 días",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        if (uiState.isSeeding) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Cargando datos de demostración…", style = MaterialTheme.typography.bodySmall)
            }
        }

        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            uiState.error != null -> CenteredText(uiState.error!!)
            uiState.sales.isEmpty() -> CenteredText(
                if (uiState.canLoadDemoData)
                    "No hay salidas en los últimos 90 días.\nPuedes cargar datos de demostración desde el menú ⋮."
                else "No hay salidas en los últimos 90 días."
            )
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                items(uiState.sales, key = { it.id }) { sale -> SaleCard(sale) }
            }
        }
    }

    if (showForm) {
        RegisterSaleDialog(
            products = uiState.products,
            initialCode = initialCode,
            isSaving = uiState.isSaving,
            onDismiss = { showForm = false },
            onConfirm = { product, quantity ->
                viewModel.onRegister(product, quantity) { showForm = false }
            }
        )
    }
    if (confirmDemo) {
        AlertDialog(
            onDismissRequest = { confirmDemo = false },
            title = { Text("Datos de demostración") },
            text = {
                Text(
                    "Se generarán 90 días de salidas para los productos activos, marcadas como \"Demo\". " +
                        "No cambian el stock. Sirven para probar la reposición y el análisis de rotación con IA."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDemo = false
                    viewModel.onLoadDemoData()
                }) { Text("Cargar") }
            },
            dismissButton = { TextButton(onClick = { confirmDemo = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun SaleCard(sale: SaleRecord) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    sale.productName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${sale.productCode} · ${formatDateTime(sale.soldAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (sale.seed) {
                AssistChip(onClick = {}, label = { Text("Demo") }, modifier = Modifier.padding(end = 8.dp))
            }
            Text(
                "−${sale.quantity} ${sale.unit}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RegisterSaleDialog(
    products: List<Product>,
    initialCode: String?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Product, String) -> Unit
) {
    var selected by remember { mutableStateOf(products.firstOrNull { it.code == initialCode }) }
    var search by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    val filtered = remember(search, products) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) products
        else products.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Registrar salida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val current = selected
                if (current == null) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it.take(40) },
                        label = { Text("Buscar producto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                        items(filtered, key = { it.code }) { product ->
                            Text(
                                "${product.name} (${product.stock} ${product.unit})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selected = product }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(current.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Stock: ${current.stock} ${current.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { selected = null }) { Text("Cambiar") }
                    }
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { text -> quantity = text.filter { it.isDigit() }.take(5) },
                        label = { Text("Cantidad (${current.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let { onConfirm(it, quantity) } },
                enabled = selected != null && quantity.isNotBlank() && !isSaving
            ) { Text(if (isSaving) "Guardando…" else "Registrar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CenteredText(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-PE")).format(Date(millis))
