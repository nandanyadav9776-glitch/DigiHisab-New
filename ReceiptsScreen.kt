package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ReceiptEntity
import com.example.data.model.ReceiptLayout
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ServiceEntity
import com.example.data.model.ShopProfileEntity
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.DateFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentMethodLabel
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningOrange
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptsScreen(
    shopProfile: ShopProfileEntity,
    customers: List<CustomerEntity>,
    services: List<ServiceEntity>,
    receipts: List<ReceiptEntity>,
    preselectedService: ServiceEntity?,
    editingReceipt: ReceiptEntity?,
    initialPreviewReceipt: ReceiptEntity?,
    onConsumePreselectedService: () -> Unit,
    onStartEditReceipt: (ReceiptEntity) -> Unit,
    onClearEditingReceipt: () -> Unit,
    onClearPreviewReceipt: () -> Unit,
    onSaveReceipt: (
        existing: ReceiptEntity?,
        customerId: String?,
        customerName: String,
        customerPhone: String,
        items: List<ReceiptLineItem>,
        discountPaise: Long,
        paidPaise: Long,
        paymentMethod: PaymentMethod,
        layoutType: ReceiptLayout,
        notes: String,
        dateEpochMs: Long,
        onSaved: (ReceiptEntity) -> Unit
    ) -> Unit,
    onDeleteReceipt: (String) -> Unit
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableStateOf(0) }
    var previewReceipt by remember { mutableStateOf<ReceiptEntity?>(initialPreviewReceipt) }

    LaunchedEffect(initialPreviewReceipt) {
        if (initialPreviewReceipt != null) {
            previewReceipt = initialPreviewReceipt
        }
    }

    LaunchedEffect(editingReceipt) {
        if (editingReceipt != null) selectedTab = 0
    }
    LaunchedEffect(preselectedService) {
        if (preselectedService != null) selectedTab = 0
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = DarkCharcoal,
            contentColor = PureWhite
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.createReceiptTab) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("${strings.receiptHistoryTab} (${receipts.size})") }
            )
        }

        if (selectedTab == 0) {
            ReceiptBuilderTab(
                shopProfile = shopProfile,
                customers = customers,
                services = services,
                preselectedService = preselectedService,
                editingReceipt = editingReceipt,
                onConsumePreselectedService = onConsumePreselectedService,
                onCancelEdit = onClearEditingReceipt,
                onSaveAndPreview = { custId, custName, custPhone, items, discount, paid, method, layout, notes, dateMs ->
                    onSaveReceipt(
                        editingReceipt,
                        custId,
                        custName,
                        custPhone,
                        items,
                        discount,
                        paid,
                        method,
                        layout,
                        notes,
                        dateMs
                    ) { saved ->
                        previewReceipt = saved
                    }
                }
            )
        } else {
            ReceiptHistoryTab(
                receipts = receipts,
                customers = customers,
                currencySymbol = shopProfile.currencySymbol,
                onPreview = { previewReceipt = it },
                onEditReceiptRequest = { r ->
                    previewReceipt = null
                    selectedTab = 0
                    onStartEditReceipt(r)
                },
                onDelete = onDeleteReceipt
            )
        }
    }

    previewReceipt?.let { rec ->
        ReceiptPreviewDialog(
            receipt = rec,
            shopProfile = shopProfile,
            onDismiss = {
                previewReceipt = null
                onClearPreviewReceipt()
            }
        )
    }
}

@Composable
fun ReceiptsScreenHost(
    shopProfile: ShopProfileEntity,
    customers: List<CustomerEntity>,
    services: List<ServiceEntity>,
    receipts: List<ReceiptEntity>,
    preselectedService: ServiceEntity?,
    editingReceipt: ReceiptEntity?,
    initialPreviewReceipt: ReceiptEntity?,
    onConsumePreselectedService: () -> Unit,
    onStartEditReceipt: (ReceiptEntity) -> Unit,
    onClearEditingReceipt: () -> Unit,
    onClearPreviewReceipt: () -> Unit,
    onSaveReceipt: (
        existing: ReceiptEntity?,
        customerId: String?,
        customerName: String,
        customerPhone: String,
        items: List<ReceiptLineItem>,
        discountPaise: Long,
        paidPaise: Long,
        paymentMethod: PaymentMethod,
        layoutType: ReceiptLayout,
        notes: String,
        dateEpochMs: Long,
        onSaved: (ReceiptEntity) -> Unit
    ) -> Unit,
    onDeleteReceipt: (String) -> Unit
) {
    ReceiptsScreen(
        shopProfile = shopProfile,
        customers = customers,
        services = services,
        receipts = receipts,
        preselectedService = preselectedService,
        editingReceipt = editingReceipt,
        initialPreviewReceipt = initialPreviewReceipt,
        onConsumePreselectedService = onConsumePreselectedService,
        onStartEditReceipt = onStartEditReceipt,
        onClearEditingReceipt = onClearEditingReceipt,
        onClearPreviewReceipt = onClearPreviewReceipt,
        onSaveReceipt = onSaveReceipt,
        onDeleteReceipt = onDeleteReceipt
    )
}

@Composable
private fun ReceiptBuilderTab(
    shopProfile: ShopProfileEntity,
    customers: List<CustomerEntity>,
    services: List<ServiceEntity>,
    preselectedService: ServiceEntity?,
    editingReceipt: ReceiptEntity?,
    onConsumePreselectedService: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveAndPreview: (
        customerId: String?,
        customerName: String,
        customerPhone: String,
        items: List<ReceiptLineItem>,
        discountPaise: Long,
        paidPaise: Long,
        paymentMethod: PaymentMethod,
        layoutType: ReceiptLayout,
        notes: String,
        dateEpochMs: Long
    ) -> Unit
) {
    val strings = LocalStrings.current
    val sym = shopProfile.currencySymbol

    var selectedCustomerId by remember(editingReceipt) { mutableStateOf(editingReceipt?.customerId) }
    var customerName by remember(editingReceipt) { mutableStateOf(editingReceipt?.customerName ?: "") }
    var customerPhone by remember(editingReceipt) { mutableStateOf(editingReceipt?.customerPhone ?: "") }
    var showCustomerPicker by remember { mutableStateOf(false) }

    val lineItems = remember(editingReceipt) {
        mutableStateListOf<ReceiptLineItem>().apply {
            if (editingReceipt != null) {
                addAll(editingReceipt.parsedItems())
            }
        }
    }

    LaunchedEffect(preselectedService) {
        if (preselectedService != null) {
            lineItems.add(
                ReceiptLineItem(
                    id = UUID.randomUUID().toString(),
                    serviceId = preselectedService.id,
                    serviceName = preselectedService.name,
                    quantity = 1,
                    ratePaise = preselectedService.defaultPricePaise
                )
            )
            onConsumePreselectedService()
        }
    }

    var showCatalogDialog by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }

    var discountText by remember(editingReceipt) {
        mutableStateOf(
            if (editingReceipt != null && editingReceipt.discountPaise > 0L)
                AccountingCalculator.paiseToEditString(editingReceipt.discountPaise)
            else ""
        )
    }

    var paymentStatusChoice by remember(editingReceipt) {
        mutableStateOf(editingReceipt?.let { PaymentStatus.fromRaw(it.paymentStatus) } ?: PaymentStatus.PAID)
    }
    var partialPaidText by remember(editingReceipt) {
        mutableStateOf(
            if (editingReceipt != null && PaymentStatus.fromRaw(editingReceipt.paymentStatus) == PaymentStatus.PARTIAL)
                AccountingCalculator.paiseToEditString(editingReceipt.paidPaise)
            else ""
        )
    }
    var paymentMethod by remember(editingReceipt) {
        mutableStateOf(
            editingReceipt?.let { PaymentMethod.fromRaw(it.paymentMethod) }
                ?.takeIf { it != PaymentMethod.NONE } ?: PaymentMethod.CASH
        )
    }
    var layoutType by remember(editingReceipt, shopProfile) {
        mutableStateOf(
            ReceiptLayout.fromRaw(editingReceipt?.layoutType ?: shopProfile.defaultReceiptLayout)
        )
    }
    var notes by remember(editingReceipt) { mutableStateOf(editingReceipt?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val subtotalPaise = lineItems.sumOf { it.lineTotalPaise }
    val discountPaise = (AccountingCalculator.parseRupeesToPaise(discountText) ?: 0L).coerceIn(0L, subtotalPaise)
    val grandTotalPaise = (subtotalPaise - discountPaise).coerceAtLeast(0L)
    val paidPaise = when (paymentStatusChoice) {
        PaymentStatus.PAID -> grandTotalPaise
        PaymentStatus.UNPAID -> 0L
        PaymentStatus.PARTIAL -> (AccountingCalculator.parseRupeesToPaise(partialPaidText) ?: 0L).coerceIn(0L, grandTotalPaise)
    }
    val duePaise = (grandTotalPaise - paidPaise).coerceAtLeast(0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (editingReceipt != null) {
            item {
                DarkGlassCard(containerColor = WarningContainer, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${strings.edit}: ${editingReceipt.receiptNumber}", color = WarningOrange, style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = onCancelEdit) {
                            Text(strings.cancel, color = PureWhite)
                        }
                    }
                }
            }
        }

        // Customer Section
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.selectCustomer, style = MaterialTheme.typography.titleSmall, color = SoftLavender)
                    Box {
                        OutlinedButton(onClick = { showCustomerPicker = true }) {
                            Text(if (customers.isEmpty()) strings.walkInCustomer else strings.customersTitle, color = PureWhite)
                        }
                        DropdownMenu(
                            expanded = showCustomerPicker,
                            onDismissRequest = { showCustomerPicker = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.walkInCustomer) },
                                onClick = {
                                    selectedCustomerId = null
                                    customerName = strings.walkInCustomer
                                    customerPhone = ""
                                    showCustomerPicker = false
                                }
                            )
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${c.phone})") },
                                    onClick = {
                                        selectedCustomerId = c.id
                                        customerName = c.name
                                        customerPhone = c.phone
                                        showCustomerPicker = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; validationError = null },
                    label = { Text(strings.customerName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("receipt_customer_name_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it; validationError = null },
                    label = { Text(strings.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Services Section (Single or Multi-service)
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.servicesTitle, style = MaterialTheme.typography.titleSmall, color = SoftLavender)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showCatalogDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        modifier = Modifier.weight(1f).testTag("pick_catalog_service_button")
                    ) {
                        Icon(Icons.Rounded.DesignServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.pickFromCatalog, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showCustomItemDialog = true },
                        modifier = Modifier.weight(1f).testTag("add_custom_service_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addServiceLine, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (lineItems.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (strings.lang == AppLanguage.HI) "कम से कम 1 सेवा जोड़ें" else "Add at least 1 service item",
                        color = SoftGrey,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                    lineItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.serviceName, color = PureWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${item.quantity} x ${AccountingCalculator.formatInr(item.ratePaise, sym)}",
                                    color = SoftGrey,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            CurrencyAmountText(item.lineTotalPaise, sym)
                            IconButton(onClick = { lineItems.removeAt(idx) }) {
                                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = strings.delete, tint = DangerRed)
                            }
                        }
                        if (idx < lineItems.lastIndex) HorizontalDivider()
                    }
                }
            }
        }

        // Totals, Discount & Payment Details
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text(strings.discount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Text(strings.paymentType, style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        PaymentStatus.PAID to strings.paid,
                        PaymentStatus.PARTIAL to strings.partial,
                        PaymentStatus.UNPAID to strings.unpaid
                    ).forEach { (st, lbl) ->
                        FilterChip(
                            selected = paymentStatusChoice == st,
                            onClick = { paymentStatusChoice = st; validationError = null },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ElevatedCharcoal,
                                selectedContainerColor = PrimaryPurple,
                                labelColor = SoftGrey,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                if (paymentStatusChoice == PaymentStatus.PARTIAL) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = partialPaidText,
                        onValueChange = { partialPaidText = it; validationError = null },
                        label = { Text(strings.paidAmount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("partial_paid_input")
                    )
                }

                if (paymentStatusChoice != PaymentStatus.UNPAID) {
                    Spacer(Modifier.height(8.dp))
                    Text(strings.paymentMethod, style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK).forEach { m ->
                            FilterChip(
                                selected = paymentMethod == m,
                                onClick = { paymentMethod = m },
                                label = { Text(paymentMethodLabel(m)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ElevatedCharcoal,
                                    selectedContainerColor = PrimaryPurple,
                                    labelColor = SoftGrey,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(strings.receiptLayout, style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = layoutType == ReceiptLayout.STANDARD,
                        onClick = { layoutType = ReceiptLayout.STANDARD },
                        label = { Text(strings.standardLayout) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElevatedCharcoal,
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = PureWhite
                        )
                    )
                    FilterChip(
                        selected = layoutType == ReceiptLayout.DETAILED,
                        onClick = { layoutType = ReceiptLayout.DETAILED },
                        label = { Text(strings.detailedLayout) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElevatedCharcoal,
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = PureWhite
                        )
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notes) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                SummaryLine(strings.subtotal, subtotalPaise, sym, PureWhite)
                if (discountPaise > 0L) SummaryLine(strings.discount, -discountPaise, sym, SoftGrey)
                SummaryLine(strings.grandTotal, grandTotalPaise, sym, SoftLavender)
                SummaryLine(strings.paidAmount, paidPaise, sym, SuccessGreen)
                if (duePaise > 0L) SummaryLine(strings.remainingDue, duePaise, sym, WarningOrange)
            }
        }

        if (validationError != null) {
            item {
                Text(validationError!!, color = DangerRed, style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            Button(
                onClick = {
                    val effectiveName = customerName.trim().ifBlank { strings.walkInCustomer }
                    if (lineItems.isEmpty()) {
                        validationError = if (strings.lang == AppLanguage.HI) "कृपया कम से कम 1 सेवा जोड़ें" else "Please add at least 1 service item"
                        return@Button
                    }
                    if (!AccountingCalculator.isValidMobileNumber(customerPhone)) {
                        validationError = if (strings.lang == AppLanguage.HI) "सही मोबाइल नंबर दर्ज करें" else "Enter a valid mobile number"
                        return@Button
                    }
                    if (paymentStatusChoice == PaymentStatus.PARTIAL) {
                        val parsedPartial = AccountingCalculator.parseRupeesToPaise(partialPaidText)
                        if (parsedPartial == null || parsedPartial <= 0L || parsedPartial >= grandTotalPaise) {
                            validationError = if (strings.lang == AppLanguage.HI)
                                "आंशिक भुगतान राशि 0 से अधिक और कुल राशि से कम होनी चाहिए"
                            else
                                "Partial paid amount must be > 0 and less than Grand Total"
                            return@Button
                        }
                    }
                    onSaveAndPreview(
                        selectedCustomerId,
                        effectiveName,
                        customerPhone.trim(),
                        lineItems.toList(),
                        discountPaise,
                        paidPaise,
                        if (paidPaise > 0L) paymentMethod else PaymentMethod.NONE,
                        layoutType,
                        notes,
                        editingReceipt?.dateEpochMs ?: System.currentTimeMillis()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_and_preview_receipt_button")
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${strings.saveReceipt} & ${strings.previewReceipt}", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showCatalogDialog) {
        AlertDialog(
            onDismissRequest = { showCatalogDialog = false },
            containerColor = ElevatedCharcoal,
            title = { Text(strings.pickFromCatalog, color = PureWhite) },
            text = {
                if (services.isEmpty()) {
                    Text(strings.noDataYet, color = SoftGrey)
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(services) { svc ->
                            DarkGlassCard(
                                onClick = {
                                    lineItems.add(
                                        ReceiptLineItem(
                                            id = UUID.randomUUID().toString(),
                                            serviceId = svc.id,
                                            serviceName = svc.name,
                                            quantity = 1,
                                            ratePaise = svc.defaultPricePaise
                                        )
                                    )
                                    showCatalogDialog = false
                                },
                                contentPadding = 12.dp
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(svc.name, color = PureWhite, style = MaterialTheme.typography.bodyMedium)
                                        Text(svc.category, color = SoftGrey, style = MaterialTheme.typography.labelSmall)
                                    }
                                    CurrencyAmountText(svc.defaultPricePaise, sym, color = SoftLavender)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCatalogDialog = false }) { Text(strings.cancel, color = SoftGrey) }
            }
        )
    }

    if (showCustomItemDialog) {
        var svcName by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var rateText by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCustomItemDialog = false },
            containerColor = ElevatedCharcoal,
            title = { Text(strings.addServiceLine, color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = svcName,
                        onValueChange = { svcName = it; err = null },
                        label = { Text(strings.serviceName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_service_name_input")
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; err = null },
                        label = { Text(strings.quantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it; err = null },
                        label = { Text(strings.rate) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_service_rate_input")
                    )
                    if (err != null) Text(err!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (svcName.trim().isEmpty()) {
                            err = if (strings.lang == AppLanguage.HI) "सेवा का नाम दर्ज करें" else "Enter service name"
                            return@Button
                        }
                        val q = qtyText.toIntOrNull()?.coerceAtLeast(1)
                        val r = AccountingCalculator.parseRupeesToPaise(rateText)
                        if (q == null || r == null) {
                            err = if (strings.lang == AppLanguage.HI) "सही मात्रा व दर दर्ज करें" else "Enter valid qty and rate"
                            return@Button
                        }
                        lineItems.add(
                            ReceiptLineItem(
                                id = UUID.randomUUID().toString(),
                                serviceName = svcName.trim(),
                                quantity = q,
                                ratePaise = r
                            )
                        )
                        showCustomItemDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    modifier = Modifier.testTag("confirm_add_service_line_button")
                ) { Text(strings.add) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCustomItemDialog = false }) { Text(strings.cancel, color = SoftGrey) }
            }
        )
    }
}

@Composable
private fun SummaryLine(label: String, amountPaise: Long, sym: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = SoftGrey, style = MaterialTheme.typography.bodyMedium)
        CurrencyAmountText(amountPaise, sym, color = color, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun ReceiptHistoryTab(
    receipts: List<ReceiptEntity>,
    customers: List<CustomerEntity>,
    currencySymbol: String,
    onPreview: (ReceiptEntity) -> Unit,
    onEditReceiptRequest: (ReceiptEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var datePreset by remember { mutableStateOf(DateFilterPreset.ALL) }
    var customRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var deletingReceipt by remember { mutableStateOf<ReceiptEntity?>(null) }

    val range = remember(datePreset, customRange) {
        AccountingCalculator.getDateRange(datePreset, customRange?.first, customRange?.second)
    }

    val filtered = remember(receipts, search, range, selectedCustomerId) {
        receipts.filter { r ->
            r.dateEpochMs in range.first..range.second &&
                (selectedCustomerId == null || r.customerId == selectedCustomerId) &&
                (search.isBlank() ||
                    r.receiptNumber.contains(search, ignoreCase = true) ||
                    r.customerName.contains(search, ignoreCase = true) ||
                    r.customerPhone.contains(search, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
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
        if (customers.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCustomerId == null,
                    onClick = { selectedCustomerId = null },
                    label = { Text(strings.all) }
                )
                customers.forEach { c ->
                    FilterChip(
                        selected = selectedCustomerId == c.id,
                        onClick = { selectedCustomerId = c.id },
                        label = { Text(c.name) }
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.ReceiptLong,
                title = strings.noDataYet,
                subtitle = if (strings.lang == AppLanguage.HI) "कोई रसीद नहीं मिली" else "No receipts match your filters"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { receipt ->
                    DarkGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onPreview(receipt) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(receipt.receiptNumber, color = SoftLavender, style = MaterialTheme.typography.labelLarge)
                                    if (receipt.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                                }
                                Text(receipt.customerName, color = PureWhite, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${AccountingCalculator.formatDateTime(receipt.dateEpochMs)} • ${receipt.parsedItems().size} items",
                                    color = SoftGrey,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                CurrencyAmountText(receipt.grandTotalPaise, currencySymbol)
                                Spacer(Modifier.height(4.dp))
                                PaymentStatusBadge(PaymentStatus.fromRaw(receipt.paymentStatus))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onPreview(receipt) }) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.previewReceipt)
                            }
                            TextButton(onClick = { onPreview(receipt) }) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.printReceipt)
                            }
                            IconButton(onClick = {
                                onEditReceiptRequest(receipt)
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = SoftGrey, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deletingReceipt = receipt }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = DangerRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    deletingReceipt?.let { target ->
        ConfirmDeleteDialog(
            title = strings.confirmDeleteTitle,
            message = "${strings.confirmDeleteMessage}\n(${target.receiptNumber})",
            onConfirm = {
                onDelete(target.id)
                deletingReceipt = null
            },
            onDismiss = { deletingReceipt = null }
        )
    }
}
