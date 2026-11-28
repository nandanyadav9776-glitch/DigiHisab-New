package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerSummary
import com.example.data.model.ReceiptEntity
import com.example.data.model.TransactionEntity
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DangerRed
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

@Composable
fun CustomersScreen(
    customerSummaries: List<CustomerSummary>,
    receipts: List<ReceiptEntity>,
    transactions: List<TransactionEntity>,
    currencySymbol: String,
    onSaveCustomer: (CustomerEntity?, String, String, String, String, Long) -> Unit,
    onDeleteCustomer: (String) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var viewingSummary by remember { mutableStateOf<CustomerSummary?>(null) }
    var deletingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val filtered = remember(customerSummaries, search) {
        if (search.isBlank()) customerSummaries
        else customerSummaries.filter {
            it.customer.name.contains(search, ignoreCase = true) ||
                it.customer.phone.contains(search, ignoreCase = true) ||
                it.customer.address.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showForm = true
                },
                containerColor = PrimaryPurple,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addCustomer)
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
            Text(strings.customersTitle, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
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
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.People,
                    title = strings.noDataYet,
                    subtitle = if (strings.lang == AppLanguage.HI)
                        "ग्राहक जोड़ें ताकि रसीद और उधार खाता ट्रैक कर सकें।"
                    else
                        "Add customers to track receipts, payments, and khata balances.",
                    actionLabel = strings.addCustomer,
                    onAction = {
                        editingCustomer = null
                        showForm = true
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.customer.id }) { summary ->
                        val c = summary.customer
                        DarkGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { viewingSummary = summary }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        if (c.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                                    }
                                    if (c.phone.isNotBlank()) {
                                        Text(c.phone, style = MaterialTheme.typography.bodySmall, color = SoftLavender)
                                    }
                                    if (c.address.isNotBlank()) {
                                        Text(c.address, style = MaterialTheme.typography.bodySmall, color = SoftGrey)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${summary.receiptCount} ${strings.navReceipts} • ${strings.totalBilled}: ${AccountingCalculator.formatInr(summary.totalBilledPaise, currencySymbol)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftGrey
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (summary.outstandingPaise > 0L) {
                                        CurrencyAmountText(summary.outstandingPaise, currencySymbol, color = WarningOrange)
                                        Text(strings.outstanding, style = MaterialTheme.typography.labelSmall, color = WarningOrange)
                                    } else {
                                        StatusBadge(strings.settled, SuccessGreen, SuccessContainer)
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingCustomer = c
                                            showForm = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = SoftGrey, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deletingCustomer = c }) {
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
        CustomerFormDialog(
            existing = editingCustomer,
            onDismiss = { showForm = false },
            onSave = { name, phone, address, notes, opening ->
                onSaveCustomer(editingCustomer, name, phone, address, notes, opening)
                showForm = false
            }
        )
    }

    viewingSummary?.let { summary ->
        CustomerLedgerDialog(
            summary = summary,
            receipts = receipts.filter { it.customerId == summary.customer.id },
            transactions = transactions.filter { it.customerId == summary.customer.id },
            currencySymbol = currencySymbol,
            onDismiss = { viewingSummary = null }
        )
    }

    deletingCustomer?.let { target ->
        ConfirmDeleteDialog(
            title = strings.confirmDeleteTitle,
            message = "${strings.confirmDeleteMessage}\n(${target.name})",
            onConfirm = {
                onDeleteCustomer(target.id)
                deletingCustomer = null
            },
            onDismiss = { deletingCustomer = null }
        )
    }
}

@Composable
private fun CustomerFormDialog(
    existing: CustomerEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var openingText by remember {
        mutableStateOf(
            if (existing != null && existing.openingBalancePaise > 0L)
                AccountingCalculator.paiseToEditString(existing.openingBalancePaise)
            else ""
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = { Text(if (existing == null) strings.addCustomer else strings.edit, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(strings.customerName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text(strings.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.address) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it },
                    label = { Text(strings.openingBalance) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notes) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "ग्राहक का नाम आवश्यक है" else "Customer name is required"
                        return@Button
                    }
                    if (!AccountingCalculator.isValidMobileNumber(phone)) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "सही 10-अंकीय मोबाइल नंबर दर्ज करें" else "Enter a valid 10-digit mobile number"
                        return@Button
                    }
                    val openingPaise = if (openingText.isBlank()) 0L else (AccountingCalculator.parseRupeesToPaise(openingText) ?: -1L)
                    if (openingPaise < 0L) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "सही राशि दर्ज करें" else "Enter a valid amount"
                        return@Button
                    }
                    onSave(name, phone, address, notes, openingPaise)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancel, color = SoftGrey)
            }
        }
    )
}

@Composable
private fun CustomerLedgerDialog(
    summary: CustomerSummary,
    receipts: List<ReceiptEntity>,
    transactions: List<TransactionEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val c = summary.customer

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(c.name, color = PureWhite)
                    if (c.phone.isNotBlank()) Text(c.phone, style = MaterialTheme.typography.bodySmall, color = SoftLavender)
                }
                if (c.phone.isNotBlank()) {
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}"))
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.Rounded.Call, contentDescription = strings.callCustomer, tint = SuccessGreen)
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    DarkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.totalBilled, color = SoftGrey, style = MaterialTheme.typography.bodySmall)
                            CurrencyAmountText(summary.totalBilledPaise, currencySymbol, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.totalPaid, color = SoftGrey, style = MaterialTheme.typography.bodySmall)
                            CurrencyAmountText(summary.totalPaidPaise, currencySymbol, color = SuccessGreen, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.outstanding, color = SoftGrey, style = MaterialTheme.typography.bodySmall)
                            CurrencyAmountText(summary.outstandingPaise, currencySymbol, color = WarningOrange, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    Text("${strings.navReceipts} (${receipts.size})", style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                }
                if (receipts.isEmpty()) {
                    item { Text(strings.noDataYet, color = SoftGrey, style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(receipts) { r ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.receiptNumber} (${AccountingCalculator.formatDate(r.dateEpochMs)})", color = PureWhite, style = MaterialTheme.typography.bodySmall)
                            CurrencyAmountText(r.grandTotalPaise, currencySymbol, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("${strings.navTransactions} (${transactions.size})", style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                }
                if (transactions.isEmpty()) {
                    item { Text(strings.noDataYet, color = SoftGrey, style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(transactions) { tx ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${tx.category} (${AccountingCalculator.formatDate(tx.dateEpochMs)})", color = PureWhite, style = MaterialTheme.typography.bodySmall)
                            CurrencyAmountText(tx.amountPaise, currencySymbol, color = SuccessGreen, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)) {
                Text(strings.cancel)
            }
        }
    )
}
