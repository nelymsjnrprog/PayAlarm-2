package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.AlarmRecordEntity
import com.example.data.local.entity.WorkerEntity
import com.example.data.settings.AppSettingsStore
import com.example.domain.model.AlarmSoundMode
import com.example.domain.model.AlarmStatus
import com.example.domain.model.AppSettings
import com.example.domain.model.CurrencyOption
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.LeadTimeOption
import com.example.domain.model.PayCycle
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PaymentWithWorker
import com.example.service.alarm.AlarmService
import com.example.service.notification.NotificationService
import com.example.service.payment.PaymentService
import com.example.service.worker.WorkerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
    val hasNotificationPermission: Boolean = false,
    val canScheduleExactAlarms: Boolean = false
)

data class PayAlarmUiState(
    val workers: List<WorkerEntity> = emptyList(),
    val payments: List<PaymentWithWorker> = emptyList(),
    val alarms: List<AlarmRecordEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val permissions: PermissionStatus = PermissionStatus(),
    val message: String? = null
)

class PayAlarmViewModel(
    private val workerService: WorkerService,
    private val paymentService: PaymentService,
    private val alarmService: AlarmService,
    private val notificationService: NotificationService,
    private val settingsStore: AppSettingsStore
) : ViewModel() {

    private val _permissions = MutableStateFlow(readPermissionStatus())
    private val _message = MutableStateFlow<String?>(null)

    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<PayAlarmUiState> = combine(
        workerService.workersFlow,
        paymentService.paymentsFlow,
        alarmService.alarmsFlow,
        settingsStore.settingsFlow,
        _permissions,
        _message
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val workers = values[0] as List<WorkerEntity>
        @Suppress("UNCHECKED_CAST")
        val payments = values[1] as List<PaymentWithWorker>
        @Suppress("UNCHECKED_CAST")
        val alarms = values[2] as List<AlarmRecordEntity>
        val settings = values[3] as AppSettings
        val permissions = values[4] as PermissionStatus
        val msg = values[5] as String?

        val now = System.currentTimeMillis()
        val pendingPayments = payments.filter { it.status != PaymentStatus.PAID }
        val overdueCount = pendingPayments.count { it.isOverdue(now) }
        val activeAlarms = alarms.filter {
            it.status == AlarmStatus.SCHEDULED || it.status == AlarmStatus.SNOOZED
        }
        val nextAlarm = activeAlarms.minByOrNull { it.triggerAtMillis }

        PayAlarmUiState(
            workers = workers,
            payments = payments,
            alarms = alarms,
            settings = settings,
            permissions = permissions,
            message = msg,
            metrics = DashboardMetrics(
                activeWorkerCount = workers.count { it.isActive },
                pendingPaymentCount = pendingPayments.size,
                overduePaymentCount = overdueCount,
                armedAlarmCount = activeAlarms.size,
                totalPendingCents = pendingPayments.sumOf { it.amountCents },
                nextAlarmMillis = nextAlarm?.triggerAtMillis,
                nextAlarmLabel = nextAlarm?.label
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PayAlarmUiState(permissions = readPermissionStatus())
    )

    fun refreshPermissions() {
        _permissions.value = readPermissionStatus()
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun addWorker(
        name: String,
        role: String,
        phoneOrRef: String,
        defaultAmountCents: Long,
        payCycle: PayCycle,
        notes: String
    ) {
        if (name.isBlank()) {
            _message.value = "Enter a worker name to continue."
            return
        }
        viewModelScope.launch {
            val currency = uiState.value.settings.currency.code
            workerService.addWorker(
                name = name,
                role = role,
                phoneOrRef = phoneOrRef,
                defaultAmountCents = defaultAmountCents,
                currencyCode = currency,
                payCycle = payCycle,
                notes = notes
            )
            _message.value = "Worker saved locally."
        }
    }

    fun toggleWorkerActive(worker: WorkerEntity) {
        viewModelScope.launch { workerService.toggleActive(worker) }
    }

    fun deleteWorker(workerId: Long) {
        viewModelScope.launch {
            workerService.deleteWorker(workerId)
            _message.value = "Worker removed."
        }
    }

    fun schedulePayment(
        workerId: Long,
        amountCents: Long,
        dueAtMillis: Long,
        payCycle: PayCycle,
        alarmEnabled: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val settings = uiState.value.settings
            paymentService.schedulePayment(
                workerId = workerId,
                amountCents = amountCents,
                currencyCode = settings.currency.code,
                dueAtMillis = dueAtMillis,
                leadMinutes = settings.defaultLeadTime.minutesBefore,
                payCycle = payCycle,
                alarmEnabled = alarmEnabled,
                notes = notes
            )
            _message.value = if (alarmEnabled) {
                "Payment scheduled and native alarm registered."
            } else {
                "Payment scheduled locally."
            }
        }
    }

    fun markPaymentPaid(paymentId: Long) {
        viewModelScope.launch {
            paymentService.markAsPaid(paymentId)
            _message.value = "Payment marked as paid. Alarm cancelled."
        }
    }

    fun togglePaymentAlarm(payment: PaymentWithWorker) {
        viewModelScope.launch {
            paymentService.toggleAlarm(payment)
            _message.value = if (payment.alarmEnabled) "Alarm disabled." else "Alarm armed."
        }
    }

    fun deletePayment(paymentId: Long) {
        viewModelScope.launch {
            paymentService.deletePayment(paymentId)
            _message.value = "Payment deleted."
        }
    }

    fun resyncAlarms() {
        viewModelScope.launch {
            val count = alarmService.rescheduleAllActiveAlarms()
            _message.value = if (count == 0) {
                "No active alarms waiting to re-sync."
            } else {
                "Re-registered $count active alarm(s) with AlarmManager."
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            refreshPermissions()
            val sent = notificationService.showTestNotification(uiState.value.settings)
            _message.value = if (sent) {
                "Local payment alarm notification dispatched."
            } else {
                "Grant notification permission to preview local alerts."
            }
        }
    }

    fun updateCurrency(option: CurrencyOption) {
        viewModelScope.launch { settingsStore.setCurrency(option) }
    }

    fun updateLeadTime(option: LeadTimeOption) {
        viewModelScope.launch { settingsStore.setLeadTime(option) }
    }

    fun updateSoundMode(mode: AlarmSoundMode) {
        viewModelScope.launch { settingsStore.setSoundMode(mode) }
    }

    fun updateVibration(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setVibrationEnabled(enabled) }
    }

    fun clearPaidHistory() {
        viewModelScope.launch {
            paymentService.clearPaidHistory()
            _message.value = "Paid payment history cleared."
        }
    }

    private fun readPermissionStatus(): PermissionStatus = PermissionStatus(
        hasNotificationPermission = notificationService.hasNotificationPermission(),
        canScheduleExactAlarms = alarmService.canScheduleExactAlarms()
    )

    companion object {
        fun factory(
            workerService: WorkerService,
            paymentService: PaymentService,
            alarmService: AlarmService,
            notificationService: NotificationService,
            settingsStore: AppSettingsStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PayAlarmViewModel(
                    workerService = workerService,
                    paymentService = paymentService,
                    alarmService = alarmService,
                    notificationService = notificationService,
                    settingsStore = settingsStore
                ) as T
            }
        }
    }
}
