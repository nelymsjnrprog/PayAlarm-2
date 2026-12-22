package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.FormatUtils
import com.example.data.local.entity.WorkerEntity
import com.example.domain.model.PayCycle
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PaymentWithWorker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FinancialCard
import com.example.ui.components.StatusPill
import com.example.ui.state.PayAlarmUiState
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700

private enum class PaymentFilter(val labelRes: Int) {
    ALL(R.string.payments_filter_all),
    UPCOMING(R.string.payments_filter_upcoming),
    OVERDUE(R.string.payments_filter_overdue),
    PAID(R.string.payments_filter_paid)
}

@Composable
fun PaymentsScreen(
    uiState: PayAlarmUiState,
    onSchedulePayment: (
        workerId: Long,
        amountCents: Long,
        dueAtMillis: Long,
        payCycle: PayCycle,
        alarmEnabled: Boolean,
        notes: String
    ) -> Unit,
    onMarkPaid: (Long) -> Unit,
    onToggleAlarm: (PaymentWithWorker) -> Unit,
    onDeletePayment: (Long) -> Unit,
    onNavigateToWorkers: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(PaymentFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    val now = remember { System.currentTimeMillis() }

    val filteredPayments = remember(uiState.payments, selectedFilter, now) {
        when (selectedFilter) {
            PaymentFilter.ALL -> uiState.payments
            PaymentFilter.UPCOMING -> uiState.payments.filter {
                it.status != PaymentStatus.PAID && !it.isOverdue(now)
            }
            PaymentFilter.OVERDUE -> uiState.payments.filter { it.isOverdue(now) }
            PaymentFilter.PAID -> uiState.payments.filter { it.status == PaymentStatus.PAID }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.payments_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.payments_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(stringResource(filter.labelRes)) }
                        )
                    }
                }
            }

            if (filteredPayments.isEmpty()) {
                item {
                    val hasWorkers = uiState.workers.isNotEmpty()
                    EmptyStateCard(
                        icon = Icons.Outlined.Payments,
                        title = stringResource(R.string.payments_empty_title),
                        body = if (hasWorkers) {
                            stringResource(R.string.payments_empty_body)
                        } else {
                            "Add at least one worker before scheduling payment reminders."
                        },
                        primaryActionLabel = if (hasWorkers) {
                            stringResource(R.string.payments_add)
                        } else {
                            stringResource(R.string.workers_add)
                        },
                        onPrimaryAction = {
                            if (hasWorkers) showAddSheet = true else onNavigateToWorkers()
                        }
                    )
                }
            } else {
                items(filteredPayments, key = { it.id }) { payment ->
                    PaymentScheduleCard(
                        payment = payment,
                        nowMillis = now,
                        onMarkPaid = { onMarkPaid(payment.id) },
                        onToggleAlarm = { onToggleAlarm(payment) },
                        onDelete = { onDeletePayment(payment.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (uiState.workers.isNotEmpty()) showAddSheet = true else onNavigateToWorkers()
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("schedule_payment_fab")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.payments_add)
            )
        }
    }

    if (showAddSheet && uiState.workers.isNotEmpty()) {
        SchedulePaymentSheet(
            workers = uiState.workers,
            currencySymbol = uiState.settings.currency.symbol,
            onDismiss = { showAddSheet = false },
            onSave = { workerId, amountCents, dueMillis, cycle, alarmEnabled, notes ->
                onSchedulePayment(workerId, amountCents, dueMillis, cycle, alarmEnabled, notes)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun PaymentScheduleCard(
    payment: PaymentWithWorker,
    nowMillis: Long,
    onMarkPaid: () -> Unit,
    onToggleAlarm: () -> Unit,
    onDelete: () -> Unit
) {
    val isOverdue = payment.isOverdue(nowMillis)
    val isPaid = payment.status == PaymentStatus.PAID

    FinancialCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.workerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Due ${FormatUtils.formatDateTime(payment.dueAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = FormatUtils.formatMoney(payment.amountCents, payment.currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        isPaid -> StatusPill(
                            label = "Paid",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        isOverdue -> StatusPill(
                            label = "Overdue",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                        else -> StatusPill(
                            label = "Upcoming",
                            containerColor = Amber100,
                            contentColor = Amber700
                        )
                    }
                    StatusPill(
                        label = payment.payCycle.label,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isPaid) {
                        IconButton(onClick = onToggleAlarm) {
                            Icon(
                                imageVector = if (payment.alarmEnabled) {
                                    Icons.Outlined.AlarmOn
                                } else {
                                    Icons.Outlined.AlarmOff
                                },
                                contentDescription = if (payment.alarmEnabled) {
                                    "Disable alarm"
                                } else {
                                    "Enable alarm"
                                },
                                tint = if (payment.alarmEnabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!isPaid) {
                OutlinedButton(
                    onClick = onMarkPaid,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.payments_mark_paid))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SchedulePaymentSheet(
    workers: List<WorkerEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long, PayCycle, Boolean, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedWorker by remember { mutableStateOf(workers.first()) }
    var amountText by remember {
        mutableStateOf(
            if (selectedWorker.defaultAmountCents > 0L) {
                (selectedWorker.defaultAmountCents / 100.0).toString()
            } else ""
        )
    }
    var selectedDuePresetIndex by remember { mutableIntStateOf(1) }
    var selectedCycle by remember { mutableStateOf(selectedWorker.payCycle) }
    var alarmEnabled by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val duePresets = remember {
        val now = System.currentTimeMillis()
        listOf(
            "In 15 min" to (now + 15 * 60_000L),
            "Tomorrow" to (now + 24 * 60 * 60_000L),
            "In 7 days" to (now + 7 * 24 * 60 * 60_000L),
            "In 30 days" to (now + 30L * 24 * 60 * 60_000L)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.payments_add),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Select Worker",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                workers.forEach { worker ->
                    FilterChip(
                        selected = selectedWorker.id == worker.id,
                        onClick = {
                            selectedWorker = worker
                            selectedCycle = worker.payCycle
                            if (worker.defaultAmountCents > 0L) {
                                amountText = (worker.defaultAmountCents / 100.0).toString()
                            }
                        },
                        label = { Text(worker.name) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                label = { Text("Payment Amount ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = errorText != null,
                supportingText = errorText?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_amount_input")
            )

            Text(
                text = "Due Date",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                duePresets.forEachIndexed { index, pair ->
                    FilterChip(
                        selected = selectedDuePresetIndex == index,
                        onClick = { selectedDuePresetIndex = index },
                        label = { Text(pair.first) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arm Native AlarmManager",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Fires offline even if app is closed or restarted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = alarmEnabled,
                    onCheckedChange = { alarmEnabled = it }
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val cents = FormatUtils.parseAmountToCents(amountText)
                        if (cents == null || cents <= 0L) {
                            errorText = "Enter a valid payment amount."
                        } else {
                            onSave(
                                selectedWorker.id,
                                cents,
                                duePresets[selectedDuePresetIndex].second,
                                selectedCycle,
                                alarmEnabled,
                                notes
                            )
                        }
                    },
                    modifier = Modifier.testTag("save_payment_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
