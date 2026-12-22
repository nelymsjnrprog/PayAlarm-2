package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.FormatUtils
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
import com.example.service.update.AppUpdateInfo
import com.example.service.update.UpdateCheckResult
import com.example.service.update.UpdateCheckerService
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

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null
)

data class PayAlarmUiState(
    val workers: List<WorkerEntity> = emptyList(),
    val payments: List<PaymentWithWorker> = emptyList(),
    val alarms: List<AlarmRecordEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val permissions: PermissionStatus = PermissionStatus(),
    val updateState: UpdateUiState = UpdateUiState(),
    val message: String? = null
)

class PayAlarmViewModel(
    private val workerService: WorkerService,
    private val paymentService: PaymentService,
    private val alarmService: AlarmService,
    private val notificationService: NotificationService,
    private val settingsStore: AppSettingsStore,
    private val updateCheckerService: UpdateCheckerService
) : ViewModel() {

    private val _permissions = MutableStateFlow(readPermissionStatus())
    private val _updateState = MutableStateFlow(UpdateUiState())
    private val _message = MutableStateFlow<String?>(null)
    private var didAutoCheckThisSession = false

    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<PayAlarmUiState> = combine(
        workerService.workersFlow,
        paymentService.paymentsFlow,
        alarmService.alarmsFlow,
        settingsStore.settingsFlow,
        _permissions,
        _updateState,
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
        val updateState = values[5] as UpdateUiState
        val msg = values[6] as String?

        val now = System.currentTimeMillis()
        val startOfToday = FormatUtils.startOfDayMillis(now)

        val unpaidPayments = payments.filter { it.status != PaymentStatus.PAID }
        val overduePayments = unpaidPayments.filter { it.dueAtMillis < startOfToday }
        val upcomingPayments = unpaidPayments
            .filter { it.dueAtMillis >= startOfToday }
            .sortedBy { it.dueAtMillis }

        // Group upcoming payments by calendar day and sum ONLY the earliest upcoming day.
        val nextDayPayments = if (upcomingPayments.isEmpty()) {
            emptyList()
        } else {
            val earliestDayKey = FormatUtils.dayKey(upcomingPayments.first().dueAtMillis)
            upcomingPayments.filter { FormatUtils.dayKey(it.dueAtMillis) == earliestDayKey }
        }
        val nextDayMatchingCurrency = nextDayPayments.filter { it.currencyCode == settings.currency.code }
        val summedDayPayments = nextDayMatchingCurrency.ifEmpty { nextDayPayments }
        val upcomingDueTotalCents = summedDayPayments.sumOf { it.amountCents }
        val upcomingDueCurrency = summedDayPayments.firstOrNull()?.currencyCode ?: settings.currency.code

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
            updateState = updateState,
            message = msg,
            metrics = DashboardMetrics(
                activeWorkerCount = workers.count { it.isActive },
                upcomingPaymentCount = upcomingPayments.size,
                overduePaymentCount = overduePayments.size,
                armedAlarmCount = activeAlarms.size,
                upcomingDueTotalCents = upcomingDueTotalCents,
                upcomingDueCurrencyCode = upcomingDueCurrency,
                upcomingDueDateMillis = nextDayPayments.firstOrNull()?.dueAtMillis,
                upcomingDueCount = nextDayPayments.size,
                nextAlarmMillis = nextAlarm?.triggerAtMillis,
                nextAlarmLabel = nextAlarm?.label
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PayAlarmUiState(permissions = readPermissionStatus())
    )

    init {
        viewModelScope.launch {
            val settings = settingsStore.getSnapshot()
            val oneDayMillis = 24 * 60 * 60 * 1_000L
            val isDueForCheck = System.currentTimeMillis() - settings.lastUpdateCheckMillis >= oneDayMillis
            if (settings.autoCheckUpdates && isDueForCheck && !didAutoCheckThisSession) {
                didAutoCheckThisSession = true
                runUpdateCheck(manual = false)
            }
        }
    }

    fun refreshPermissions() {
        _permissions.value = readPermissionStatus()
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun checkForUpdatesNow() {
        viewModelScope.launch {
            runUpdateCheck(manual = true)
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = _updateState.value.copy(availableUpdate = null)
    }

    fun updateAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setAutoCheckUpdates(enabled)
            _message.value = if (enabled) {
                "Daily update checks enabled."
            } else {
                "Auto-update checks turned off."
            }
        }
    }

    private suspend fun runUpdateCheck(manual: Boolean) {
        if (_updateState.value.isChecking) return
        _updateState.value = _updateState.value.copy(isChecking = true)
        val result = updateCheckerService.checkForUpdate()
        settingsStore.setLastUpdateCheckMillis(System.currentTimeMillis())

        when (result) {
            is UpdateCheckResult.UpdateAvailable -> {
                _updateState.value = UpdateUiState(
                    isChecking = false,
                    availableUpdate = result.info
                )
            }
            is UpdateCheckResult.UpToDate -> {
                _updateState.value = _updateState.value.copy(isChecking = false)
                if (manual) _message.value = "PayAlarm is up to date."
            }
            is UpdateCheckResult.Error -> {
                _updateState.value = _updateState.value.copy(isChecking = false)
                if (manual) _message.value = result.message
            }
        }
    }

    fun addWorker(
        name: String,
        role: String,
        phoneOrRef: String,
        defaultAmountCents: Long,
        payCycle: PayCycle,
        startDateMillis: Long,
        scheduleFirstPayment: Boolean,
        notes: String
    ) {
        if (name.isBlank()) {
            _message.value = "Enter a worker name."
            return
        }
        viewModelScope.launch {
            val settings = uiState.value.settings
            val workerId = workerService.addWorker(
                name = name,
                role = role,
                phoneOrRef = phoneOrRef,
                defaultAmountCents = defaultAmountCents,
                currencyCode = settings.currency.code,
                payCycle = payCycle,
                startDateMillis = startDateMillis,
                notes = notes
            )
            if (scheduleFirstPayment && defaultAmountCents > 0L) {
                val firstDueMillis = FormatUtils.calculateFirstDueMillis(startDateMillis, payCycle)
                paymentService.schedulePayment(
                    workerId = workerId,
                    amountCents = defaultAmountCents,
                    currencyCode = settings.currency.code,
                    dueAtMillis = firstDueMillis,
                    leadMinutes = settings.defaultLeadTime.minutesBefore,
                    payCycle = payCycle,
                    alarmEnabled = true,
                    notes = notes
                )
                _message.value = "Worker added & first alarm set."
            } else {
                _message.value = "Worker saved."
            }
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
                "Payment scheduled & alarm set."
            } else {
                "Payment scheduled."
            }
        }
    }

    fun markPaymentPaid(paymentId: Long) {
        viewModelScope.launch {
            paymentService.markAsPaid(paymentId)
            _message.value = "Marked paid."
        }
    }

    fun togglePaymentAlarm(payment: PaymentWithWorker) {
        viewModelScope.launch {
            paymentService.toggleAlarm(payment)
            _message.value = if (payment.alarmEnabled) "Alarm off." else "Alarm armed."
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
                "No active alarms."
            } else {
                "Re-synced $count alarm(s)."
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            refreshPermissions()
            val sent = notificationService.showTestNotification(uiState.value.settings)
            _message.value = if (sent) {
                "Test alert sent."
            } else {
                "Enable notifications first."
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
            _message.value = "Paid history cleared."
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
            settingsStore: AppSettingsStore,
            updateCheckerService: UpdateCheckerService
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PayAlarmViewModel(
                    workerService = workerService,
                    paymentService = paymentService,
                    alarmService = alarmService,
                    notificationService = notificationService,
                    settingsStore = settingsStore,
                    updateCheckerService = updateCheckerService
                ) as T
            }
        }
    }
}
