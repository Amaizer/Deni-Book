package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.domain.DateUtils
import com.example.domain.MoneyUtils
import com.example.domain.PhoneUtils
import com.example.domain.ReminderFormatter
import com.example.ui.LocalAppStrings
import com.example.ui.ReminderLauncher
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppOnGreen

@Composable
fun CustomerFormDialog(
    initialCustomer: CustomerEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, notes: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var notes by remember { mutableStateOf(initialCustomer?.notes ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    val normalizedPreview = remember(phone) {
        if (phone.isBlank()) null else PhoneUtils.normalizeForWhatsAppDisplay(phone)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCustomer == null) strings.newCustomerTitle else strings.editCustomerTitle,
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null && it.isNotBlank()) nameError = null
                    },
                    label = { Text(strings.nameLabel) },
                    placeholder = { Text(strings.nameHint) },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phoneLabel) },
                    placeholder = { Text(strings.phoneHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    supportingText = {
                        Text(
                            text = if (normalizedPreview != null) {
                                strings.phoneNormalizedPreview(normalizedPreview)
                            } else {
                                strings.callOrWhatsAppHint
                            },
                            color = if (normalizedPreview != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    placeholder = { Text(strings.notesHint) },
                    minLines = 2,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = strings.errorNameRequired
                    } else {
                        onSave(trimmed, phone.trim(), notes.trim())
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_customer_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_customer_button"),
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit,
) {
    val strings = LocalAppStrings.current
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(initialEpochDay)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(DateUtils.utcMillisToEpochDay(millis))
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.ok)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.cancel)
            }
        },
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun AddDebtDialog(
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onSave: (amountCents: Long, item: String, dateEpochDay: Long, dueDateEpochDay: Long) -> Unit,
) {
    val strings = LocalAppStrings.current
    var amountText by remember { mutableStateOf("") }
    var itemText by remember { mutableStateOf("") }
    var debtDate by remember { mutableLongStateOf(todayEpochDay) }
    var dueDate by remember { mutableLongStateOf(todayEpochDay + 7L) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var pickingDebtDate by remember { mutableStateOf(false) }
    var pickingDueDate by remember { mutableStateOf(false) }

    if (pickingDebtDate) {
        SimpleDatePickerDialog(
            initialEpochDay = debtDate,
            onDismiss = { pickingDebtDate = false },
            onDateSelected = { selected ->
                debtDate = selected
                if (dueDate < selected) dueDate = selected
                dateError = null
                pickingDebtDate = false
            },
        )
    }

    if (pickingDueDate) {
        SimpleDatePickerDialog(
            initialEpochDay = dueDate,
            onDismiss = { pickingDueDate = false },
            onDateSelected = { selected ->
                dueDate = selected
                dateError = if (selected < debtDate) strings.errorDueBeforeDate else null
                pickingDueDate = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = strings.addDebtTitle, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = { Text(strings.amountKshLabel) },
                    placeholder = { Text("e.g. 500") },
                    prefix = { Text("KSh ") },
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_amount_input"),
                )
                OutlinedTextField(
                    value = itemText,
                    onValueChange = { itemText = it },
                    label = { Text(strings.itemLabel) },
                    placeholder = { Text(strings.itemHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_item_input"),
                )

                DateSelectorRow(
                    label = strings.dateLabel,
                    value = DateUtils.formatRelativeDate(debtDate, todayEpochDay, strings.language),
                    actionLabel = strings.pickDate,
                    onClick = { pickingDebtDate = true },
                    testTag = "debt_date_button",
                )

                DateSelectorRow(
                    label = strings.dueDateLabel,
                    value = DateUtils.formatShortDate(dueDate, strings.language),
                    actionLabel = strings.pickDate,
                    onClick = { pickingDueDate = true },
                    testTag = "debt_due_date_button",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val chips = listOf(
                        7L to strings.quickIn7Days,
                        14L to strings.quickIn14Days,
                        30L to strings.quickIn30Days,
                    )
                    chips.forEach { (days, label) ->
                        FilterChip(
                            selected = dueDate == debtDate + days,
                            onClick = {
                                dueDate = debtDate + days
                                dateError = null
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                if (dateError != null) {
                    Text(
                        text = dateError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = MoneyUtils.parsePositiveAmountCents(amountText)
                    if (cents == null) {
                        amountError = strings.errorAmountInvalid
                        return@Button
                    }
                    if (dueDate < debtDate) {
                        dateError = strings.errorDueBeforeDate
                        return@Button
                    }
                    onSave(cents, itemText.trim(), debtDate, dueDate)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_debt_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
fun AddPaymentDialog(
    currentBalanceCents: Long,
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onSave: (amountCents: Long, note: String, dateEpochDay: Long) -> Unit,
) {
    val strings = LocalAppStrings.current
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var payDate by remember { mutableLongStateOf(todayEpochDay) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var pickingDate by remember { mutableStateOf(false) }

    if (pickingDate) {
        SimpleDatePickerDialog(
            initialEpochDay = payDate,
            onDismiss = { pickingDate = false },
            onDateSelected = { selected ->
                payDate = selected
                pickingDate = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = strings.addPaymentTitle, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.remainingBalanceLabel(MoneyUtils.formatKsh(currentBalanceCents)),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                amountText = MoneyUtils.toPlainInput(currentBalanceCents)
                                amountError = null
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pay_full_button"),
                        ) {
                            Text(
                                text = strings.payFullButton,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = { Text(strings.amountKshLabel) },
                    placeholder = { Text("e.g. 200") },
                    prefix = { Text("KSh ") },
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input"),
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(strings.paymentNoteLabel) },
                    placeholder = { Text(strings.paymentNoteHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_note_input"),
                )

                DateSelectorRow(
                    label = strings.dateLabel,
                    value = DateUtils.formatRelativeDate(payDate, todayEpochDay, strings.language),
                    actionLabel = strings.pickDate,
                    onClick = { pickingDate = true },
                    testTag = "payment_date_button",
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = MoneyUtils.parsePositiveAmountCents(amountText)
                    if (cents == null) {
                        amountError = strings.errorAmountInvalid
                        return@Button
                    }
                    if (cents > currentBalanceCents) {
                        amountError = strings.errorOverpayment(MoneyUtils.formatKsh(currentBalanceCents))
                        return@Button
                    }
                    onSave(cents, noteText.trim(), payDate)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_payment_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
private fun DateSelectorRow(
    label: String,
    value: String,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun ReminderDialog(
    customerName: String,
    rawPhone: String,
    balanceCents: Long,
    dueDateEpochDay: Long?,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val defaultMessage = remember(customerName, balanceCents, dueDateEpochDay, strings.language) {
        ReminderFormatter.buildPoliteReminder(
            customerName = customerName,
            balanceCents = balanceCents,
            dueDateEpochDay = dueDateEpochDay,
            language = strings.language,
        )
    }
    var message by remember(defaultMessage) { mutableStateOf(defaultMessage) }
    val formattedPhone = remember(rawPhone) { PhoneUtils.normalizeForWhatsAppDisplay(rawPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = strings.reminderTitle, style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.reminderSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (formattedPhone != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.reminderPhoneLabel(formattedPhone),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.reminderNoPhoneWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(strings.reminderMessageLabel) },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_message_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = { message = defaultMessage },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reminder_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.resetMessage)
                    }
                    TextButton(
                        onClick = {
                            ReminderLauncher.copyToClipboard(context, message)
                            onFeedback(strings.messageCopied)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reminder_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.copyMessage)
                    }
                }

                Button(
                    onClick = {
                        val opened = ReminderLauncher.openWhatsApp(context, rawPhone, message)
                        if (!opened) onFeedback(strings.whatsAppMissingError)
                    },
                    enabled = formattedPhone != null && message.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = WhatsAppOnGreen,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("send_whatsapp_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.sendViaWhatsApp, style = MaterialTheme.typography.titleMedium)
                }

                OutlinedButton(
                    onClick = {
                        val opened = ReminderLauncher.openSms(context, rawPhone, message)
                        if (!opened) onFeedback(strings.smsMissingError)
                    },
                    enabled = formattedPhone != null && message.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("send_sms_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sms,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.sendViaSms, style = MaterialTheme.typography.titleMedium)
                }

                Text(
                    text = strings.manualSendNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyLarge)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_button"),
            ) {
                Text(strings.confirmDelete)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_delete_button"),
            ) {
                Text(strings.cancel)
            }
        },
    )
}
