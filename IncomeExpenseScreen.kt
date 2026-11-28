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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.data.model.UdharEntryEntity
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.DateFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentMethodLabel
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.InfoContainer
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
fun IncomeExpenseScreen(
    isIncomeMode: Boolean,
    transactions: List<TransactionEntity>,
    udharEntries: List<UdharEntryEntity>,
    currencySymbol: String,
    onSaveEntry: (TransactionEntity?, TransactionType, String, Long, Long, PaymentMethod, String) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var datePreset by remember { mutableStateOf(DateFilterPreset.ALL) }
    var customRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val receiptLinkedUdharIds = remember(udharEntries) {
        udharEntries.filter { it.receiptId != null }.map { it.id }.toSet()
    }
    val range = remember(datePreset, customRange) {
        AccountingCalculator.getDateRange(datePreset, customRange?.first, customRange?.second)
    }

    val entries = remember(transactions, isIncomeMode, search, range, methodFilter, receiptLinkedUdharIds) {
        transactions.filter { tx ->
            val matchesMode = if (isIncomeMode) {
                AccountingCalculator.isRevenueTransaction(tx, receiptLinkedUdharIds)
            } else {
                AccountingCalculator.isExpenseTransaction(tx)
            }
            matchesMode &&
                tx.dateEpochMs in range.first..range.second &&
                (methodFilter == null || tx.paymentMethod == methodFilter!!.name) &&
                (search.isBlank() ||
                    tx.category.contains(search, ignoreCase = true) ||
                    tx.description.contains(search, ignoreCase = true) ||
                    (tx.customerName?.contains(search, ignoreCase = true) == true))
        }
    }

    val totalPaise = entries.sumOf { it.amountPaise }
    val title = if (isIncomeMode) strings.incomeTitle else strings.expenseTitle
    val accent = if (isIncomeMode) SuccessGreen else DangerRed

    Scaffold(
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTx = null; showForm = true },
                containerColor = PrimaryPurple,
                contentColor = PureWhite,
                modifier = Modifier.testTag(if (isIncomeMode) "add_income_fab" else "add_expense_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = title)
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
            Text(title, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            Spacer(Modifier.height(10.dp))

            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(if (isIncomeMode) strings.totalIncome else strings.totalExpense, style = MaterialTheme.typography.labelLarge, color = SoftGrey)
                        CurrencyAmountText(totalPaise, currencySymbol, color = accent, style = MaterialTheme.typography.headlineMedium)
                    }
                    StatusBadge("${entries.size} records", PureWhite, ElevatedCharcoal)
                }
                if (isIncomeMode) {
                    Spacer(Modifier.height(6.dp))
                    Text(strings.autoReceiptNotice, style = MaterialTheme.typography.labelSmall, color = SoftGrey)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = methodFilter == null,
                    onClick = { methodFilter = null },
                    label = { Text(strings.all) }
                )
                listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK).forEach { m ->
                    FilterChip(
                        selected = methodFilter == m,
                        onClick = { methodFilter = m },
                        label = { Text(paymentMethodLabel(m)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (entries.isEmpty()) {
                EmptyStateCard(
                    icon = if (isIncomeMode) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                    title = strings.noDataYet,
                    subtitle = title,
                    actionLabel = if (isIncomeMode) strings.addIncome else strings.addExpense,
                    onAction = { editingTx = null; showForm = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(entries, key = { it.id }) { tx ->
                        val isAuto = tx.type == TransactionType.RECEIPT_PAYMENT.name || tx.type == TransactionType.CUSTOMER_PAYMENT.name
                        DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(tx.category, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        if (isAuto) StatusBadge("AUTO", InfoCyan, InfoContainer)
                                        if (tx.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                                    }
                                    if (tx.description.isNotBlank()) {
                                        Text(tx.description, style = MaterialTheme.typography.bodySmall, color = SoftGrey)
                                    }
                                    Text(
                                        "${AccountingCalculator.formatDate(tx.dateEpochMs)} • ${tx.paymentMethod}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftGrey
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    CurrencyAmountText(tx.amountPaise, currencySymbol, color = accent)
                                    Row {
                                        if (!isAuto) {
                                            IconButton(onClick = { editingTx = tx; showForm = true }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = SoftGrey, modifier = Modifier.size(18.dp))
                                            }
                                        }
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
    }

    if (showForm) {
        IncomeExpenseFormDialog(
            isIncomeMode = isIncomeMode,
            existing = editingTx,
            onDismiss = { showForm = false },
            onSave = { cat, amtPaise, method, desc ->
                val type = if (isIncomeMode) TransactionType.INCOME else TransactionType.EXPENSE
                onSaveEntry(editingTx, type, cat, amtPaise, editingTx?.dateEpochMs ?: System.currentTimeMillis(), method, desc)
                showForm = false
            }
        )
    }

    deletingTx?.let { target ->
        ConfirmDeleteDialog(
            title = strings.confirmDeleteTitle,
            message = strings.confirmDeleteMessage,
            onConfirm = {
                onDeleteEntry(target.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

@Composable
private fun IncomeExpenseFormDialog(
    isIncomeMode: Boolean,
    existing: TransactionEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Long, PaymentMethod, String) -> Unit
) {
    val strings = LocalStrings.current
    val presets = if (isIncomeMode) {
        listOf("CSC Commission", "Photocopy & Print", "Online Form Fee", "Banking / AEPS", "Other Income")
    } else {
        listOf("Printer Ink & Paper", "Shop Rent", "Electricity & Internet", "Staff Salary", "Equipment", "Other Expense")
    }

    var category by remember { mutableStateOf(existing?.category ?: presets.first()) }
    var amountText by remember { mutableStateOf(existing?.let { AccountingCalculator.paiseToEditString(it.amountPaise) } ?: "") }
    var method by remember { mutableStateOf(existing?.let { PaymentMethod.fromRaw(it.paymentMethod) } ?: PaymentMethod.CASH) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = { Text(if (isIncomeMode) strings.addIncome else strings.addExpense, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { p ->
                        FilterChip(
                            selected = category == p,
                            onClick = { category = p },
                            label = { Text(p) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkCharcoal,
                                selectedContainerColor = PrimaryPurple,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it; errorMsg = null },
                    label = { Text(strings.category) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ie_amount_input")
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
                    value = description,
                    onValueChange = { description = it },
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
                    if (category.trim().isEmpty()) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "श्रेणी आवश्यक है" else "Category is required"
                        return@Button
                    }
                    val paise = AccountingCalculator.parseRupeesToPaise(amountText)
                    if (paise == null || paise <= 0L) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "0 से अधिक सही राशि दर्ज करें" else "Enter valid amount > 0"
                        return@Button
                    }
                    onSave(category, paise, method, description)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("save_ie_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.cancel, color = SoftGrey) }
        }
    )
}
