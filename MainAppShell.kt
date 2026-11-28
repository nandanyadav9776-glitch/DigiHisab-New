package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.PaymentMethod
import com.example.data.model.ReceiptEntity
import com.example.data.model.TransactionType
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.MutedPurpleTint
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.stringsFor
import com.example.ui.viewmodel.MainViewModel

enum class AppDestination {
    DASHBOARD,
    RECEIPTS,
    CUSTOMERS,
    UDHAR,
    INCOME,
    EXPENSES,
    TRANSACTIONS,
    SERVICES,
    REPORTS,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    viewModel: MainViewModel,
    currentUserId: String,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val shopProfile by viewModel.shopProfile.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val receipts by viewModel.receipts.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val udharEntries by viewModel.udharEntries.collectAsStateWithLifecycle()
    val udharPayments by viewModel.udharPayments.collectAsStateWithLifecycle()
    val securityPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()
    val datePreset by viewModel.datePreset.collectAsStateWithLifecycle()
    val customRange by viewModel.customRange.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val customerSummaries by viewModel.customerSummaries.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()
    val preselectedService by viewModel.preselectedServiceForReceipt.collectAsStateWithLifecycle()
    val editingReceipt by viewModel.editingReceipt.collectAsStateWithLifecycle()

    val currentLang = AppLanguage.fromCode(shopProfile.language)
    val appStrings = remember(currentLang) { stringsFor(currentLang) }

    var unlockedInSession by rememberSaveable(currentUserId) { mutableStateOf(false) }

    CompositionLocalProvider(LocalStrings provides appStrings) {
        if (securityPrefs.isPinEnabled && securityPrefs.pinHash.isNotEmpty() && !unlockedInSession) {
            PinLockScreen(
                storedPinHash = securityPrefs.pinHash,
                verifyPin = viewModel::verifyPin,
                onUnlocked = { unlockedInSession = true }
            )
            return@CompositionLocalProvider
        }

        val strings = LocalStrings.current
        var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
        var showMoreSheet by remember { mutableStateOf(false) }
        var previewReceiptFromDashboard by remember { mutableStateOf<ReceiptEntity?>(null) }

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(viewModel) {
            viewModel.toastEvents.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        BackHandler(enabled = showMoreSheet || currentDestination != AppDestination.DASHBOARD) {
            if (showMoreSheet) {
                showMoreSheet = false
            } else {
                currentDestination = AppDestination.DASHBOARD
            }
        }

        val hasDemoData = remember(customers, services, receipts, transactions, udharEntries) {
            customers.any { it.isDemo } ||
                services.any { it.isDemo } ||
                receipts.any { it.isDemo } ||
                transactions.any { it.isDemo } ||
                udharEntries.any { it.isDemo }
        }

        val moreDestinations = listOf(
            AppDestination.INCOME to Pair(strings.navIncome, Icons.AutoMirrored.Rounded.TrendingUp),
            AppDestination.EXPENSES to Pair(strings.navExpenses, Icons.AutoMirrored.Rounded.TrendingDown),
            AppDestination.TRANSACTIONS to Pair(strings.navTransactions, Icons.Rounded.Receipt),
            AppDestination.SERVICES to Pair(strings.navServices, Icons.Rounded.DesignServices),
            AppDestination.REPORTS to Pair(strings.navReports, Icons.Rounded.Analytics),
            AppDestination.SETTINGS to Pair(strings.navSettings, Icons.Rounded.Settings)
        )

        val primaryNavItems = listOf(
            Triple(AppDestination.DASHBOARD, strings.navDashboard, Icons.Rounded.Dashboard),
            Triple(AppDestination.RECEIPTS, strings.navReceipts, Icons.Rounded.ReceiptLong),
            Triple(AppDestination.CUSTOMERS, strings.navCustomers, Icons.Rounded.People),
            Triple(AppDestination.UDHAR, strings.navUdhar, Icons.Rounded.AccountBalanceWallet)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        ) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = ObsidianBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = DarkCharcoal,
                            titleContentColor = PureWhite
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ShopLogoAvatar(logoPath = shopProfile.logoUri, size = 34.dp)
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = shopProfile.shopName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftLavender,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    val next = if (currentLang == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
                                    viewModel.setLanguage(next)
                                },
                                label = {
                                    Text(
                                        text = if (currentLang == AppLanguage.HI) "हिंदी / EN" else "EN / हिंदी",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MutedPurpleTint,
                                    selectedLabelColor = SoftLavender
                                ),
                                modifier = Modifier.testTag("topbar_language_toggle")
                            )
                            IconButton(
                                onClick = { currentDestination = AppDestination.SETTINGS },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = strings.navSettings,
                                    tint = if (currentDestination == AppDestination.SETTINGS) SoftLavender else SoftGrey
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        val isMoreSelected = moreDestinations.any { it.first == currentDestination }
                        NavigationBar(
                            containerColor = DarkCharcoal,
                            contentColor = PureWhite
                        ) {
                            primaryNavItems.forEach { (dest, label, icon) ->
                                NavigationBarItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = SoftLavender,
                                        indicatorColor = PrimaryPurple,
                                        unselectedIconColor = SoftGrey,
                                        unselectedTextColor = SoftGrey
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                            NavigationBarItem(
                                selected = isMoreSelected,
                                onClick = { showMoreSheet = true },
                                icon = { Icon(Icons.Rounded.MoreHoriz, contentDescription = strings.navMore) },
                                label = {
                                    Text(
                                        text = strings.navMore,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = SoftLavender,
                                    indicatorColor = PrimaryPurple,
                                    unselectedIconColor = SoftGrey,
                                    unselectedTextColor = SoftGrey
                                ),
                                modifier = Modifier.testTag("nav_more")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = DarkCharcoal,
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Spacer(Modifier.height(8.dp))
                            val allItems: List<Triple<AppDestination, String, ImageVector>> =
                                primaryNavItems + moreDestinations.map { Triple(it.first, it.second.first, it.second.second) }
                            allItems.forEach { (dest, label, icon) ->
                                NavigationRailItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = SoftLavender,
                                        indicatorColor = PrimaryPurple,
                                        unselectedIconColor = SoftGrey,
                                        unselectedTextColor = SoftGrey
                                    ),
                                    modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentDestination) {
                            AppDestination.DASHBOARD -> {
                                DashboardScreen(
                                    shopProfile = shopProfile,
                                    summary = dashboardSummary,
                                    receipts = receipts,
                                    transactions = transactions,
                                    selectedPreset = datePreset,
                                    customRange = customRange,
                                    syncStatus = syncStatus,
                                    onSelectDateFilter = viewModel::setDateFilter,
                                    onSyncNow = viewModel::syncWithCloud,
                                    onRemoveDemo = {
                                        viewModel.removeDemoData(
                                            if (currentLang == AppLanguage.HI) "डेमो डेटा हटाया गया" else "Demo data removed"
                                        )
                                    },
                                    onLoadDemo = {
                                        viewModel.loadDemoData(
                                            if (currentLang == AppLanguage.HI) "सैंपल डेमो डेटा लोड किया गया" else "Sample DEMO data loaded"
                                        )
                                    },
                                    onNavigateNewReceipt = {
                                        viewModel.clearEditingReceipt()
                                        currentDestination = AppDestination.RECEIPTS
                                    },
                                    onNavigateIncome = { currentDestination = AppDestination.INCOME },
                                    onNavigateExpense = { currentDestination = AppDestination.EXPENSES },
                                    onNavigateUdhar = { currentDestination = AppDestination.UDHAR },
                                    onNavigateCustomers = { currentDestination = AppDestination.CUSTOMERS },
                                    onNavigateTransactions = { currentDestination = AppDestination.TRANSACTIONS },
                                    onOpenReceipt = { receipt ->
                                        previewReceiptFromDashboard = receipt
                                        currentDestination = AppDestination.RECEIPTS
                                    }
                                )
                            }

                            AppDestination.RECEIPTS -> {
                                ReceiptsScreenHost(
                                    shopProfile = shopProfile,
                                    customers = customers,
                                    services = services,
                                    receipts = receipts,
                                    preselectedService = preselectedService,
                                    editingReceipt = editingReceipt,
                                    initialPreviewReceipt = previewReceiptFromDashboard,
                                    onConsumePreselectedService = viewModel::consumePreselectedService,
                                    onStartEditReceipt = { receipt -> viewModel.startEditingReceipt(receipt) },
                                    onClearEditingReceipt = viewModel::clearEditingReceipt,
                                    onClearPreviewReceipt = { previewReceiptFromDashboard = null },
                                    onSaveReceipt = { existing, custId, custName, custPhone, items, discount, paid, method, layout, notes, dateMs, onSaved ->
                                        viewModel.saveReceipt(
                                            existing = existing,
                                            customerId = custId,
                                            customerName = custName,
                                            customerPhone = custPhone,
                                            items = items,
                                            discountPaise = discount,
                                            paidPaise = paid,
                                            paymentMethod = method,
                                            layoutType = layout,
                                            notes = notes,
                                            dateEpochMs = dateMs,
                                            onSaved = { saved ->
                                                viewModel.emitToast(
                                                    if (currentLang == AppLanguage.HI) "रसीद सहेजी गई" else "Receipt saved"
                                                )
                                                onSaved(saved)
                                            }
                                        )
                                    },
                                    onDeleteReceipt = { id ->
                                        viewModel.deleteReceipt(
                                            id,
                                            if (currentLang == AppLanguage.HI) "रसीद व संबंधित बैलेंस अपडेट किए गए" else "Receipt deleted & balances updated"
                                        )
                                    }
                                )
                            }

                            AppDestination.CUSTOMERS -> {
                                CustomersScreen(
                                    customerSummaries = customerSummaries,
                                    receipts = receipts,
                                    transactions = transactions,
                                    currencySymbol = shopProfile.currencySymbol,
                                    onSaveCustomer = { existing, name, phone, address, notes, opening ->
                                        viewModel.saveCustomer(
                                            existing = existing,
                                            name = name,
                                            phone = phone,
                                            address = address,
                                            notes = notes,
                                            openingBalancePaise = opening,
                                            successMsg = if (currentLang == AppLanguage.HI) "ग्राहक विवरण सहेजा गया" else "Customer saved"
                                        )
                                    },
                                    onDeleteCustomer = { id ->
                                        viewModel.deleteCustomer(
                                            id,
                                            if (currentLang == AppLanguage.HI) "ग्राहक हटाया गया" else "Customer deleted"
                                        )
                                    }
                                )
                            }

                            AppDestination.UDHAR -> {
                                UdharKhataScreen(
                                    shopProfile = shopProfile,
                                    customers = customers,
                                    udharEntries = udharEntries,
                                    udharPayments = udharPayments,
                                    onSaveUdhar = { existing, dir, partyId, partyName, partyPhone, total, due, desc ->
                                        viewModel.saveUdharEntry(
                                            existing = existing,
                                            direction = dir,
                                            partyId = partyId,
                                            partyName = partyName,
                                            partyPhone = partyPhone,
                                            totalAmountPaise = total,
                                            dueDateEpochMs = due,
                                            description = desc,
                                            successMsg = if (currentLang == AppLanguage.HI) "उधार एंट्री सहेजी गई" else "Udhar entry saved"
                                        )
                                    },
                                    onRecordPayment = { udharId, amt, method, dateMs, note ->
                                        viewModel.recordUdharPayment(
                                            udharId = udharId,
                                            amountPaise = amt,
                                            paymentMethod = method,
                                            dateEpochMs = dateMs,
                                            note = note,
                                            successMsg = if (currentLang == AppLanguage.HI) "भुगतान दर्ज किया गया" else "Payment recorded"
                                        )
                                    },
                                    onDeleteUdhar = { id ->
                                        viewModel.deleteUdharEntry(
                                            id,
                                            if (currentLang == AppLanguage.HI) "उधार एंट्री हटाई गई" else "Udhar entry deleted"
                                        )
                                    }
                                )
                            }

                            AppDestination.INCOME -> {
                                IncomeExpenseScreen(
                                    isIncomeMode = true,
                                    transactions = transactions,
                                    udharEntries = udharEntries,
                                    currencySymbol = shopProfile.currencySymbol,
                                    onSaveEntry = { existing, type, category, amt, dateMs, method, desc ->
                                        viewModel.saveManualTransaction(
                                            existing = existing,
                                            type = type,
                                            category = category,
                                            amountPaise = amt,
                                            dateEpochMs = dateMs,
                                            paymentMethod = method,
                                            toPaymentMethod = null,
                                            description = desc,
                                            successMsg = if (currentLang == AppLanguage.HI) "आय सहेजी गई" else "Income saved"
                                        )
                                    },
                                    onDeleteEntry = { id ->
                                        viewModel.deleteTransaction(
                                            id,
                                            if (currentLang == AppLanguage.HI) "एंट्री हटाई गई" else "Entry deleted"
                                        )
                                    }
                                )
                            }

                            AppDestination.EXPENSES -> {
                                IncomeExpenseScreen(
                                    isIncomeMode = false,
                                    transactions = transactions,
                                    udharEntries = udharEntries,
                                    currencySymbol = shopProfile.currencySymbol,
                                    onSaveEntry = { existing, type, category, amt, dateMs, method, desc ->
                                        viewModel.saveManualTransaction(
                                            existing = existing,
                                            type = type,
                                            category = category,
                                            amountPaise = amt,
                                            dateEpochMs = dateMs,
                                            paymentMethod = method,
                                            toPaymentMethod = null,
                                            description = desc,
                                            successMsg = if (currentLang == AppLanguage.HI) "खर्च सहेजा गया" else "Expense saved"
                                        )
                                    },
                                    onDeleteEntry = { id ->
                                        viewModel.deleteTransaction(
                                            id,
                                            if (currentLang == AppLanguage.HI) "एंट्री हटाई गई" else "Entry deleted"
                                        )
                                    }
                                )
                            }

                            AppDestination.TRANSACTIONS -> {
                                TransactionsScreen(
                                    transactions = transactions,
                                    currencySymbol = shopProfile.currencySymbol,
                                    onSaveTransfer = { amt, fromAcc, toAcc, desc ->
                                        viewModel.saveManualTransaction(
                                            existing = null,
                                            type = TransactionType.ACCOUNT_TRANSFER,
                                            category = "Account Transfer",
                                            amountPaise = amt,
                                            dateEpochMs = System.currentTimeMillis(),
                                            paymentMethod = fromAcc,
                                            toPaymentMethod = toAcc,
                                            description = desc,
                                            successMsg = if (currentLang == AppLanguage.HI) "खाता ट्रांसफर सहेजा गया" else "Account transfer recorded"
                                        )
                                    },
                                    onDeleteTransaction = { id ->
                                        viewModel.deleteTransaction(
                                            id,
                                            if (currentLang == AppLanguage.HI) "लेन-देन हटाया गया" else "Transaction deleted"
                                        )
                                    }
                                )
                            }

                            AppDestination.SERVICES -> {
                                ServicesScreen(
                                    services = services,
                                    currencySymbol = shopProfile.currencySymbol,
                                    onSaveService = { existing, name, cat, price, unit ->
                                        viewModel.saveService(
                                            existing = existing,
                                            name = name,
                                            category = cat,
                                            defaultPricePaise = price,
                                            unit = unit,
                                            successMsg = if (currentLang == AppLanguage.HI) "सेवा सहेजी गई" else "Service saved"
                                        )
                                    },
                                    onDeleteService = { id ->
                                        viewModel.deleteService(
                                            id,
                                            if (currentLang == AppLanguage.HI) "सेवा हटाई गई" else "Service deleted"
                                        )
                                    },
                                    onQuickBill = { service ->
                                        viewModel.queueServiceForNewReceipt(service)
                                        currentDestination = AppDestination.RECEIPTS
                                    }
                                )
                            }

                            AppDestination.REPORTS -> {
                                ReportsScreen(
                                    shopProfile = shopProfile,
                                    report = reportSummary,
                                    selectedPreset = datePreset,
                                    customRange = customRange,
                                    onSelectDateFilter = viewModel::setDateFilter
                                )
                            }

                            AppDestination.SETTINGS -> {
                                SettingsScreen(
                                    shopProfile = shopProfile,
                                    securityPrefs = securityPrefs,
                                    syncStatus = syncStatus,
                                    userEmail = userEmail,
                                    hasDemoData = hasDemoData,
                                    onSaveProfile = { profile ->
                                        viewModel.saveShopProfile(
                                            profile,
                                            if (currentLang == AppLanguage.HI) "दुकान प्रोफ़ाइल सहेजी गई" else "Shop profile saved"
                                        )
                                    },
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetPin = { pin ->
                                        viewModel.setPin(
                                            pin,
                                            if (currentLang == AppLanguage.HI) "PIN लॉक सक्रिय किया गया" else "PIN lock enabled"
                                        )
                                        unlockedInSession = true
                                    },
                                    onDisablePin = {
                                        viewModel.disablePin(
                                            if (currentLang == AppLanguage.HI) "PIN लॉक बंद किया गया" else "PIN lock disabled"
                                        )
                                    },
                                    onSyncNow = viewModel::syncWithCloud,
                                    onPullFromCloud = viewModel::pullFromCloud,
                                    onBuildBackupJson = viewModel::buildBackupJson,
                                    onRestoreBackupJson = viewModel::restoreFromJson,
                                    onLoadDemo = {
                                        viewModel.loadDemoData(
                                            if (currentLang == AppLanguage.HI) "सैंपल डेमो डेटा लोड किया गया" else "Sample DEMO data loaded"
                                        )
                                    },
                                    onRemoveDemo = {
                                        viewModel.removeDemoData(
                                            if (currentLang == AppLanguage.HI) "डेमो डेटा हटाया गया" else "Demo data removed"
                                        )
                                    },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showMoreSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showMoreSheet = false },
                sheetState = sheetState,
                containerColor = ElevatedCharcoal
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.navMore,
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftLavender
                    )
                    Spacer(Modifier.height(4.dp))
                    moreDestinations.forEach { (dest, labelIcon) ->
                        val (label, icon) = labelIcon
                        val selected = currentDestination == dest
                        Surface(
                            color = if (selected) MutedPurpleTint else DarkCharcoal,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    currentDestination = dest
                                    showMoreSheet = false
                                }
                                .testTag("more_${dest.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) SoftLavender else PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) SoftLavender else PureWhite
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
