package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.FormatUtils
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PaymentWithWorker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FinancialCard
import com.example.ui.components.MetricTile
import com.example.ui.components.OfflineTrustBadge
import com.example.ui.components.PermissionStatusRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.PayAlarmUiState
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite

@Composable
fun OverviewScreen(
    uiState: PayAlarmUiState,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onOpenWorkers: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenAlarms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val upcomingPayments = uiState.payments
        .filter { it.status != PaymentStatus.PAID }
        .take(4)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.overview_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OfflineTrustBadge()
                }
            }

            item {
                NavyCommandCard(
                    totalPending = FormatUtils.formatMoney(
                        uiState.metrics.totalPendingCents,
                        uiState.settings.currency.code
                    ),
                    nextAlarmLabel = uiState.metrics.nextAlarmLabel,
                    nextAlarmMillis = uiState.metrics.nextAlarmMillis,
                    onAddWorker = onOpenWorkers,
                    onSchedulePayment = onOpenPayments
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTile(
                        label = stringResource(R.string.overview_active_workers),
                        value = uiState.metrics.activeWorkerCount.toString(),
                        icon = Icons.Outlined.Group,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.overview_pending_payments),
                        value = uiState.metrics.pendingPaymentCount.toString(),
                        icon = Icons.Outlined.Payments,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.overview_armed_alarms),
                        value = uiState.metrics.armedAlarmCount.toString(),
                        icon = Icons.Outlined.AccessAlarm,
                        accent = if (uiState.metrics.overduePaymentCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                FinancialCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.overview_system_readiness),
                            actionLabel = "Monitor",
                            onActionClick = onOpenAlarms
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PermissionStatusRow(
                            title = stringResource(R.string.alarms_notification_permission),
                            description = "Required to display payment alarm alerts offline.",
                            granted = uiState.permissions.hasNotificationPermission,
                            actionLabel = stringResource(R.string.action_enable),
                            onActionClick = onRequestNotificationPermission
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        PermissionStatusRow(
                            title = stringResource(R.string.alarms_exact_permission),
                            description = "Ensures payment reminders trigger at the exact minute.",
                            granted = uiState.permissions.canScheduleExactAlarms,
                            actionLabel = stringResource(R.string.action_open_settings),
                            onActionClick = onRequestExactAlarmPermission
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = stringResource(R.string.overview_recent_activity),
                    actionLabel = if (upcomingPayments.isNotEmpty()) "View All" else null,
                    onActionClick = if (upcomingPayments.isNotEmpty()) onOpenPayments else null
                )
            }

            if (upcomingPayments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Shield,
                        title = stringResource(R.string.overview_empty_schedule_title),
                        body = stringResource(R.string.overview_empty_schedule_body),
                        primaryActionLabel = stringResource(R.string.overview_cta_add_worker),
                        onPrimaryAction = onOpenWorkers
                    )
                }
            } else {
                items(upcomingPayments, key = { it.id }) { payment ->
                    OverviewPaymentPreviewRow(payment = payment)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun NavyCommandCard(
    totalPending: String,
    nextAlarmLabel: String?,
    nextAlarmMillis: Long?,
    onAddWorker: () -> Unit,
    onSchedulePayment: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Navy900,
        contentColor = PureWhite
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.overview_total_due),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.72f)
                )
                Text(
                    text = totalPending,
                    style = MaterialTheme.typography.displaySmall,
                    color = PureWhite
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Navy800
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.overview_next_alarm),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.7f)
                        )
                        Text(
                            text = if (nextAlarmMillis != null && nextAlarmLabel != null) {
                                "$nextAlarmLabel • ${FormatUtils.formatDateTime(nextAlarmMillis)}"
                            } else {
                                stringResource(R.string.overview_no_alarm)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = PureWhite
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddWorker,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = PureWhite
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_add_worker_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.overview_cta_add_worker),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onSchedulePayment,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        PureWhite.copy(alpha = 0.28f)
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_schedule_payment_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Schedule",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewPaymentPreviewRow(payment: PaymentWithWorker) {
    val isOverdue = payment.isOverdue(System.currentTimeMillis())
    FinancialCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = payment.workerName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = payment.workerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = FormatUtils.formatDateTime(payment.dueAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatMoney(payment.amountCents, payment.currencyCode),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (isOverdue) {
                    StatusPill(
                        label = "Overdue",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                } else {
                    StatusPill(
                        label = payment.payCycle.label,
                        containerColor = Amber100,
                        contentColor = Amber700
                    )
                }
            }
        }
    }
}
