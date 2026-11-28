package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.ShopProfileEntity
import com.example.data.model.UdharDirection
import com.example.data.model.UdharEntryEntity
import com.example.data.model.UdharPaymentEntity
import com.example.data.model.UdharStatus
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentMethodLabel
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningOrange
import com.example.util.ShareAndPrintHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UdharKhataScreen(
    shopProfile: ShopProfileEntity,
    customers: List<CustomerEntity>,
    udharEntries: List<UdharEntryEntity>,
    udharPayments: List<UdharPaymentEntity>,
    onSaveUdhar: (UdharEntryEntity?, UdharDirection, String?, String, String, Long, Long?, String) -> Unit,
    onRecordPayment: (String, Long, PaymentMethod, Long, String) -> Unit,
    onDeleteUdhar: (String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val sym = shopProfile.currencySymbol

    var tabIndex by remember { mutableStateOf(0) }
    val activeDirection = if (tabIndex == 0) UdharDirection.RECEIVABLE else UdharDirection.PAYABLE

    var showAddDialog by remember { mutableStateOf(false) }
    var payingEntry by remember { mutableStateOf<UdharEntryEntity?>(null) }
    var historyEntry by remember { mutableStateOf<UdharEntryEntity?>(null) }
    var deletingEntry by remember { mutableStateOf<UdharEntryEntity?>(null) }

    val filtered = remember(udharEntries, activeDirection) {
        udharEntries.filter { UdharDirection.fromRaw(it.direction) == activeDirection }
    }
    val totalPending = filtered.sumOf { it.remainingPaise }

    Scaffold(
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PrimaryPurple,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_udhar_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addUdhar)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = tabIndex,
                containerColor = DarkCharcoal,
                contentColor = PureWhite
            ) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text(strings.lenaHaiTab) }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text(strings.denaHaiTab) }
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {
                DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (tabIndex == 0) strings.receivables else strings.payables,
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftGrey
                            )
                            CurrencyAmountText(
                                amountPaise = totalPending,
                                symbol = sym,
                                color = if (tabIndex == 0) WarningOrange else DangerRed,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                        StatusBadge("${filtered.count { it.remainingPaise > 0 }} open", PureWhite, ElevatedCharcoal)
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = strings.noDataYet,
                        subtitle = if (tabIndex == 0) strings.lenaHaiTab else strings.denaHaiTab,
                        actionLabel = strings.addUdhar,
                        onAction = { showAddDialog = true }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            val status = UdharStatus.fromRaw(entry.status)
                            val entryPayments = udharPayments.filter { it.udharId == entry.id }
                            DarkGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { historyEntry = entry }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(entry.partyName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                            if (entry.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                                        }
                                        if (entry.description.isNotBlank()) {
                                            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = SoftGrey)
                                        }
                                        val dueLabel = entry.dueDateEpochMs?.let { " • ${strings.dueDate}: ${AccountingCalculator.formatDate(it)}" } ?: ""
                                        Text(
                                            "${strings.totalPaid}: ${AccountingCalculator.formatInr(entry.paidAmountPaise, sym)} / ${AccountingCalculator.formatInr(entry.totalAmountPaise, sym)}$dueLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftGrey
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        CurrencyAmountText(
                                            amountPaise = entry.remainingPaise,
                                            symbol = sym,
                                            color = if (status == UdharStatus.SETTLED) SuccessGreen else WarningOrange
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        when (status) {
                                            UdharStatus.SETTLED -> StatusBadge(strings.settled, SuccessGreen, SuccessContainer)
                                            UdharStatus.PARTIAL -> StatusBadge(strings.partial, WarningOrange, WarningContainer)
                                            UdharStatus.OPEN -> StatusBadge(strings.openStatus, DangerRed, DangerContainer)
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${strings.paymentHistory} (${entryPayments.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftLavender
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (entry.remainingPaise > 0L && activeDirection == UdharDirection.RECEIVABLE) {
                                            TextButton(onClick = {
                                                val amtStr = AccountingCalculator.formatInr(entry.remainingPaise, sym)
                                                val msg = if (strings.lang == AppLanguage.HI)
                                                    "नमस्ते ${entry.partyName}, ${shopProfile.shopName} पर आपका $amtStr उधार बकाया है। कृपया शीघ्र भुगतान करें। धन्यवाद!"
                                                else
                                                    "Namaste ${entry.partyName}, friendly reminder from ${shopProfile.shopName} for your pending balance of $amtStr. Thank you!"
                                                ShareAndPrintHelper.sendWhatsAppReminder(context, entry.partyPhone, msg)
                                            }) {
                                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = WarningOrange)
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.sendReminder, color = WarningOrange, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        if (entry.remainingPaise > 0L) {
                                            Button(
                                                onClick = { payingEntry = entry },
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.recordPayment, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        IconButton(onClick = { deletingEntry = entry }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = DangerRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddUdharDialog(
            direction = activeDirection,
            customers = customers,
            onDismiss = { showAddDialog = false },
            onSave = { partyId, partyName, partyPhone, amountPaise, dueMs, desc ->
                onSaveUdhar(null, activeDirection, partyId, partyName, partyPhone, amountPaise, dueMs, desc)
                showAddDialog = false
            }
        )
    }

    payingEntry?.let { target ->
        RecordUdharPaymentDialog(
            entry = target,
            currencySymbol = sym,
            onDismiss = { payingEntry = null },
            onConfirm = { amountPaise, method, note ->
                onRecordPayment(target.id, amountPaise, method, System.currentTimeMillis(), note)
                payingEntry = null
            }
        )
    }

    historyEntry?.let { entry ->
        val list = udharPayments.filter { it.udharId == entry.id }
        AlertDialog(
            onDismissRequest = { historyEntry = null },
            containerColor = ElevatedCharcoal,
            title = { Text("${entry.partyName} — ${strings.paymentHistory}", color = PureWhite) },
            text = {
                if (list.isEmpty()) {
                    Text(strings.noDataYet, color = SoftGrey)
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list) { p ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(AccountingCalculator.formatDateTime(p.dateEpochMs), color = PureWhite, style = MaterialTheme.typography.bodySmall)
                                    Text("${p.paymentMethod} • ${p.note}", color = SoftGrey, style = MaterialTheme.typography.labelSmall)
                                }
                                CurrencyAmountText(p.amountPaise, sym, color = SuccessGreen)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { historyEntry = null }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)) {
                    Text(strings.cancel)
                }
            }
        )
    }

    deletingEntry?.let { target ->
        ConfirmDeleteDialog(
            title = strings.confirmDeleteTitle,
            message = "${strings.confirmDeleteMessage}\n(${target.partyName})",
            onConfirm = {
                onDeleteUdhar(target.id)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddUdharDialog(
    direction: UdharDirection,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, Long, Long?, String) -> Unit
) {
    val strings = LocalStrings.current
    var partyId by remember { mutableStateOf<String?>(null) }
    var partyName by remember { mutableStateOf("") }
    var partyPhone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var dueDateMs by remember { mutableStateOf<Long?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showCustomerMenu by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = { Text(if (direction == UdharDirection.RECEIVABLE) strings.lenaHaiTab else strings.denaHaiTab, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (direction == UdharDirection.RECEIVABLE && customers.isNotEmpty()) {
                    Box {
                        OutlinedButton(onClick = { showCustomerMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.selectCustomer, color = SoftLavender)
                        }
                        DropdownMenu(expanded = showCustomerMenu, onDismissRequest = { showCustomerMenu = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${c.phone})") },
                                    onClick = {
                                        partyId = c.id
                                        partyName = c.name
                                        partyPhone = c.phone
                                        showCustomerMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = partyName,
                    onValueChange = { partyName = it; errorMsg = null },
                    label = { Text(strings.customerName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("udhar_party_input")
                )
                OutlinedTextField(
                    value = partyPhone,
                    onValueChange = { partyPhone = it; errorMsg = null },
                    label = { Text(strings.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("udhar_amount_input")
                )
                OutlinedButton(onClick = { showDueDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = dueDateMs?.let { "${strings.dueDate}: ${AccountingCalculator.formatDate(it)}" } ?: "${strings.dueDate} (${strings.cancel})",
                        color = PureWhite
                    )
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(strings.description) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) Text(errorMsg!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (partyName.trim().isEmpty()) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "नाम आवश्यक है" else "Party name is required"
                        return@Button
                    }
                    if (!AccountingCalculator.isValidMobileNumber(partyPhone)) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "सही मोबाइल नंबर दर्ज करें" else "Enter valid mobile number"
                        return@Button
                    }
                    val amt = AccountingCalculator.parseRupeesToPaise(amountText)
                    if (amt == null || amt <= 0L) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "सही राशि दर्ज करें" else "Enter valid amount > 0"
                        return@Button
                    }
                    onSave(partyId, partyName, partyPhone, amt, dueDateMs, desc)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("save_udhar_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.cancel, color = SoftGrey) }
        }
    )

    if (showDueDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDateMs = state.selectedDateMillis
                    showDueDatePicker = false
                }) { Text(strings.save, color = PrimaryPurple) }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text(strings.cancel, color = SoftGrey) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun RecordUdharPaymentDialog(
    entry: UdharEntryEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, PaymentMethod, String) -> Unit
) {
    val strings = LocalStrings.current
    var amountText by remember { mutableStateOf(AccountingCalculator.paiseToEditString(entry.remainingPaise)) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = { Text("${strings.recordPayment} — ${entry.partyName}", color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${strings.remainingDue}: ${AccountingCalculator.formatInr(entry.remainingPaise, currencySymbol)}",
                    color = WarningOrange,
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("udhar_payment_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK).forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(paymentMethodLabel(m)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkCharcoal,
                                selectedContainerColor = PrimaryPurple,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.notes) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) Text(errorMsg!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = AccountingCalculator.parseRupeesToPaise(amountText)
                    if (amt == null || amt <= 0L || amt > entry.remainingPaise) {
                        errorMsg = if (strings.lang == AppLanguage.HI)
                            "राशि 0 से अधिक और बकाया से कम/बराबर होनी चाहिए"
                        else
                            "Amount must be > 0 and <= remaining due"
                        return@Button
                    }
                    onConfirm(amt, method, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("confirm_udhar_payment_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.cancel, color = SoftGrey) }
        }
    )
}
