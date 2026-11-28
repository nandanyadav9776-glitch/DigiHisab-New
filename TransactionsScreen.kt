package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.DateFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentMethodLabel
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningOrange

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    currencySymbol: String,
    onSaveTransfer: (Long, PaymentMethod, PaymentMethod, String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var datePreset by remember { mutableStateOf(DateFilterPreset.ALL) }
    var customRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var detailTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val range = remember(datePreset, customRange) {
        AccountingCalculator.getDateRange(datePreset, customRange?.first, customRange?.second)
    }

    val filtered = remember(transactions, search, range, typeFilter, methodFilter) {
        transactions.filter { tx ->
            tx.dateEpochMs in range.first..range.second &&
                (typeFilter == null || tx.type == typeFilter!!.name) &&
                (methodFilter == null || tx.paymentMethod == methodFilter!!.name || tx.toPaymentMethod == methodFilter!!.name) &&
                (search.isBlank() ||
                    tx.category.contains(search, ignoreCase = true) ||
                    tx.description.contains(search, ignoreCase = true) ||
                    (tx.customerName?.contains(search, ignoreCase = true) == true))
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showTransferDialog = true },
                containerColor = PrimaryPurple,
                contentColor = PureWhite,
                modifier = Modifier.testTag("account_transfer_fab")
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = strings.accountTransfer)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.transactionsTitle, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                OutlinedButton(onClick = { showTransferDialog = true }) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.accountTransfer, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.search) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            DateFilterBar(
                selectedPreset = datePreset,
                customRange = customRange,
                onSelectPreset = { p, s, e ->
                    datePreset = p
                    if (s != null && e != null) customRange = s to e
                }
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text(strings.all) })
                TransactionType.entries.forEach { t ->
                    FilterChip(selected = typeFilter == t, onClick = { typeFilter = t }, label = { Text(t.name.replace("_", " ")) })
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = methodFilter == null, onClick = { methodFilter = null }, label = { Text("All Accounts") })
                listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK).forEach { m ->
                    FilterChip(selected = methodFilter == m, onClick = { methodFilter = m }, label = { Text(paymentMethodLabel(m)) })
                }
            }
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Receipt,
                    title = strings.noDataYet,
                    subtitle = strings.transactionsTitle
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        val type = TransactionType.fromRaw(tx.type)
                        val isPositive = type == TransactionType.INCOME || type == TransactionType.RECEIPT_PAYMENT || type == TransactionType.CUSTOMER_PAYMENT
                        val color = when {
                            type == TransactionType.ACCOUNT_TRANSFER -> InfoCyan
                            isPositive -> SuccessGreen
                            else -> DangerRed
                        }
                        DarkGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { detailTx = tx }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(tx.category, color = PureWhite, style = MaterialTheme.typography.titleMedium)
                                        if (tx.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                                    }
                                    if (tx.description.isNotBlank()) {
                                        Text(tx.description, color = SoftGrey, style = MaterialTheme.typography.bodySmall)
                                    }
                                    val route = if (type == TransactionType.ACCOUNT_TRANSFER && tx.toPaymentMethod != null) {
                                        "${tx.paymentMethod} → ${tx.toPaymentMethod}"
                                    } else tx.paymentMethod
                                    Text("${AccountingCalculator.formatDateTime(tx.dateEpochMs)} • $route", color = SoftGrey, style = MaterialTheme.typography.labelSmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CurrencyAmountText(
                                        amountPaise = tx.amountPaise,
                                        symbol = if (type == TransactionType.ACCOUNT_TRANSFER) "⇄ $currencySymbol" else if (isPositive) "+$currencySymbol" else "-$currencySymbol",
                                        color = color
                                    )
                                    IconButton(onClick = { deletingTx = tx }) {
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

    if (showTransferDialog) {
        AccountTransferDialog(
            onDismiss = { showTransferDialog = false },
            onConfirm = { amountPaise, from, to, note ->
                onSaveTransfer(amountPaise, from, to, note)
                showTransferDialog = false
            }
        )
    }

    detailTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { detailTx = null },
            containerColor = ElevatedCharcoal,
            title = { Text(tx.category, color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ID: ${tx.id.take(12)}", color = SoftGrey, style = MaterialTheme.typography.labelSmall)
                    Text("Type: ${tx.type}", color = PureWhite, style = MaterialTheme.typography.bodyMedium)
                    Text("Amount: ${AccountingCalculator.formatInr(tx.amountPaise, currencySymbol)}", color = PureWhite, style = MaterialTheme.typography.bodyMedium)
                    Text("Account: ${tx.paymentMethod}${tx.toPaymentMethod?.let { " → $it" } ?: ""}", color = PureWhite, style = MaterialTheme.typography.bodyMedium)
                    Text("Date: ${AccountingCalculator.formatDateTime(tx.dateEpochMs)}", color = SoftGrey, style = MaterialTheme.typography.bodySmall)
                    if (tx.description.isNotBlank()) Text("Note: ${tx.description}", color = SoftGrey, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { detailTx = null }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)) {
                    Text(strings.cancel)
                }
            }
        )
    }

    deletingTx?.let { target ->
        ConfirmDeleteDialog(
            title = strings.confirmDeleteTitle,
            message = strings.confirmDeleteMessage,
            onConfirm = {
                onDeleteTransaction(target.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

@Composable
private fun AccountTransferDialog(
    onDismiss: () -> Unit,
    onConfirm: (Long, PaymentMethod, PaymentMethod, String) -> Unit
) {
    val strings = LocalStrings.current
    var fromMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var toMethod by remember { mutableStateOf(PaymentMethod.BANK) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = { Text(strings.accountTransfer, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.transferNote, color = SoftGrey, style = MaterialTheme.typography.labelSmall)
                Text(strings.fromAccount, color = PureWhite, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK).forEach { m ->
                        FilterChip(selected = fromMethod == m, onClick = { fromMethod = m; errorMsg = null }, label = { Text(paymentMethodLabel(m)) })
                    }
                }
                Text(strings.toAccount, color = PureWhite, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK).forEach { m ->
                        FilterChip(selected = toMethod == m, onClick = { toMethod = m; errorMsg = null }, label = { Text(paymentMethodLabel(m)) })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("transfer_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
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
                    if (fromMethod == toMethod) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "स्रोत और गंतव्य खाता अलग होना चाहिए" else "Source and destination accounts must differ"
                        return@Button
                    }
                    val amt = AccountingCalculator.parseRupeesToPaise(amountText)
                    if (amt == null || amt <= 0L) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "सही राशि दर्ज करें" else "Enter valid amount > 0"
                        return@Button
                    }
                    onConfirm(amt, fromMethod, toMethod, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("confirm_transfer_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.cancel, color = SoftGrey) }
        }
    )
}
