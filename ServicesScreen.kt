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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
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
import com.example.data.model.ServiceEntity
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningOrange

@Composable
fun ServicesScreen(
    services: List<ServiceEntity>,
    currencySymbol: String,
    onSaveService: (ServiceEntity?, String, String, Long, String) -> Unit,
    onDeleteService: (String) -> Unit,
    onQuickBill: (ServiceEntity) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingService by remember { mutableStateOf<ServiceEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingService by remember { mutableStateOf<ServiceEntity?>(null) }

    val categories = remember(services) { services.map { it.category }.distinct().sorted() }
    val filtered = remember(services, search, selectedCategory) {
        services.filter { s ->
            (selectedCategory == null || s.category == selectedCategory) &&
                (search.isBlank() || s.name.contains(search, ignoreCase = true) || s.category.contains(search, ignoreCase = true))
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingService = null
                    showForm = true
                },
                containerColor = PrimaryPurple,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_service_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.add)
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
            Text(strings.servicesTitle, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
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
            if (categories.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(strings.all) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = DarkCharcoal,
                            selectedContainerColor = PrimaryPurple,
                            labelColor = SoftGrey,
                            selectedLabelColor = PureWhite
                        )
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkCharcoal,
                                selectedContainerColor = PrimaryPurple,
                                labelColor = SoftGrey,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.DesignServices,
                    title = strings.noDataYet,
                    subtitle = if (strings.lang == AppLanguage.HI)
                        "दुकान की सेवाएं और रेट जोड़ें ताकि रसीदें सेकंडों में बन सकें।"
                    else
                        "Add your shop services and default rates for 1-tap billing.",
                    actionLabel = strings.add,
                    onAction = {
                        editingService = null
                        showForm = true
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { service ->
                        DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(service.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        if (service.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("${service.category} • ${service.unit}", style = MaterialTheme.typography.bodySmall, color = SoftGrey)
                                    Spacer(Modifier.height(6.dp))
                                    CurrencyAmountText(service.defaultPricePaise, currencySymbol, color = SoftLavender)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Button(
                                        onClick = { onQuickBill(service) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.quickBill, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row {
                                        IconButton(onClick = { editingService = service; showForm = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = SoftGrey, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deletingService = service }) {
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
        ServiceFormDialog(
            existing = editingService,
            onDismiss = { showForm = false },
            onSave = { name, cat, price, unit ->
                onSaveService(editingService, name, cat, price, unit)
                showForm = false
            }
        )
    }

    deletingService?.let { target ->
        ConfirmDeleteDialog(
            title = strings.confirmDeleteTitle,
            message = "${strings.confirmDeleteMessage}\n(${target.name})",
            onConfirm = {
                onDeleteService(target.id)
                deletingService = null
            },
            onDismiss = { deletingService = null }
        )
    }
}

@Composable
private fun ServiceFormDialog(
    existing: ServiceEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "CSC & Govt") }
    var priceText by remember {
        mutableStateOf(
            if (existing != null) AccountingCalculator.paiseToEditString(existing.defaultPricePaise) else ""
        )
    }
    var unit by remember { mutableStateOf(existing?.unit ?: "Per Service") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        title = { Text(if (existing == null) strings.add else strings.edit, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(strings.serviceName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("service_name_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(strings.category) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; errorMsg = null },
                    label = { Text(strings.defaultPrice) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(strings.unitLabel) },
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
                        errorMsg = if (strings.lang == AppLanguage.HI) "सेवा का नाम आवश्यक है" else "Service name is required"
                        return@Button
                    }
                    val pricePaise = AccountingCalculator.parseRupeesToPaise(priceText)
                    if (pricePaise == null) {
                        errorMsg = if (strings.lang == AppLanguage.HI) "सही मूल्य दर्ज करें" else "Enter a valid price"
                        return@Button
                    }
                    onSave(name, category, pricePaise, unit)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("save_service_button")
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
