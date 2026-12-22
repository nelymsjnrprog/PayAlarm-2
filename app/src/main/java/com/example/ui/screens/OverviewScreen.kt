package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
    val startOfToday = FormatUtils.startOfDayMillis(System.currentTimeMillis())
    val upcomingPayments = uiState.payments
        .filter { it.status != PaymentStatus.PAID && it.dueAtMillis >= startOfToday }
        .sortedBy { it.dueAtMillis }
        .take(5)

    val dueDateMillis = uiState.metrics.upcomingDueDateMillis
    val dueCount = uiState.metrics.upcomingDueCount
    val dueSubtitle = when {
        dueDateMillis == null -> stringResource(R.string.overview_no_alarm)
        dueCount == 1 -> "${FormatUtils.formatDayLabel(dueDateMillis)} • 1 worker"
        else -> "${FormatUtils.formatDayLabel(dueDateMillis)} • $dueCount workers"
    }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OfflineTrustBadge()
                }
            }

            item {
                NavyCommandCard(
                    upcomingDueTotal = FormatUtils.formatMoney(
                        uiState.metrics.upcomingDueTotalCents,
                        uiState.metrics.upcomingDueCurrencyCode
                    ),
                    dueSubtitle = dueSubtitle,
                    hasUpcoming = dueDateMillis != null,
                    onAddWorker = onOpenWorkers,
                    onSchedulePayment = onOpenPayments
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        value = uiState.metrics.upcomingPaymentCount.toString(),
                        icon = Icons.Outlined.Payments,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.overview_armed_alarms),
                        value = uiState.metrics.armedAlarmCount.toString(),
                        icon = Icons.Outlined.AccessAlarm,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Compact 1-row alarm readiness pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReadinessChip(
                        label = stringResource(R.string.alarms_notification_permission),
                        granted = uiState.permissions.hasNotificationPermission,
                        onClick = {
                            if (!uiState.permissions.hasNotificationPermission) {
                                onRequestNotificationPermission()
                            } else {
                                onOpenAlarms()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("readiness_notifications_chip")
                    )
                    ReadinessChip(
                        label = stringResource(R.string.alarms_exact_permission),
                        granted = uiState.permissions.canScheduleExactAlarms,
                        onClick = {
                            if (!uiState.permissions.canScheduleExactAlarms) {
                                onRequestExactAlarmPermission()
                            } else {
                                onOpenAlarms()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("readiness_exact_alarms_chip")
                    )
                }
            }

            item {
                SectionHeader(
                    title = stringResource(R.string.overview_recent_activity),
                    actionLabel = if (upcomingPayments.isNotEmpty()) "All" else null,
                    onActionClick = if (upcomingPayments.isNotEmpty()) onOpenPayments else null
                )
            }

            if (upcomingPayments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CalendarMonth,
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

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun NavyCommandCard(
    upcomingDueTotal: String,
    dueSubtitle: String,
    hasUpcoming: Boolean,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.overview_total_due),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.72f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hasUpcoming) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                    } else {
                        Navy800
                    }
                ) {
                    Text(
                        text = dueSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = upcomingDueTotal,
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite
            )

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
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.28f)),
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
                        text = stringResource(R.string.overview_cta_schedule_payment),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadinessChip(
    label: String,
    granted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (granted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        border = BorderStroke(
            1.dp,
            if (granted) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.error
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OverviewPaymentPreviewRow(payment: PaymentWithWorker) {
    FinancialCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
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
                    text = "${FormatUtils.formatDayLabel(payment.dueAtMillis)} • ${FormatUtils.formatTimeOnly(payment.dueAtMillis)}",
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
                Spacer(modifier = Modifier.height(3.dp))
                StatusPill(
                    label = payment.payCycle.label,
                    containerColor = Amber100,
                    contentColor = Amber700
                )
            }
        }
    }
}
