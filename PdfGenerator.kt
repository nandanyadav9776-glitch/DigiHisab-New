package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.R
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ReceiptEntity
import com.example.data.model.ReceiptLayout
import com.example.data.model.ReportSummary
import com.example.data.model.ShopProfileEntity
import com.example.data.repository.AccountingCalculator
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    fun generateReceiptPdf(
        context: Context,
        receipt: ReceiptEntity,
        profile: ShopProfileEntity
    ): File {
        val layout = ReceiptLayout.fromRaw(receipt.layoutType)
        val isDetailed = layout == ReceiptLayout.DETAILED
        val pageWidth = if (isDetailed) 595 else 440
        val items = receipt.parsedItems()
        val minHeight = if (isDetailed) 842 else 620
        val extraHeight = (items.size - 4).coerceAtLeast(0) * 28
        val pageHeight = minHeight + extraHeight

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        if (isDetailed) {
            drawDetailedReceipt(context, canvas, pageWidth, pageHeight, receipt, profile)
        } else {
            drawStandardReceipt(context, canvas, pageWidth, pageHeight, receipt, profile)
        }

        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeNo = receipt.receiptNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(outDir, "Receipt_$safeNo.pdf")
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        return outFile
    }

    private fun loadShopBitmap(context: Context, profile: ShopProfileEntity): Bitmap? {
        return try {
            val logoUri = profile.logoUri
            if (!logoUri.isNullOrBlank()) {
                val file = File(logoUri)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else {
                    context.contentResolver.openInputStream(Uri.parse(logoUri))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
            } else {
                BitmapFactory.decodeResource(context.resources, R.drawable.img_shop_logo)
            }
        } catch (_: Exception) {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_shop_logo)
        }
    }

    private fun drawStandardReceipt(
        context: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        receipt: ReceiptEntity,
        profile: ShopProfileEntity
    ) {
        canvas.drawColor(Color.WHITE)
        val purple = Color.rgb(109, 40, 217)
        val darkText = Color.rgb(15, 23, 42)
        val mutedText = Color.rgb(100, 116, 139)
        val lineColor = Color.rgb(226, 232, 240)

        val headerPaint = Paint().apply { color = purple }
        canvas.drawRect(0f, 0f, w.toFloat(), 94f, headerPaint)

        val logo = loadShopBitmap(context, profile)
        if (logo != null) {
            val dest = RectF(20f, 20f, 70f, 70f)
            canvas.drawBitmap(logo, null, dest, null)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(233, 213, 255)
            textSize = 10f
        }
        val textStartX = if (logo != null) 82f else 20f
        canvas.drawText(profile.shopName.take(36), textStartX, 38f, titlePaint)
        canvas.drawText(profile.address.take(46), textStartX, 55f, subPaint)
        canvas.drawText("Mob: ${profile.phone}", textStartX, 71f, subPaint)

        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 11f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 10f
        }
        val rightPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(bodyBold).apply { textAlign = Paint.Align.RIGHT }
        val borderPaint = Paint().apply { color = lineColor; strokeWidth = 1f }

        var y = 118f
        canvas.drawText("Receipt: ${receipt.receiptNumber}", 20f, y, bodyBold)
        canvas.drawText(AccountingCalculator.formatDateTime(receipt.dateEpochMs), w - 20f, y, Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT })
        y += 18f
        canvas.drawText("Customer: ${receipt.customerName}", 20f, y, bodyPaint)
        if (receipt.customerPhone.isNotBlank()) {
            canvas.drawText("Mob: ${receipt.customerPhone}", w - 20f, y, rightPaint)
        }
        y += 14f
        canvas.drawLine(20f, y, w - 20f, y, borderPaint)
        y += 18f

        // Table Header
        canvas.drawRect(20f, y - 13f, w - 20f, y + 7f, Paint().apply { color = Color.rgb(245, 243, 255) })
        canvas.drawText("Service / Item", 26f, y, bodyBold)
        canvas.drawText("Qty", 270f, y, Paint(bodyBold).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Rate", 340f, y, Paint(bodyBold).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Total", w - 26f, y, rightBold)
        y += 20f

        val sym = profile.currencySymbol
        receipt.parsedItems().forEach { item ->
            canvas.drawText(item.serviceName.take(32), 26f, y, bodyPaint)
            canvas.drawText("${item.quantity}", 270f, y, Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT })
            canvas.drawText(AccountingCalculator.formatInr(item.ratePaise, sym), 340f, y, rightPaint)
            canvas.drawText(AccountingCalculator.formatInr(item.lineTotalPaise, sym), w - 26f, y, rightPaint)
            y += 20f
        }

        y += 4f
        canvas.drawLine(20f, y, w - 20f, y, borderPaint)
        y += 20f

        canvas.drawText("Subtotal", 240f, y, mutedPaint)
        canvas.drawText(AccountingCalculator.formatInr(receipt.subtotalPaise, sym), w - 26f, y, rightPaint)
        y += 16f
        if (receipt.discountPaise > 0L) {
            canvas.drawText("Discount", 240f, y, mutedPaint)
            canvas.drawText("-${AccountingCalculator.formatInr(receipt.discountPaise, sym)}", w - 26f, y, rightPaint)
            y += 16f
        }
        canvas.drawText("Grand Total", 240f, y, bodyBold)
        canvas.drawText(AccountingCalculator.formatInr(receipt.grandTotalPaise, sym), w - 26f, y, rightBold)
        y += 18f
        canvas.drawText("Paid (${receipt.paymentMethod})", 240f, y, Paint(bodyPaint).apply { color = Color.rgb(21, 128, 61) })
        canvas.drawText(AccountingCalculator.formatInr(receipt.paidPaise, sym), w - 26f, y, Paint(rightBold).apply { color = Color.rgb(21, 128, 61) })
        y += 18f
        if (receipt.duePaise > 0L) {
            canvas.drawText("Remaining Due", 240f, y, Paint(bodyBold).apply { color = Color.rgb(180, 83, 9) })
            canvas.drawText(AccountingCalculator.formatInr(receipt.duePaise, sym), w - 26f, y, Paint(rightBold).apply { color = Color.rgb(180, 83, 9) })
            y += 20f
        }

        // Status Pill
        val statusText = when (PaymentStatus.fromRaw(receipt.paymentStatus)) {
            PaymentStatus.PAID -> "PAID"
            PaymentStatus.PARTIAL -> "PARTIAL"
            PaymentStatus.UNPAID -> "UNPAID"
        }
        val statusColor = when (PaymentStatus.fromRaw(receipt.paymentStatus)) {
            PaymentStatus.PAID -> Color.rgb(21, 128, 61)
            PaymentStatus.PARTIAL -> Color.rgb(180, 83, 9)
            PaymentStatus.UNPAID -> Color.rgb(185, 28, 28)
        }
        canvas.drawRoundRect(20f, y - 14f, 110f, y + 8f, 6f, 6f, Paint().apply { color = statusColor })
        canvas.drawText(statusText, 65f, y + 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        })

        y = (h - 46).toFloat().coerceAtLeast(y + 36f)
        canvas.drawLine(20f, y, w - 20f, y, borderPaint)
        canvas.drawText(profile.receiptFooter.take(58), w / 2f, y + 18f, Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER })
        canvas.drawText("Generated by DigiHisab", w / 2f, y + 32f, Paint(mutedPaint).apply { textSize = 8.5f; textAlign = Paint.Align.CENTER })
    }

    private fun drawDetailedReceipt(
        context: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        receipt: ReceiptEntity,
        profile: ShopProfileEntity
    ) {
        canvas.drawColor(Color.WHITE)
        val purple = Color.rgb(91, 33, 182)
        val lightPurple = Color.rgb(245, 243, 255)
        val darkText = Color.rgb(15, 23, 42)
        val mutedText = Color.rgb(71, 85, 105)
        val borderColor = Color.rgb(203, 213, 225)

        // Top Banner
        canvas.drawRect(0f, 0f, w.toFloat(), 120f, Paint().apply { color = purple })
        val logo = loadShopBitmap(context, profile)
        if (logo != null) {
            canvas.drawBitmap(logo, null, RectF(32f, 24f, 98f, 90f), null)
        }

        val startX = if (logo != null) 114f else 32f
        canvas.drawText(profile.shopName, startX, 46f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        canvas.drawText(profile.receiptHeader.take(60), startX, 66f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(233, 213, 255); textSize = 11f
        })
        canvas.drawText("${profile.address} | Mob: ${profile.phone}", startX, 86f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 10.5f
        })

        canvas.drawText("SERVICE RECEIPT", w - 32f, 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT
        })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 10.5f }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 12f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 11.5f }

        // Customer & Invoice Meta Cards
        val boxTop = 140f
        val boxBottom = 220f
        val boxStroke = Paint().apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 1f }
        canvas.drawRoundRect(32f, boxTop, 300f, boxBottom, 8f, 8f, Paint().apply { color = lightPurple })
        canvas.drawRoundRect(32f, boxTop, 300f, boxBottom, 8f, 8f, boxStroke)
        canvas.drawText("BILL TO (CUSTOMER)", 44f, boxTop + 20f, labelPaint)
        canvas.drawText(receipt.customerName, 44f, boxTop + 40f, boldPaint)
        canvas.drawText("Mobile: ${receipt.customerPhone.ifBlank { "N/A" }}", 44f, boxTop + 58f, valuePaint)

        canvas.drawRoundRect(316f, boxTop, w - 32f, boxBottom, 8f, 8f, boxStroke)
        canvas.drawText("INVOICE DETAILS", 328f, boxTop + 20f, labelPaint)
        canvas.drawText("Receipt No: ${receipt.receiptNumber}", 328f, boxTop + 40f, boldPaint)
        canvas.drawText("Date: ${AccountingCalculator.formatDateTime(receipt.dateEpochMs)}", 328f, boxTop + 58f, valuePaint)
        canvas.drawText("Mode: ${receipt.paymentMethod} | Status: ${receipt.paymentStatus}", 328f, boxTop + 74f, labelPaint)

        // Item Table
        var y = 250f
        canvas.drawRect(32f, y - 16f, w - 32f, y + 10f, Paint().apply { color = purple })
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        canvas.drawText("#", 42f, y, thPaint)
        canvas.drawText("Service / Description", 72f, y, thPaint)
        canvas.drawText("Qty", 360f, y, Paint(thPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Rate", 445f, y, Paint(thPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Total", w - 42f, y, Paint(thPaint).apply { textAlign = Paint.Align.RIGHT })
        y += 28f

        val sym = profile.currencySymbol
        val rightVal = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }
        receipt.parsedItems().forEachIndexed { index, item ->
            if (index % 2 == 1) {
                canvas.drawRect(32f, y - 15f, w - 32f, y + 9f, Paint().apply { color = Color.rgb(248, 250, 252) })
            }
            canvas.drawText("${index + 1}", 42f, y, valuePaint)
            canvas.drawText(item.serviceName.take(40), 72f, y, valuePaint)
            canvas.drawText("${item.quantity}", 360f, y, rightVal)
            canvas.drawText(AccountingCalculator.formatInr(item.ratePaise, sym), 445f, y, rightVal)
            canvas.drawText(AccountingCalculator.formatInr(item.lineTotalPaise, sym), w - 42f, y, rightVal)
            y += 26f
        }

        y += 12f
        canvas.drawLine(32f, y, w - 32f, y, Paint().apply { color = borderColor; strokeWidth = 1f })
        y += 24f

        // Totals Summary Box
        val sumLeft = 330f
        val rightBold = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Subtotal", sumLeft, y, valuePaint)
        canvas.drawText(AccountingCalculator.formatInr(receipt.subtotalPaise, sym), w - 36f, y, rightVal)
        y += 20f
        if (receipt.discountPaise > 0L) {
            canvas.drawText("Discount", sumLeft, y, valuePaint)
            canvas.drawText("-${AccountingCalculator.formatInr(receipt.discountPaise, sym)}", w - 36f, y, rightVal)
            y += 20f
        }
        canvas.drawRect(sumLeft - 10f, y - 16f, w - 32f, y + 10f, Paint().apply { color = lightPurple })
        canvas.drawText("Grand Total", sumLeft, y, boldPaint)
        canvas.drawText(AccountingCalculator.formatInr(receipt.grandTotalPaise, sym), w - 36f, y, rightBold)
        y += 24f

        canvas.drawText("Amount Paid (${receipt.paymentMethod})", sumLeft, y, Paint(valuePaint).apply { color = Color.rgb(21, 128, 61) })
        canvas.drawText(AccountingCalculator.formatInr(receipt.paidPaise, sym), w - 36f, y, Paint(rightBold).apply { color = Color.rgb(21, 128, 61) })
        y += 20f
        if (receipt.duePaise > 0L) {
            canvas.drawText("Remaining Due", sumLeft, y, Paint(boldPaint).apply { color = Color.rgb(180, 83, 9) })
            canvas.drawText(AccountingCalculator.formatInr(receipt.duePaise, sym), w - 36f, y, Paint(rightBold).apply { color = Color.rgb(180, 83, 9) })
            y += 20f
        }

        if (receipt.notes.isNotBlank()) {
            canvas.drawText("Notes: ${receipt.notes.take(65)}", 32f, y, labelPaint)
        }

        // Signature & Footer
        val footerY = (h - 90).toFloat()
        canvas.drawLine(w - 190f, footerY, w - 32f, footerY, Paint().apply { color = mutedText; strokeWidth = 1f })
        canvas.drawText("Authorized Signatory", w - 111f, footerY + 16f, Paint(labelPaint).apply { textAlign = Paint.Align.CENTER })
        canvas.drawText(profile.shopName, w - 111f, footerY + 30f, Paint(labelPaint).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f })

        canvas.drawLine(32f, h - 42f, w - 32f, h - 42f, Paint().apply { color = borderColor })
        canvas.drawText(profile.receiptFooter, w / 2f, h - 24f, Paint(labelPaint).apply { textAlign = Paint.Align.CENTER })
    }

    fun generateReportPdf(
        context: Context,
        profile: ShopProfileEntity,
        periodTitle: String,
        report: ReportSummary
    ): File {
        val w = 595
        val h = 842
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val purple = Color.rgb(91, 33, 182)
        val darkText = Color.rgb(15, 23, 42)
        val mutedText = Color.rgb(100, 116, 139)
        val sym = profile.currencySymbol

        canvas.drawRect(0f, 0f, w.toFloat(), 96f, Paint().apply { color = purple })
        canvas.drawText("${profile.shopName} — Financial Report", 32f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        canvas.drawText("Period: $periodTitle | Generated: ${AccountingCalculator.formatDateTime(System.currentTimeMillis())}", 32f, 70f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(233, 213, 255); textSize = 11f
        })

        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 11.5f }
        val right = Paint(text).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(bold).apply { textAlign = Paint.Align.RIGHT }

        var y = 134f
        canvas.drawText("PROFIT & LOSS SUMMARY", 32f, y, bold)
        y += 24f
        val rows = listOf(
            "Total Billed Sales (${report.receiptCount} receipts)" to AccountingCalculator.formatInr(report.totalBilledPaise, sym),
            "Total Income Received" to AccountingCalculator.formatInr(report.totalIncomePaise, sym),
            "Total Expenses" to AccountingCalculator.formatInr(report.totalExpensePaise, sym),
            "Net Profit / Loss" to AccountingCalculator.formatInr(report.netProfitPaise, sym),
            "Cash Net Flow" to AccountingCalculator.formatInr(report.cashNetPaise, sym),
            "UPI Net Flow" to AccountingCalculator.formatInr(report.upiNetPaise, sym),
            "Bank Net Flow" to AccountingCalculator.formatInr(report.bankNetPaise, sym),
            "Total Customer Receivables (Lena Hai)" to AccountingCalculator.formatInr(report.receivablesPaise, sym),
            "Total Payables (Dena Hai)" to AccountingCalculator.formatInr(report.payablesPaise, sym)
        )
        rows.forEachIndexed { idx, (label, value) ->
            if (idx % 2 == 0) {
                canvas.drawRect(32f, y - 14f, w - 32f, y + 8f, Paint().apply { color = Color.rgb(248, 250, 252) })
            }
            canvas.drawText(label, 40f, y, if (idx == 3) bold else text)
            canvas.drawText(value, w - 40f, y, if (idx == 3) rightBold else right)
            y += 24f
        }

        y += 18f
        canvas.drawText("INCOME BY CATEGORY", 32f, y, bold)
        y += 20f
        if (report.incomeByCategory.isEmpty()) {
            canvas.drawText("No income entries in selected range", 40f, y, Paint(text).apply { color = mutedText })
            y += 20f
        } else {
            report.incomeByCategory.take(6).forEach { cat ->
                canvas.drawText(cat.category, 40f, y, text)
                canvas.drawText(AccountingCalculator.formatInr(cat.amountPaise, sym), w - 40f, y, right)
                y += 18f
            }
        }

        y += 16f
        canvas.drawText("EXPENSES BY CATEGORY", 32f, y, bold)
        y += 20f
        if (report.expenseByCategory.isEmpty()) {
            canvas.drawText("No expense entries in selected range", 40f, y, Paint(text).apply { color = mutedText })
        } else {
            report.expenseByCategory.take(6).forEach { cat ->
                canvas.drawText(cat.category, 40f, y, text)
                canvas.drawText(AccountingCalculator.formatInr(cat.amountPaise, sym), w - 40f, y, right)
                y += 18f
            }
        }

        canvas.drawText("DigiHisab Accounting Report", w / 2f, h - 28f, Paint(text).apply { color = mutedText; textSize = 9.5f; textAlign = Paint.Align.CENTER })
        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(outDir, "DigiHisab_Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }
}
