package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PayAlarmDatabase : RoomDatabase() {
    abstract fun workerDao(): WorkerDao
    abstract fun paymentDao(): PaymentDao
    abstract fun alarmDao(): AlarmDao

    companion object {
        private const val DATABASE_NAME = "payalarm_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE workers ADD COLUMN start_date_millis INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        @Volatile
        private var instance: PayAlarmDatabase? = null

        fun getInstance(context: Context): PayAlarmDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PayAlarmDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
