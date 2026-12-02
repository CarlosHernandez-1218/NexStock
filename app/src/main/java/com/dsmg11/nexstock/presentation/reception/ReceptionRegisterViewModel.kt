package com.dsmg11.nexstock.presentation.reception

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsmg11.nexstock.domain.model.PurchaseOrder
import com.dsmg11.nexstock.domain.model.isPendingReception
import com.dsmg11.nexstock.domain.model.pendingOf
import com.dsmg11.nexstock.domain.usecase.reception.FindProductCodeByBarcodeUseCase
import com.dsmg11.nexstock.domain.usecase.reception.ObserveOrderUseCase
import com.dsmg11.nexstock.domain.usecase.reception.RegisterReceptionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.dsmg11.nexstock.domain.model.ReceptionIncident
import com.dsmg11.nexstock.domain.model.ReceptionIncidentType
import com.dsmg11.nexstock.domain.model.ReceptionLocation
import com.dsmg11.nexstock.domain.usecase.reception.GetCurrentReceptionLocationUseCase
import com.dsmg11.nexstock.domain.model.ReceptionLocationValidation
import com.dsmg11.nexstock.domain.usecase.reception.ValidateReceptionLocationUseCase
import com.dsmg11.nexstock.domain.usecase.ai.ReadDeliveryGuideUseCase
import com.dsmg11.nexstock.domain.model.ReceptionDocument

data class ReceptionRegisterUiState(
    val order: PurchaseOrder? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val quantities: Map<String, Int> = emptyMap(),   // código de producto -> cantidad recibida ahora
    // HU08: incidencias registradas durante esta recepción
    val incidents: List<ReceptionIncident> = emptyList(),
    // MOV-56: ubicación obtenida automáticamente durante la recepción
    val location: ReceptionLocation? = null,
    val isLocating: Boolean = false,
    val locationError: String? = null,
    // MOV-57: resultado de validación contra el almacén
    val locationValidation: ReceptionLocationValidation? = null,
    val highlightedCode: String? = null,            // último producto escaneado
    val scanCount: Int = 0,                         // sube en cada escaneo válido (para desplazar la lista)
    val message: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,                     // true al guardar: la pantalla se cierra
    val isReadingGuide: Boolean = false,            // IA 2: leyendo la foto de la guía
    // MOV-74 a MOV-76: datos de la guía o factura (leídos con IA, editables, se guardan con la recepción)
    val document: ReceptionDocument? = null
) {
    // MOV-76: avisa si el documento parece ser de otro proveedor
    val documentWarning: String?
        get() {
            val docRuc = document?.supplierRuc.orEmpty()
            val orderRuc = order?.supplierRuc.orEmpty()
            return if (docRuc.isNotBlank() && orderRuc.isNotBlank() && docRuc != orderRuc)
                "El RUC del documento ($docRuc) no coincide con el proveedor de la orden ($orderRuc)"
            else null
        }

    val totalUnits: Int get() = quantities.values.sum()
    val canReview: Boolean get() = totalUnits > 0 && !isSaving && order?.isPendingReception == true

    // ¿Con lo que se recibe ahora ya no falta nada de la orden?
    val completesOrder: Boolean
        get() {
            val o = order ?: return false
            return o.items.all { item -> o.pendingOf(item) - (quantities[item.code] ?: 0) <= 0 }
        }
}

@HiltViewModel
class ReceptionRegisterViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOrder: ObserveOrderUseCase,
    private val findProductCode: FindProductCodeByBarcodeUseCase,
    private val registerReception: RegisterReceptionUseCase,
    private val getCurrentLocation:
    GetCurrentReceptionLocationUseCase,
    private val validateReceptionLocation:
    ValidateReceptionLocationUseCase,
    private val readDeliveryGuide: ReadDeliveryGuideUseCase
) : ViewModel() {

    private val orderId: String = checkNotNull(savedStateHandle["orderId"])

    private val _uiState = MutableStateFlow(ReceptionRegisterUiState())
    val uiState: StateFlow<ReceptionRegisterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeOrder(orderId)
                .catch {
                    _uiState.update { state -> state.copy(isLoading = false, error = "No se pudo cargar la orden") }
                }
                .collect { order ->
                    _uiState.update { state ->
                        // Si mientras tanto llegó otra recepción, ninguna cantidad puede pasar de lo que falta
                        val clamped = if (order == null) emptyMap() else state.quantities.mapValues { (code, qty) ->
                            val item = order.items.firstOrNull { it.code == code }
                            if (item == null) 0 else qty.coerceAtMost(order.pendingOf(item))
                        }
                        state.copy(order = order, isLoading = false, error = null, quantities = clamped)
                    }
                }
        }
    }

    // MOV-48: llega un código de barras desde la cámara
    fun onBarcodeScanned(barcode: String) {
        val order = _uiState.value.order ?: return
        viewModelScope.launch {
            val code = findProductCode(barcode)
            val item = code?.let { c -> order.items.firstOrNull { it.code == c } }
            when {
                code == null -> showMessage("El código $barcode no está registrado en el catálogo")
                item == null -> showMessage("Ese producto no está en esta orden de compra")
                else -> {
                    val current = _uiState.value.quantities[item.code] ?: 0
                    val pending = order.pendingOf(item)
                    if (current >= pending) {
                        _uiState.update {
                            it.copy(
                                highlightedCode = item.code,
                                scanCount = it.scanCount + 1,
                                message = "Ya completaste lo que falta de ${item.name}"
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                quantities = it.quantities + (item.code to current + 1),
                                highlightedCode = item.code,
                                scanCount = it.scanCount + 1,
                                message = "${item.name}: ${current + 1} de $pending"
                            )
                        }
                    }
                }
            }
        }
    }

    fun onScannerError(message: String) = showMessage(message)

    // IA 2: la IA lee la foto de la guía o factura y llena las cantidades de los productos que reconoce.
    // Nada se guarda hasta que el almacenero revisa y confirma.
    fun onGuidePhotoCaptured(photoUri: String) {
        val state = _uiState.value
        val order = state.order ?: return
        if (state.isReadingGuide) return
        _uiState.update { it.copy(isReadingGuide = true) }
        viewModelScope.launch {
            readDeliveryGuide(order, photoUri)
                .onSuccess { reading ->
                    val read = reading.quantities
                    _uiState.update {
                        val document = reading.document ?: it.document
                        val docText = if (reading.document != null) " y los datos del documento" else ""
                        if (read.isEmpty()) {
                            it.copy(
                                isReadingGuide = false,
                                document = document,
                                message = if (reading.document != null)
                                    "La IA no reconoció productos de esta orden, pero sí leyó los datos del documento"
                                else "La IA no reconoció productos de esta orden en la foto"
                            )
                        } else {
                            it.copy(
                                isReadingGuide = false,
                                quantities = it.quantities + read,
                                document = document,
                                highlightedCode = read.keys.first(),
                                scanCount = it.scanCount + 1,
                                message = "La IA llenó ${read.size} productos$docText. Revísalos antes de guardar."
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isReadingGuide = false, message = e.message ?: "No se pudo leer la guía")
                    }
                }
        }
    }

    // MOV-75: el almacenero corrige los datos del documento leídos por la IA (o los escribe a mano)
    fun onDocumentChange(document: ReceptionDocument) = _uiState.update { it.copy(document = document) }

    fun onRemoveDocument() = _uiState.update { it.copy(document = null) }

    fun onIncrement(code: String) = setQuantity(code, (_uiState.value.quantities[code] ?: 0) + 1)

    fun onDecrement(code: String) = setQuantity(code, (_uiState.value.quantities[code] ?: 0) - 1)

    // Lo que el almacenero escribe a mano en el campo de cantidad
    fun onQuantityTyped(code: String, text: String) {
        val digits = text.filter { it.isDigit() }.take(5)
        setQuantity(code, digits.toIntOrNull() ?: 0)
    }

    private fun setQuantity(code: String, requested: Int) {
        val order = _uiState.value.order ?: return
        val item = order.items.firstOrNull { it.code == code } ?: return
        val max = order.pendingOf(item)
        val value = requested.coerceIn(0, max)
        _uiState.update {
            it.copy(
                quantities = it.quantities + (code to value),
                message = if (requested > max) "Solo faltan $max ${item.unit} de ${item.name}" else it.message
            )
        }
    }
    // MOV-53 y MOV-54: registra una incidencia para un producto de la recepción
    fun onAddIncident(
        productCode: String,
        productName: String,
        type: ReceptionIncidentType,
        observation: String,
        photoLocalUri: String? = null
    ) {
        val cleanObservation = observation.trim()

        if (cleanObservation.isBlank()) {
            showMessage(
                "Ingresa una observación para la incidencia"
            )
            return
        }

        if (photoLocalUri.isNullOrBlank()) {
            showMessage(
                "Adjunta una fotografía de evidencia"
            )
            return
        }

        val incident = ReceptionIncident(
            productCode = productCode,
            productName = productName,
            type = type,
            observation = cleanObservation,

            // MOV-55
            photoLocalUri = photoLocalUri
        )

        _uiState.update { state ->

            val updatedIncidents =
                state.incidents
                    .filterNot {
                        it.productCode == productCode &&
                                it.type == type
                    } + incident

            state.copy(
                incidents = updatedIncidents,
                message =
                    "Incidencia ${type.displayName.lowercase()} registrada para $productName"
            )
        }
    }

    fun onRemoveIncident(
        incident: ReceptionIncident
    ) {
        _uiState.update { state ->
            state.copy(
                incidents = state.incidents - incident,
                message = "Incidencia eliminada"
            )
        }
    }

    // MOV-56: obtiene automáticamente la ubicación actual del almacenero
    fun onLocationPermissionGranted() {

        val currentState = _uiState.value

        // Evita volver a solicitar la ubicación si ya existe
        if (
            currentState.location != null ||
            currentState.isLocating
        ) {
            return
        }

        _uiState.update {
            it.copy(
                isLocating = true,
                locationError = null
            )
        }

        viewModelScope.launch {

            getCurrentLocation()
                .onSuccess { location ->

                    // MOV-57: se compara la posición obtenida
                    // contra el almacén configurado.
                    val validation =
                        validateReceptionLocation(location)

                    _uiState.update {
                        it.copy(
                            location = location,
                            locationValidation = validation,
                            isLocating = false,
                            locationError = null
                        )
                    }
                }
                .onFailure { error ->

                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            locationError =
                                error.message
                                    ?: "No se pudo obtener la ubicación"
                        )
                    }
                }
        }
    }

    fun onLocationPermissionDenied() {

        _uiState.update {
            it.copy(
                location = null,
                locationValidation = null,
                isLocating = false,
                locationError =
                    "Debes permitir el acceso a la ubicación para registrar la recepción"
            )
        }
    }
    // MOV-50: guarda la recepción; el stock y la orden se actualizan al instante en el celular
    fun onSave() {
        val state = _uiState.value
        val order = state.order ?: return
        val location = state.location

        if (location == null) {
            showMessage(
                "Es necesario obtener la ubicación antes de registrar la recepción"
            )
            return
        }
        val validation =
            state.locationValidation

        if (validation == null) {
            showMessage(
                "No se pudo validar la ubicación del almacén"
            )
            return
        }

        if (!validation.isValid) {

            showMessage(
                "No puedes registrar la recepción fuera de ${validation.site.name}"
            )

            return
        }
        if (!state.canReview) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            registerReception( order = order,
                quantities = state.quantities,
                incidents = state.incidents,
                location = location,
                document = state.document?.takeUnless { it.isEmpty } )
                .onSuccess { reception ->
                    val units = reception.items.sumOf { it.received }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saved = true,
                            message = "Recepción registrada: $units unidades. Se sincroniza automáticamente."
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSaving = false, message = e.message ?: "No se pudo registrar la recepción")
                    }
                }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun showMessage(text: String) = _uiState.update { it.copy(message = text) }
}
