package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CustomerEntity::class, DebtEntity::class, PaymentEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DeniBookDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun debtDao(): DebtDao
    abstract fun paymentDao(): PaymentDao

    companion object {
        @Volatile
        private var instance: DeniBookDatabase? = null

        fun getInstance(context: Context): DeniBookDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeniBookDatabase::class.java,
                    "deni_book.db",
                ).build().also { instance = it }
            }
        }
    }
}
