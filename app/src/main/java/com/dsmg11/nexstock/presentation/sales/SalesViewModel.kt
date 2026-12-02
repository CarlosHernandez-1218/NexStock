package com.dsmg11.nexstock.presentation.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.ProductStatus
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.usecase.GetCurrentUserUseCase
import com.dsmg11.nexstock.domain.usecase.catalog.CatalogPermissions
import com.dsmg11.nexstock.domain.usecase.catalog.ObserveProductsUseCase
import com.dsmg11.nexstock.domain.usecase.profile.ObserveUserProfileUseCase
import com.dsmg11.nexstock.domain.usecase.reception.FindProductCodeByBarcodeUseCase
import com.dsmg11.nexstock.domain.usecase.sales.LoadDemoSalesUseCase
import com.dsmg11.nexstock.domain.usecase.sales.ObserveSalesUseCase
import com.dsmg11.nexstock.domain.usecase.sales.RegisterSaleUseCase
import com.dsmg11.nexstock.domain.usecase.sales.SalesPermissions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SalesUiState(
    val sales: List<SaleRecord> = emptyList(),          // últimos 90 días, los más recientes primero
    val products: List<Product> = emptyList(),          // productos activos que el usuario puede ver
    val profile: UserProfile? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val isSaving: Boolean = false,
    val isSeeding: Boolean = false,
    val scannedCode: String? = null,                    // producto leído con el escáner (abre el formulario)
    val message: String? = null
) {
    val canRegister: Boolean get() = SalesPermissions.canRegister(profile)
    val canLoadDemoData: Boolean get() = SalesPermissions.canLoadDemoData(profile)
    val unitsLast30Days: Int
        get() {
            val from = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            return sales.filter { it.soldAt >= from }.sumOf { it.quantity }
        }
}

// MOV-78: historial de salidas de mercadería (ventas)
@HiltViewModel
class SalesViewModel @Inject constructor(
    getCurrentUser: GetCurrentUserUseCase,
    observeUserProfile: ObserveUserProfileUseCase,
    observeProducts: ObserveProductsUseCase,
    observeSales: ObserveSalesUseCase,
    private val registerSale: RegisterSaleUseCase,
    private val loadDemoSales: LoadDemoSalesUseCase,
    private val findProductCode: FindProductCodeByBarcodeUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalesUiState())
    val uiState: StateFlow<SalesUiState> = _uiState.asStateFlow()

    private val profile = (getCurrentUser()?.let { observeUserProfile(it.uid) } ?: flowOf(null))
        .catch { emit(null) }

    init {
        viewModelScope.launch {
            combine(
                observeSales(90),
                observeProducts().catch { emit(emptyList()) },
                profile
            ) { sales, products, p ->
                val visibleProducts = CatalogPermissions.visibleProducts(p, products)
                val codes = visibleProducts.map { it.code }.toSet()
                Triple(
                    sales.filter { it.productCode in codes },   // el Jefe de Línea ve solo sus líneas
                    visibleProducts.filter { it.status == ProductStatus.ACTIVO }.sortedBy { it.name },
                    p
                )
            }
                .catch { e ->
                    _uiState.update {
                        it.copy(isLoading = false, error = "No se pudo cargar el historial. Revisa tu conexión.")
                    }
                }
                .collect { (sales, products, p) ->
                    _uiState.update {
                        it.copy(sales = sales, products = products, profile = p, isLoading = false, error = null)
                    }
                }
        }
    }

    fun onRegister(product: Product, quantityText: String, onDone: () -> Unit) {
        if (_uiState.value.isSaving) return
        val quantity = quantityText.trim().toIntOrNull() ?: 0
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            registerSale(_uiState.value.profile, product, quantity)
                .onSuccess {
                    _uiState.update {
                        it.copy(isSaving = false, message = "Salida registrada: $quantity ${product.unit} de ${product.name}")
                    }
                    onDone()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSaving = false, message = e.message ?: "No se pudo registrar la salida") }
                }
        }
    }

    // El escáner devuelve un código de barras: se busca el producto en Room (funciona sin internet)
    fun onBarcodeScanned(barcode: String) {
        viewModelScope.launch {
            val code = findProductCode(barcode)
            val product = _uiState.value.products.firstOrNull { it.code == code }
            _uiState.update {
                if (product != null) it.copy(scannedCode = product.code)
                else it.copy(message = "No hay un producto activo con el código $barcode")
            }
        }
    }

    fun onScannedHandled() = _uiState.update { it.copy(scannedCode = null) }

    fun onScannerError(message: String) = _uiState.update { it.copy(message = message) }

    fun onLoadDemoData() {
        val state = _uiState.value
        if (state.isSeeding) return
        _uiState.update { it.copy(isSeeding = true) }
        viewModelScope.launch {
            loadDemoSales(state.profile, state.products)
                .onSuccess { count ->
                    _uiState.update { it.copy(isSeeding = false, message = "Se cargaron $count salidas de demostración") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSeeding = false, message = e.message ?: "No se pudieron cargar los datos") }
                }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
