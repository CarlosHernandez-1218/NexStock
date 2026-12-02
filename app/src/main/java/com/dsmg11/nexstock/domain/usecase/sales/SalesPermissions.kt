package com.dsmg11.nexstock.domain.usecase.sales

import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.model.UserRole

// MOV-78: quién registra salidas y quién carga los datos de demostración
// (las reglas de Firestore de la colección "salidas" aplican lo mismo en el servidor)
object SalesPermissions {

    // El Administrador y el Almacenero despachan la mercadería; el Jefe de Línea solo consulta
    fun canRegister(profile: UserProfile?): Boolean =
        profile?.role == UserRole.ADMINISTRADOR || profile?.role == UserRole.ALMACENERO

    fun canLoadDemoData(profile: UserProfile?): Boolean =
        profile?.role == UserRole.ADMINISTRADOR
}
