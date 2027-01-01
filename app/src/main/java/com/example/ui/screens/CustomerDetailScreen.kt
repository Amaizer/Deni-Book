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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.data.DebtEntity
import com.example.data.PaymentEntity
import com.example.domain.CustomerSummary
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.LedgerEntry
import com.example.domain.MoneyUtils
import com.example.domain.PhoneUtils
import com.example.ui.LocalAppStrings
import com.example.ui.components.AddDebtDialog
import com.example.ui.components.AddPaymentDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.ReminderDialog
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppOnGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    summary: CustomerSummary,
    todayEpochDay: Long,
    onBack: () -> Unit,
    onUpdateCustomer: (CustomerEntity, String, String, String) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onAddDebt: (amountCents: Long, item: String, dateEpochDay: Long, dueDateEpochDay: Long) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit,
    onAddPayment: (amountCents: Long, note: String, dateEpochDay: Long) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    snackbarHostState: SnackbarHostState? = null,
) {
    val strings = LocalAppStrings.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteCustomerDialog by remember { mutableStateOf(false) }
    var showAddDebtDialog by remember { mutableStateOf(false) }
    var showAddPaymentDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var debtToDelete by remember { mutableStateOf<DebtEntity?>(null) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    val entries = remember(summary) { LedgerCalculator.buildLedgerEntries(summary) }
    val normalizedPhone = remember(summary.customer.phone) {
        PhoneUtils.normalizeForWhatsAppDisplay(summary.customer.phone)
    }

    if (showEditDialog) {
        CustomerFormDialog(
            initialCustomer = summary.customer,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, notes ->
                onUpdateCustomer(summary.customer, name, phone, notes)
                showEditDialog = false
            },
        )
    }

    if (showDeleteCustomerDialog) {
        ConfirmDeleteDialog(
            title = strings.deleteCustomerTitle,
            message = strings.deleteCustomerMessage(summary.customer.name),
            onConfirm = {
                showDeleteCustomerDialog = false
                onDeleteCustomer(summary.customer)
            },
            onDismiss = { showDeleteCustomerDialog = false },
        )
    }

    if (showAddDebtDialog) {
        AddDebtDialog(
            todayEpochDay = todayEpochDay,
            onDismiss = { showAddDebtDialog = false },
            onSave = { amount, item, date, due ->
                onAddDebt(amount, item, date, due)
                showAddDebtDialog = false
            },
        )
    }

    if (showAddPaymentDialog) {
        AddPaymentDialog(
            currentBalanceCents = summary.balanceCents,
            todayEpochDay = todayEpochDay,
            onDismiss = { showAddPaymentDialog = false },
            onSave = { amount, note, date ->
                onAddPayment(amount, note, date)
                showAddPaymentDialog = false
            },
        )
    }

    if (showReminderDialog) {
        ReminderDialog(
            customerName = summary.customer.name,
            rawPhone = summary.customer.phone,
            balanceCents = summary.balanceCents,
            dueDateEpochDay = summary.earliestUnpaidDueDay,
            onFeedback = onShowMessage,
            onDismiss = { showReminderDialog = false },
        )
    }

    debtToDelete?.let { debt ->
        ConfirmDeleteDialog(
            title = strings.deleteDebtTitle,
            message = strings.deleteDebtMessage(MoneyUtils.formatKsh(debt.amountCents)),
            onConfirm = {
                onDeleteDebt(debt)
                debtToDelete = null
            },
            onDismiss = { debtToDelete = null },
        )
    }

    paymentToDelete?.let { payment ->
        ConfirmDeleteDialog(
            title = strings.deletePaymentTitle,
            message = strings.deletePaymentMessage(MoneyUtils.formatKsh(payment.amountCents)),
            onConfirm = {
                onDeletePayment(payment)
                paymentToDelete = null
            },
            onDismiss = { paymentToDelete = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(snackbarHostState)
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = summary.customer.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("detail_edit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = strings.edit,
                        )
                    }
                    IconButton(
                        onClick = { showDeleteCustomerDialog = true },
                        modifier = Modifier.testTag("detail_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Contact info card
                if (summary.customer.phone.isNotBlank() || summary.customer.notes.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (summary.customer.phone.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Phone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = normalizedPhone ?: summary.customer.phone,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                if (summary.customer.notes.isNotBlank()) {
                                    Text(
                                        text = summary.customer.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Balance card
                item {
                    val cardBg = when {
                        summary.isOverdue -> MaterialTheme.colorScheme.errorContainer
                        summary.balanceCents == 0L -> PaidGreenContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val cardFg = when {
                        summary.isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                        summary.balanceCents == 0L -> PaidGreen
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.currentBalance,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cardFg.copy(alpha = 0.85f),
                                )
                                if (summary.isOverdue) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.badgeOverdue,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                } else if (summary.balanceCents == 0L) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = PaidGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                text = MoneyUtils.formatKsh(summary.balanceCents),
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                color = if (summary.isOverdue) MaterialTheme.colorScheme.error else cardFg,
                                modifier = Modifier.testTag("detail_balance_text"),
                            )
                            if (summary.isOverdue) {
                                Text(
                                    text = strings.overdueAmountLabel(MoneyUtils.formatKsh(summary.overdueCents)),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            } else if (summary.balanceCents == 0L) {
                                Text(
                                    text = strings.settledNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PaidGreen,
                                )
                            } else if (summary.earliestUnpaidDueDay != null) {
                                Text(
                                    text = strings.dueLabel(
                                        DateUtils.formatShortDate(summary.earliestUnpaidDueDay, strings.language)
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cardFg.copy(alpha = 0.85f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.totalDebtsShort,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cardFg.copy(alpha = 0.75f),
                                    )
                                    Text(
                                        text = MoneyUtils.formatKsh(summary.totalDebtsCents),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        color = cardFg,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.totalPaidShort,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cardFg.copy(alpha = 0.75f),
                                    )
                                    Text(
                                        text = MoneyUtils.formatKsh(summary.totalPaidCents),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        color = cardFg,
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary big action buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { showAddDebtDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("detail_add_debt_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.addDebt, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    if (summary.balanceCents > 0L) {
                                        showAddPaymentDialog = true
                                    } else {
                                        onShowMessage(strings.noBalanceToPay)
                                    }
                                },
                                enabled = summary.balanceCents > 0L,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PaidGreen,
                                    contentColor = WhatsAppOnGreen,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("detail_add_payment_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.recordPayment, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (summary.balanceCents > 0L) {
                                    showReminderDialog = true
                                } else {
                                    onShowMessage(strings.noBalanceToRemind)
                                }
                            },
                            enabled = summary.balanceCents > 0L,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (summary.balanceCents > 0L) WhatsAppGreen else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = WhatsAppGreen,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("detail_remind_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.sendReminder,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // History section header
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.historyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (entries.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.historyEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(
                        items = entries,
                        key = { it.key },
                    ) { entry ->
                        when (entry) {
                            is LedgerEntry.Debt -> DebtHistoryCard(
                                debt = entry.entity,
                                todayEpochDay = todayEpochDay,
                                onDelete = { debtToDelete = entry.entity },
                            )
                            is LedgerEntry.Payment -> PaymentHistoryCard(
                                payment = entry.entity,
                                todayEpochDay = todayEpochDay,
                                onDelete = { paymentToDelete = entry.entity },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtHistoryCard(
    debt: DebtEntity,
    todayEpochDay: Long,
    onDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_debt_${debt.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = debt.item.ifBlank { strings.defaultDebtItem },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.debtEntryTag} • ${DateUtils.formatRelativeDate(debt.dateEpochDay, todayEpochDay, strings.language)} • ${strings.dueLabel(DateUtils.formatShortDate(debt.dueDateEpochDay, strings.language))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "+${MoneyUtils.formatKsh(debt.amountCents)}",
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_debt_${debt.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PaymentHistoryCard(
    payment: PaymentEntity,
    todayEpochDay: Long,
    onDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_payment_${payment.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = payment.note.ifBlank { strings.defaultPaymentNote },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.paymentEntryTag} • ${DateUtils.formatRelativeDate(payment.dateEpochDay, todayEpochDay, strings.language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "-${MoneyUtils.formatKsh(payment.amountCents)}",
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = PaidGreen,
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_payment_${payment.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
