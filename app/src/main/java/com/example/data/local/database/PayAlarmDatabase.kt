package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.dao.AlarmDao
import com.example.data.local.dao.PaymentDao
import com.example.data.local.dao.WorkerDao
import com.example.data.local.entity.AlarmRecordEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.WorkerEntity

@Database(
    entities = [
        WorkerEntity::class,
        PaymentEntity::class,
        AlarmRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PayAlarmDatabase : RoomDatabase() {
    abstract fun workerDao(): WorkerDao
    abstract fun paymentDao(): PaymentDao
    abstract fun alarmDao(): AlarmDao

    companion object {
        private const val DATABASE_NAME = "payalarm_local.db"

        @Volatile
        private var instance: PayAlarmDatabase? = null

        fun getInstance(context: Context): PayAlarmDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PayAlarmDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
