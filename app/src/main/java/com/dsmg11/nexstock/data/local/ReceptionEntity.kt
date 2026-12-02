package com.dsmg11.nexstock.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dsmg11.nexstock.domain.model.Reception
import com.dsmg11.nexstock.domain.model.ReceptionItem
import com.dsmg11.nexstock.domain.model.ReceptionLocation
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.dsmg11.nexstock.domain.model.ReceptionIncident
import com.dsmg11.nexstock.domain.model.ReceptionDocument

@Entity(tableName = "receptions", indices = [Index("orderId")])
data class ReceptionEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val supplierRuc: String,
    val supplierName: String,
    val itemsJson: String,                 // la lista de productos guardada como JSON
    // HU08: incidencias serializadas para poder trabajar sin conexión
    val incidentsJson: String = "[]",
    val receivedBy: String,
    val receivedAt: Long,
    val latitude: Double?,
    val longitude: Double?,
    // MOV-74: datos de la guía o factura como JSON (null si no se registró el documento)
    val documentJson: String? = null,
    val pendingSync: Boolean = true
)

private val gson = Gson()
private val itemsType = object : TypeToken<List<ReceptionItem>>() {}.type

private val incidentsType =  object : TypeToken<List<ReceptionIncident>>() {}.type

fun ReceptionEntity.toDomain() = Reception(
    id = id,
    orderId = orderId,
    supplierRuc = supplierRuc,
    supplierName = supplierName,

    items = gson.fromJson<List<ReceptionItem>>(
        itemsJson,
        itemsType
    ) ?: emptyList(),

    incidents = gson.fromJson<List<ReceptionIncident>>(
        incidentsJson,
        incidentsType
    ) ?: emptyList(),

    receivedBy = receivedBy,
    receivedAt = receivedAt,

    location = if (
        latitude != null &&
        longitude != null
    ) {
        ReceptionLocation(
            latitude,
            longitude
        )
    } else {
        null
    },

    document = documentJson?.let { gson.fromJson(it, ReceptionDocument::class.java) },

    pendingSync = pendingSync
)

fun Reception.toEntity() = ReceptionEntity(
    id = id,
    orderId = orderId,
    supplierRuc = supplierRuc,
    supplierName = supplierName,

    itemsJson = gson.toJson(items),

    // Las incidencias también quedan disponibles offline
    incidentsJson = gson.toJson(incidents),

    receivedBy = receivedBy,
    receivedAt = receivedAt,
    latitude = location?.latitude,
    longitude = location?.longitude,
    documentJson = document?.let { gson.toJson(it) },
    pendingSync = pendingSync
)
