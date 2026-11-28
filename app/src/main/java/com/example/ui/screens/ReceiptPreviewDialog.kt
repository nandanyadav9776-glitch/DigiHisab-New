package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.PaymentStatus
import com.example.data.model.ReceiptEntity
import com.example.data.model.ReceiptLayout
import com.example.data.model.ShopProfileEntity
import com.example.data.repository.AccountingCalculator
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningOrange
import com.example.util.PdfGenerator
import com.example.util.ShareAndPrintHelper

@Composable
fun ReceiptPreviewDialog(
    receipt: ReceiptEntity,
    shopProfile: ShopProfileEntity,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var activeLayout by remember(receipt) { mutableStateOf(ReceiptLayout.fromRaw(receipt.layoutType)) }
    val previewReceipt = remember(receipt, activeLayout) { receipt.copy(layoutType = activeLayout.name) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val file = PdfGenerator.generateReceiptPdf(context, previewReceipt, shopProfile)
            val ok = ShareAndPrintHelper.copyPdfToUri(context, file, uri)
            val msg = if (ok) {
                if (strings.lang == AppLanguage.HI) "PDF रसीद सहेजी गई" else "PDF Receipt saved"
            } else {
                if (strings.lang == AppLanguage.HI) "PDF सहेजने में त्रुटि" else "Failed to save PDF"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = ElevatedCharcoal
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Dialog Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.previewReceipt, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = SoftGrey)
                    }
                }

                // Layout Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeLayout == ReceiptLayout.STANDARD,
                        onClick = { activeLayout = ReceiptLayout.STANDARD },
                        label = { Text(strings.standardLayout) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = PureWhite
                        )
                    )
                    FilterChip(
                        selected = activeLayout == ReceiptLayout.DETAILED,
                        onClick = { activeLayout = ReceiptLayout.DETAILED },
                        label = { Text(strings.detailedLayout) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = PureWhite
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Paper Invoice Preview Card (crisp white invoice sheet for authentic Indian receipt look)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    val sym = shopProfile.currencySymbol
                    val items = previewReceipt.parsedItems()
                    Column {
                        // Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DeepPurple)
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ShopLogoAvatar(logoPath = shopProfile.logoUri, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shopProfile.shopName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (activeLayout == ReceiptLayout.DETAILED && shopProfile.receiptHeader.isNotBlank()) {
                                        Text(
                                            text = shopProfile.receiptHeader,
                                            color = Color(0xFFE9D5FF),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = "${shopProfile.address} • ${shopProfile.phone}",
                                        color = Color(0xFFE2E8F0),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = previewReceipt.receiptNumber,
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = AccountingCalculator.formatDateTime(previewReceipt.dateEpochMs),
                                        color = Color(0xFF64748B),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                val status = PaymentStatus.fromRaw(previewReceipt.paymentStatus)
                                val statusColor = when (status) {
                                    PaymentStatus.PAID -> SuccessGreen
                                    PaymentStatus.PARTIAL -> WarningOrange
                                    PaymentStatus.UNPAID -> DangerRed
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = status.name,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = Color(0xFFF5F3FF),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = previewReceipt.customerName,
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (previewReceipt.customerPhone.isNotBlank()) {
                                        Text(
                                            text = "Mob: ${previewReceipt.customerPhone}",
                                            color = Color(0xFF475569),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            // Table Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFEDE9FE))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("Service", color = DeepPurple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(2f))
                                Text("Qty", color = DeepPurple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                if (activeLayout == ReceiptLayout.DETAILED) {
                                    Text("Rate", color = DeepPurple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                }
                                Text("Total", color = DeepPurple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                            }

                            Spacer(Modifier.height(6.dp))
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.serviceName, color = Color(0xFF0F172A), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(2f))
                                    Text("${item.quantity}", color = Color(0xFF334155), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                    if (activeLayout == ReceiptLayout.DETAILED) {
                                        Text(
                                            AccountingCalculator.formatInr(item.ratePaise, sym),
                                            color = Color(0xFF334155),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = MonoFontFamily,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text(
                                        AccountingCalculator.formatInr(item.lineTotalPaise, sym),
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = MonoFontFamily,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFE2E8F0))

                            InvoiceSumRow("Subtotal", AccountingCalculator.formatInr(previewReceipt.subtotalPaise, sym), Color(0xFF475569))
                            if (previewReceipt.discountPaise > 0L) {
                                InvoiceSumRow("Discount", "-${AccountingCalculator.formatInr(previewReceipt.discountPaise, sym)}", Color(0xFF475569))
                            }
                            InvoiceSumRow("Grand Total", AccountingCalculator.formatInr(previewReceipt.grandTotalPaise, sym), Color(0xFF0F172A), bold = true)
                            InvoiceSumRow("Paid (${previewReceipt.paymentMethod})", AccountingCalculator.formatInr(previewReceipt.paidPaise, sym), Color(0xFF15803D), bold = true)
                            if (previewReceipt.duePaise > 0L) {
                                InvoiceSumRow("Remaining Due", AccountingCalculator.formatInr(previewReceipt.duePaise, sym), Color(0xFFB45309), bold = true)
                            }

                            if (previewReceipt.notes.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Note: ${previewReceipt.notes}", color = Color(0xFF64748B), style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = shopProfile.receiptFooter,
                                color = Color(0xFF64748B),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Action Buttons: Download PDF, Share WhatsApp, Print
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            savePdfLauncher.launch("${previewReceipt.receiptNumber}.pdf")
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("download_receipt_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            val pdf = PdfGenerator.generateReceiptPdf(context, previewReceipt, shopProfile)
                            val sym = shopProfile.currencySymbol
                            val msg = "${shopProfile.shopName}\nReceipt: ${previewReceipt.receiptNumber}\nTotal: ${AccountingCalculator.formatInr(previewReceipt.grandTotalPaise, sym)}\nPaid: ${AccountingCalculator.formatInr(previewReceipt.paidPaise, sym)}\nDue: ${AccountingCalculator.formatInr(previewReceipt.duePaise, sym)}"
                            ShareAndPrintHelper.sharePdf(context, pdf, msg, preferWhatsApp = true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.2f).testTag("share_whatsapp_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp", color = Color.Black, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val pdf = PdfGenerator.generateReceiptPdf(context, previewReceipt, shopProfile)
                            ShareAndPrintHelper.printPdfFile(context, pdf, "DigiHisab_${previewReceipt.receiptNumber}")
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("print_receipt_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.printReceipt, color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceSumRow(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = color,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = value,
            color = color,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
