package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.FormatUtils
import com.example.data.local.entity.WorkerEntity
import com.example.domain.model.PayCycle
import com.example.ui.components.DateTimePickerRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FinancialCard
import com.example.ui.components.StatusPill
import com.example.ui.state.PayAlarmUiState
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkersScreen(
    uiState: PayAlarmUiState,
    onAddWorker: (
        name: String,
        role: String,
        phoneOrRef: String,
        defaultAmountCents: Long,
        payCycle: PayCycle,
        startDateMillis: Long,
        scheduleFirstPayment: Boolean,
        notes: String
    ) -> Unit,
    onToggleActive: (WorkerEntity) -> Unit,
    onDeleteWorker: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }

    val filteredWorkers = remember(uiState.workers, searchQuery) {
        if (searchQuery.isBlank()) uiState.workers
        else uiState.workers.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.role.contains(searchQuery, ignoreCase = true)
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
                Text(
                    text = stringResource(R.string.workers_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (uiState.workers.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search workers") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workers_search_input")
                    )
                }
            }

            if (filteredWorkers.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Group,
                        title = stringResource(R.string.workers_empty_title),
                        body = stringResource(R.string.workers_empty_body),
                        primaryActionLabel = stringResource(R.string.workers_add),
                        onPrimaryAction = { showAddSheet = true }
                    )
                }
            } else {
                items(filteredWorkers, key = { it.id }) { worker ->
                    WorkerRowCard(
                        worker = worker,
                        onToggleActive = { onToggleActive(worker) },
                        onDelete = { onDeleteWorker(worker.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_worker_fab")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.workers_add)
            )
        }
    }

    if (showAddSheet) {
        AddWorkerBottomSheet(
            currencySymbol = uiState.settings.currency.symbol,
            onDismiss = { showAddSheet = false },
            onSave = { name, role, phone, amountCents, cycle, startMillis, autoSchedule, notes ->
                onAddWorker(name, role, phone, amountCents, cycle, startMillis, autoSchedule, notes)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun WorkerRowCard(
    worker: WorkerEntity,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    FinancialCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (worker.isActive) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = worker.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = worker.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = listOf(worker.role, worker.payCycle.label)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (worker.startDateMillis > 0L) {
                    Text(
                        text = "Starts ${FormatUtils.formatDateTime(worker.startDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (worker.defaultAmountCents > 0L) {
                    Text(
                        text = FormatUtils.formatMoney(worker.defaultAmountCents, worker.currencyCode),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                StatusPill(
                    label = stringResource(
                        if (worker.isActive) R.string.status_active else R.string.status_inactive
                    ),
                    containerColor = if (worker.isActive) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (worker.isActive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                    checked = worker.isActive,
                    onCheckedChange = { onToggleActive() }
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddWorkerBottomSheet(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, PayCycle, Long, Boolean, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.HOUR_OF_DAY, 1)
        }.timeInMillis
    }

    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedCycle by remember { mutableStateOf(PayCycle.MONTHLY) }
    var startDateMillis by remember { mutableLongStateOf(defaultStartMillis) }
    var scheduleFirstPayment by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewDueMillis = remember(startDateMillis, selectedCycle) {
        FormatUtils.calculateFirstDueMillis(startDateMillis, selectedCycle)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.workers_add),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text(stringResource(R.string.worker_name_label)) },
                isError = errorText != null,
                supportingText = errorText?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worker_name_input")
            )

            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = { Text("${stringResource(R.string.worker_rate_label)} ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worker_amount_input")
            )

            Text(
                text = stringResource(R.string.worker_cycle_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PayCycle.entries.forEach { cycle ->
                    FilterChip(
                        selected = selectedCycle == cycle,
                        onClick = { selectedCycle = cycle },
                        label = { Text(cycle.label) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.worker_start_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DateTimePickerRow(
                selectedMillis = startDateMillis,
                onDateTimeChange = { startDateMillis = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arm First Payment Alarm",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Due ${FormatUtils.formatDateTime(previewDueMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Switch(
                    checked = scheduleFirstPayment,
                    onCheckedChange = { scheduleFirstPayment = it }
                )
            }

            OutlinedTextField(
                value = role,
                onValueChange = { role = it },
                label = { Text(stringResource(R.string.worker_role_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(stringResource(R.string.worker_phone_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.worker_notes_label)) },
                maxLines = 2,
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
                        if (name.isBlank()) {
                            errorText = "Worker name is required."
                        } else {
                            val amountCents = FormatUtils.parseAmountToCents(rateText) ?: 0L
                            onSave(
                                name,
                                role,
                                phone,
                                amountCents,
                                selectedCycle,
                                startDateMillis,
                                scheduleFirstPayment,
                                notes
                            )
                        }
                    },
                    modifier = Modifier.testTag("save_worker_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
