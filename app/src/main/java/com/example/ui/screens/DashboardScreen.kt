package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CloudSyncStatus
import com.example.data.model.DashboardSummary
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentStatus
import com.example.data.model.ReceiptEntity
import com.example.data.model.ShopProfileEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.DateFilterBar
import com.example.ui.components.DemoBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.PurpleHeroCard
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.MutedPurpleTint
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningOrange

@Composable
fun DashboardScreen(
    shopProfile: ShopProfileEntity,
    summary: DashboardSummary,
    receipts: List<ReceiptEntity>,
    transactions: List<TransactionEntity>,
    selectedPreset: DateFilterPreset,
    customRange: Pair<Long, Long>?,
    syncStatus: CloudSyncStatus,
    onSelectDateFilter: (DateFilterPreset, Long?, Long?) -> Unit,
    onSyncNow: () -> Unit,
    onRemoveDemo: () -> Unit,
    onLoadDemo: () -> Unit,
    onNavigateNewReceipt: () -> Unit,
    onNavigateIncome: () -> Unit,
    onNavigateExpense: () -> Unit,
    onNavigateUdhar: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateTransactions: () -> Unit,
    onOpenReceipt: (ReceiptEntity) -> Unit
) {
    val strings = LocalStrings.current
    val sym = shopProfile.currencySymbol

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ShopLogoAvatar(logoPath = shopProfile.logoUri, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = shopProfile.shopName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.appName} • ${strings.tagline}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftLavender,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onSyncNow,
                    modifier = Modifier.testTag("dashboard_sync_button")
                ) {
                    when (syncStatus) {
                        is CloudSyncStatus.Syncing -> CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = PrimaryPurple,
                            strokeWidth = 2.dp
                        )
                        is CloudSyncStatus.Synced -> Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = "Synced",
                            tint = SuccessGreen
                        )
                        else -> Icon(
                            Icons.Rounded.CloudSync,
                            contentDescription = "Sync Cloud",
                            tint = SoftLavender
                        )
                    }
                }
            }
        }

        // Demo Banner
        if (summary.hasDemoData) {
            item {
                DemoBanner(onRemoveDemo = onRemoveDemo)
            }
        }

        // Date Filter Bar
        item {
            DateFilterBar(
                selectedPreset = selectedPreset,
                customRange = customRange,
                onSelectPreset = onSelectDateFilter
            )
        }

        // Hero Net Profit & Filtered Summary Card
        item {
            PurpleHeroCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.netProfit,
                        style = MaterialTheme.typography.titleSmall,
                        color = SoftLavender
                    )
                    StatusBadge(
                        text = "${receipts.size} ${strings.navReceipts}",
                        textColor = PureWhite,
                        backgroundColor = Color.White.copy(alpha = 0.14f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                CurrencyAmountText(
                    amountPaise = summary.netProfitPaise,
                    symbol = sym,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (summary.netProfitPaise >= 0) PureWhite else Color(0xFFFCA5A5)
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroSubMetric(
                        label = "${strings.totalIncome} (${selectedPreset.name})",
                        amountPaise = summary.filteredIncomePaise,
                        symbol = sym,
                        color = Color(0xFF86EFAC),
                        modifier = Modifier.weight(1f)
                    )
                    HeroSubMetric(
                        label = "${strings.totalExpense} (${selectedPreset.name})",
                        amountPaise = summary.filteredExpensePaise,
                        symbol = sym,
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Account Balances Row (Cash, UPI, Bank)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BalanceMiniCard(
                    title = strings.cashBalance,
                    amountPaise = summary.cashBalancePaise,
                    symbol = sym,
                    icon = Icons.Rounded.Payments,
                    accent = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                BalanceMiniCard(
                    title = strings.upiBalance,
                    amountPaise = summary.upiBalancePaise,
                    symbol = sym,
                    icon = Icons.Rounded.QrCode2,
                    accent = VioletAccent,
                    modifier = Modifier.weight(1f)
                )
                BalanceMiniCard(
                    title = strings.bankBalance,
                    amountPaise = summary.bankBalancePaise,
                    symbol = sym,
                    icon = Icons.Rounded.AccountBalance,
                    accent = InfoCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // KPI Grid: Today, Monthly, Total, Udhar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = strings.todayIncome,
                        amountPaise = summary.todayIncomePaise,
                        symbol = sym,
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateIncome
                    )
                    KpiCard(
                        title = strings.todayExpense,
                        amountPaise = summary.todayExpensePaise,
                        symbol = sym,
                        icon = Icons.AutoMirrored.Rounded.TrendingDown,
                        accent = DangerRed,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateExpense
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = strings.monthlyIncome,
                        amountPaise = summary.monthIncomePaise,
                        symbol = sym,
                        icon = Icons.Rounded.CurrencyRupee,
                        accent = PrimaryPurple,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateIncome
                    )
                    KpiCard(
                        title = strings.monthlyExpense,
                        amountPaise = summary.monthExpensePaise,
                        symbol = sym,
                        icon = Icons.Rounded.CurrencyRupee,
                        accent = WarningOrange,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateExpense
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = strings.receivables,
                        amountPaise = summary.totalReceivablesPaise,
                        symbol = sym,
                        icon = Icons.Rounded.ReceiptLong,
                        accent = WarningOrange,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateUdhar
                    )
                    KpiCard(
                        title = strings.payables,
                        amountPaise = summary.totalPayablesPaise,
                        symbol = sym,
                        icon = Icons.Rounded.AccountBalance,
                        accent = DangerRed,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateUdhar
                    )
                }
            }
        }

        // Quick Actions
        item {
            Column {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(strings.newReceipt, Icons.Rounded.ReceiptLong, PrimaryPurple, "qa_new_receipt", onNavigateNewReceipt)
                    QuickActionPill(strings.addIncome, Icons.Rounded.Add, SuccessGreen, "qa_add_income", onNavigateIncome)
                    QuickActionPill(strings.addExpense, Icons.AutoMirrored.Rounded.TrendingDown, DangerRed, "qa_add_expense", onNavigateExpense)
                    QuickActionPill(strings.addUdhar, Icons.Rounded.CurrencyRupee, WarningOrange, "qa_add_udhar", onNavigateUdhar)
                    QuickActionPill(strings.addCustomer, Icons.Rounded.PersonAdd, VioletAccent, "qa_add_customer", onNavigateCustomers)
                    QuickActionPill(strings.accountTransfer, Icons.Rounded.SwapHoriz, InfoCyan, "qa_transfer", onNavigateTransactions)
                }
            }
        }

        // If completely empty, offer quick Demo Data button
        if (receipts.isEmpty() && transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.noDataYet,
                    subtitle = if (strings.lang == AppLanguage.HI)
                        "नई रसीद बनाएं या ऐप को परखने के लिए सैंपल DEMO डेटा लोड करें।"
                    else
                        "Create your first receipt or load optional DEMO sample data to explore reports.",
                    actionLabel = strings.loadDemoData,
                    onAction = onLoadDemo
                )
            }
        }

        // Recent Receipts
        if (receipts.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.recentReceipts, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    TextButton(onClick = onNavigateNewReceipt) {
                        Text(strings.all, color = SoftLavender)
                    }
                }
            }
            items(receipts.take(4).size) { idx ->
                val receipt = receipts[idx]
                DarkGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenReceipt(receipt) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(receipt.receiptNumber, style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                                if (receipt.isDemo) {
                                    StatusBadge("DEMO", WarningOrange, WarningContainer)
                                }
                            }
                            Text(receipt.customerName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(AccountingCalculator.formatDate(receipt.dateEpochMs), style = MaterialTheme.typography.bodySmall, color = SoftGrey)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            CurrencyAmountText(receipt.grandTotalPaise, sym)
                            Spacer(Modifier.height(4.dp))
                            PaymentStatusBadge(PaymentStatus.fromRaw(receipt.paymentStatus))
                        }
                    }
                }
            }
        }

        // Recent Transactions
        if (transactions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.recentTransactions, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    TextButton(onClick = onNavigateTransactions) {
                        Text(strings.all, color = SoftLavender)
                    }
                }
            }
            items(transactions.take(5).size) { idx ->
                val tx = transactions[idx]
                val type = TransactionType.fromRaw(tx.type)
                val isPositive = type == TransactionType.INCOME || type == TransactionType.RECEIPT_PAYMENT || type == TransactionType.CUSTOMER_PAYMENT
                val amountColor = when {
                    type == TransactionType.ACCOUNT_TRANSFER -> InfoCyan
                    isPositive -> SuccessGreen
                    else -> DangerRed
                }
                DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tx.category, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                if (tx.isDemo) StatusBadge("DEMO", WarningOrange, WarningContainer)
                            }
                            if (tx.description.isNotBlank()) {
                                Text(tx.description, style = MaterialTheme.typography.bodySmall, color = SoftGrey, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${AccountingCalculator.formatDate(tx.dateEpochMs)} • ${tx.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = SoftGrey)
                        }
                        CurrencyAmountText(
                            amountPaise = tx.amountPaise,
                            symbol = if (type == TransactionType.ACCOUNT_TRANSFER) "⇄ $sym" else if (isPositive) "+$sym" else "-$sym",
                            color = amountColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubMetric(
    label: String,
    amountPaise: Long,
    symbol: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.28f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            CurrencyAmountText(amountPaise, symbol, color = color, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun BalanceMiniCard(
    title: String,
    amountPaise: Long,
    symbol: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    DarkGlassCard(modifier = modifier, contentPadding = 12.dp) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.labelSmall, color = SoftGrey, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        CurrencyAmountText(amountPaise, symbol, style = MaterialTheme.typography.titleSmall, color = PureWhite)
    }
}

@Composable
private fun KpiCard(
    title: String,
    amountPaise: Long,
    symbol: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    DarkGlassCard(modifier = modifier, onClick = onClick, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = SoftGrey, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        CurrencyAmountText(amountPaise, symbol, color = PureWhite, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCharcoal,
        border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceStroke)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = PureWhite)
        }
    }
}
