package com.dsmg11.nexstock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserProfileEntity::class, ProductEntity::class, ReceptionEntity::class],
    version = 6,          // 6: columna documentJson en receptions (MOV-74), ver Migrations.kt
    exportSchema = false
)
abstract class NexStockDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun productDao(): ProductDao
    abstract fun receptionDao(): ReceptionDao
}
