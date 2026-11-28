package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.DateFilterPreset
import com.example.data.model.ReportSummary
import com.example.data.model.ShopProfileEntity
import com.example.ui.components.CategoryBreakdownList
import com.example.ui.components.CurrencyAmountText
import com.example.ui.components.DarkGlassCard
import com.example.ui.components.DateFilterBar
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.PurpleHeroCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningOrange
import com.example.util.PdfGenerator
import com.example.util.ShareAndPrintHelper

@Composable
fun ReportsScreen(
    shopProfile: ShopProfileEntity,
    report: ReportSummary,
    selectedPreset: DateFilterPreset,
    customRange: Pair<Long, Long>?,
    onSelectDateFilter: (DateFilterPreset, Long?, Long?) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val sym = shopProfile.currencySymbol

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val file = PdfGenerator.generateReportPdf(context, shopProfile, selectedPreset.name, report)
            val ok = ShareAndPrintHelper.copyPdfToUri(context, file, uri)
            Toast.makeText(
                context,
                if (ok) "Report PDF saved" else "Failed to save PDF",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.reportsTitle, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
        }

        item {
            DateFilterBar(
                selectedPreset = selectedPreset,
                customRange = customRange,
                onSelectPreset = onSelectDateFilter
            )
        }

        // Profit & Loss Hero Card
        item {
            PurpleHeroCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.profitAndLoss, style = MaterialTheme.typography.titleMedium, color = SoftLavender)
                Spacer(Modifier.height(6.dp))
                CurrencyAmountText(
                    amountPaise = report.netProfitPaise,
                    symbol = sym,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (report.netProfitPaise >= 0) PureWhite else DangerRed
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.totalIncome, style = MaterialTheme.typography.labelSmall, color = SoftLavender)
                        CurrencyAmountText(report.totalIncomePaise, sym, color = SuccessGreen)
                    }
                    Column {
                        Text(strings.totalExpense, style = MaterialTheme.typography.labelSmall, color = SoftLavender)
                        CurrencyAmountText(report.totalExpensePaise, sym, color = DangerRed)
                    }
                    Column {
                        Text(strings.totalBilled, style = MaterialTheme.typography.labelSmall, color = SoftLavender)
                        CurrencyAmountText(report.totalBilledPaise, sym, color = PureWhite)
                    }
                }
            }
        }

        // Cash Flow & Account Modes
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.cashFlow, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.cash, style = MaterialTheme.typography.labelSmall, color = SoftGrey)
                        CurrencyAmountText(report.cashNetPaise, sym, color = SuccessGreen)
                    }
                    Column {
                        Text(strings.upi, style = MaterialTheme.typography.labelSmall, color = SoftGrey)
                        CurrencyAmountText(report.upiNetPaise, sym, color = VioletAccent)
                    }
                    Column {
                        Text(strings.bank, style = MaterialTheme.typography.labelSmall, color = SoftGrey)
                        CurrencyAmountText(report.bankNetPaise, sym, color = InfoCyan)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.receivables, style = MaterialTheme.typography.labelSmall, color = SoftGrey)
                        CurrencyAmountText(report.receivablesPaise, sym, color = WarningOrange)
                    }
                    Column {
                        Text(strings.payables, style = MaterialTheme.typography.labelSmall, color = SoftGrey)
                        CurrencyAmountText(report.payablesPaise, sym, color = DangerRed)
                    }
                }
            }
        }

        // Income vs Expense Chart
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${strings.totalIncome} vs ${strings.totalExpense}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(10.dp))
                IncomeExpenseBarChart(
                    points = report.cashflowSeries,
                    incomeLabel = strings.totalIncome,
                    expenseLabel = strings.totalExpense
                )
            }
        }

        // Income Breakdown
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${strings.incomeTitle} (${strings.category})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(10.dp))
                CategoryBreakdownList(
                    items = report.incomeByCategory,
                    barColor = SuccessGreen,
                    currencySymbol = sym,
                    emptyLabel = strings.noDataYet
                )
            }
        }

        // Expense Breakdown
        item {
            DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${strings.expenseTitle} (${strings.category})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(10.dp))
                CategoryBreakdownList(
                    items = report.expenseByCategory,
                    barColor = DangerRed,
                    currencySymbol = sym,
                    emptyLabel = strings.noDataYet
                )
            }
        }

        // Export / Share Report PDF
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { savePdfLauncher.launch("DigiHisab_Report_${selectedPreset.name}.pdf") },
                    modifier = Modifier.weight(1f).testTag("download_report_pdf_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.downloadPdf, color = PureWhite)
                }
                Button(
                    onClick = {
                        val file = PdfGenerator.generateReportPdf(context, shopProfile, selectedPreset.name, report)
                        ShareAndPrintHelper.sharePdf(
                            context,
                            file,
                            "${shopProfile.shopName} Financial Report (${selectedPreset.name})",
                            preferWhatsApp = false
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    modifier = Modifier.weight(1f).testTag("share_report_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings.lang == AppLanguage.HI) "शेयर PDF" else "Share PDF")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
