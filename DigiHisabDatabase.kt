package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CustomerEntity
import com.example.data.model.ReceiptEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.ShopProfileEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UdharEntryEntity
import com.example.data.model.UdharPaymentEntity

@Database(
    entities = [
        ShopProfileEntity::class,
        CustomerEntity::class,
        ServiceEntity::class,
        ReceiptEntity::class,
        TransactionEntity::class,
        UdharEntryEntity::class,
        UdharPaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DigiHisabDatabase : RoomDatabase() {
    abstract fun dao(): DigiHisabDao

    companion object {
        @Volatile
        private var INSTANCE: DigiHisabDatabase? = null

        fun getInstance(context: Context): DigiHisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DigiHisabDatabase::class.java,
                    "digihisab_accounting.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
