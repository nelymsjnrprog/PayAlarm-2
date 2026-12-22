package com.example

import android.app.Application
import com.example.data.local.database.PayAlarmDatabase
import com.example.data.settings.AppSettingsStore
import com.example.service.alarm.AlarmService
import com.example.service.notification.NotificationService
import com.example.service.payment.PaymentService
import com.example.service.update.UpdateCheckerService
import com.example.service.worker.WorkerService

class PayAlarmApplication : Application() {

    val database: PayAlarmDatabase by lazy { PayAlarmDatabase.getInstance(this) }
    val settingsStore: AppSettingsStore by lazy { AppSettingsStore(this) }
    val notificationService: NotificationService by lazy { NotificationService(this) }
    val alarmService: AlarmService by lazy { AlarmService(this, database.alarmDao()) }
    val workerService: WorkerService by lazy { WorkerService(database.workerDao()) }
    val updateCheckerService: UpdateCheckerService by lazy { UpdateCheckerService() }
    val paymentService: PaymentService by lazy {
        PaymentService(
            paymentDao = database.paymentDao(),
            workerDao = database.workerDao(),
            alarmDao = database.alarmDao(),
            alarmService = alarmService
        )
    }

    override fun onCreate() {
        super.onCreate()
        notificationService.ensureChannels()
    }
}
