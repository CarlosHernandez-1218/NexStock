package com.dsmg11.nexstock.domain.model

enum class AppFeature(
    val title: String,
    val description: String,
    val sprint: Int,
    val allowedRoles: Set<UserRole>
) {
    CATALOGO("Catálogo", "Productos y proveedores", 1, UserRole.entries.toSet()),
    STOCK("Stock", "Consulta de existencias", 1, UserRole.entries.toSet()),
    PROVEEDORES("Proveedores", "Registro con validación de RUC", 1,
        setOf(UserRole.ADMINISTRADOR, UserRole.JEFE_LINEA)),
    ORDENES_COMPRA("Órdenes de compra", "Abastecimiento y seguimiento", 2,
        setOf(UserRole.ADMINISTRADOR, UserRole.JEFE_LINEA)),
    RECEPCION("Recepción", "Ingreso de mercadería", 2,
        setOf(UserRole.ADMINISTRADOR, UserRole.ALMACENERO)),
    DEVOLUCIONES("Devoluciones", "Devoluciones a proveedor", 2,
        setOf(UserRole.ADMINISTRADOR, UserRole.JEFE_LINEA)),
    DASHBOARD("Dashboard", "Indicadores logísticos", 2,
        setOf(UserRole.ADMINISTRADOR)),
    VENTAS("Salidas", "Ventas e historial de salidas", 3, UserRole.entries.toSet()),
    ROTACION("Rotación con IA", "Reclasificar y sugerir devoluciones", 3,
        setOf(UserRole.ADMINISTRADOR, UserRole.JEFE_LINEA)),
    ASISTENTE("Asistente IA", "Consultas por texto y voz", 3, UserRole.entries.toSet()),
    USUARIOS("Usuarios", "Roles y líneas asignadas", 1,
        setOf(UserRole.ADMINISTRADOR)),
    MAESTROS("Datos maestros", "Líneas, categorías y unidades", 1,
        setOf(UserRole.ADMINISTRADOR))
}