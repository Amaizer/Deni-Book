package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.MoneyUtils
import com.example.ui.DeniBookUiState
import com.example.ui.LocalAppStrings
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer

@Composable
fun ReportsScreen(
    uiState: DeniBookUiState,
    onCustomerClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val dash = uiState.dashboard

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = strings.reportsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // Owed & Overdue
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ReportMetricCard(
                            label = strings.totalAllTimeOwed,
                            amountCents = dash.totalOwedCents,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = Icons.Rounded.AccountBalanceWallet,
                            testTag = "report_total_owed",
                            modifier = Modifier.weight(1f),
                        )
                        ReportMetricCard(
                            label = strings.overdueTotal,
                            amountCents = dash.totalOverdueCents,
                            containerColor = if (dash.totalOverdueCents > 0L) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (dash.totalOverdueCents > 0L) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            icon = Icons.Rounded.WarningAmber,
                            testTag = "report_total_overdue",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Collected This Week & This Month
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ReportMetricCard(
                            label = strings.collectedThisWeek,
                            amountCents = dash.collectedThisWeekCents,
                            containerColor = PaidGreenContainer,
                            contentColor = PaidGreen,
                            icon = Icons.Rounded.CalendarToday,
                            testTag = "report_collected_week",
                            modifier = Modifier.weight(1f),
                        )
                        ReportMetricCard(
                            label = strings.collectedThisMonth,
                            amountCents = dash.collectedThisMonthCents,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Rounded.CalendarMonth,
                            testTag = "report_collected_month",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Clean Canvas horizontal bar comparison
                item {
                    val maxValue = maxOf(
                        dash.totalOwedCents,
                        dash.collectedThisMonthCents,
                        dash.collectedThisWeekCents,
                        dash.totalOverdueCents,
                        1L,
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = strings.summaryComparison,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            ComparisonBarRow(
                                label = strings.totalAllTimeOwed,
                                valueCents = dash.totalOwedCents,
                                maxCents = maxValue,
                                barColor = MaterialTheme.colorScheme.primary,
                            )
                            ComparisonBarRow(
                                label = strings.overdueTotal,
                                valueCents = dash.totalOverdueCents,
                                maxCents = maxValue,
                                barColor = MaterialTheme.colorScheme.error,
                            )
                            ComparisonBarRow(
                                label = strings.collectedThisWeek,
                                valueCents = dash.collectedThisWeekCents,
                                maxCents = maxValue,
                                barColor = PaidGreen,
                            )
                            ComparisonBarRow(
                                label = strings.collectedThisMonth,
                                valueCents = dash.collectedThisMonthCents,
                                maxCents = maxValue,
                                barColor = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.recentPaymentsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (dash.recentPayments.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.recentPaymentsEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(
                        items = dash.recentPayments,
                        key = { it.first.id },
                    ) { (payment, customer) ->
                        Surface(
                            onClick = { if (customer != null) onCustomerClick(customer.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(PaidGreenContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = PaidGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = customer?.name ?: strings.unknownCustomer,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${payment.note.ifBlank { strings.defaultPaymentNote }} • ${DateUtils.formatRelativeDate(payment.dateEpochDay, uiState.todayEpochDay, strings.language)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = MoneyUtils.formatKsh(payment.amountCents),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = PaidGreen,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricCard(
    label: String,
    amountCents: Long,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 2,
            )
            Text(
                text = MoneyUtils.formatKsh(amountCents),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    valueCents: Long,
    maxCents: Long,
    barColor: Color,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val fraction = if (maxCents > 0L) (valueCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f) else 0f

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MoneyUtils.formatKsh(valueCents),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = radius,
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(width = size.width * fraction, height = size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}
