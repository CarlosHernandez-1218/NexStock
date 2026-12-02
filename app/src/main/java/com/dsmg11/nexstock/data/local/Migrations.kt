package com.dsmg11.nexstock.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Versión 5 → 6 (MOV-74): agrega la columna del documento del proveedor a las recepciones.
// Al ser una migración real, las recepciones guardadas sin internet NO se pierden al actualizar la app.
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE receptions ADD COLUMN documentJson TEXT")
    }
}
