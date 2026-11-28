package com.example.data.repository

import com.example.data.model.CategoryBreakdown
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerSummary
import com.example.data.model.DailyCashflowPoint
import com.example.data.model.DashboardSummary
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentMethod
import com.example.data.model.ReceiptEntity
import com.example.data.model.ReportSummary
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UdharDirection
import com.example.data.model.UdharEntryEntity
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object AccountingCalculator {

    private val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
    private val dateTimeFormatter = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.ENGLISH)
    private val dayLabelFormatter = SimpleDateFormat("dd/MM", Locale.ENGLISH)

    fun formatDate(epochMs: Long): String = dateFormatter.format(Date(epochMs))

    fun formatDateTime(epochMs: Long): String = dateTimeFormatter.format(Date(epochMs))

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value < 0) return null
        return (value * 100.0).roundToLong()
    }

    fun paiseToEditString(paise: Long): String {
        val whole = paise / 100
        val rem = abs(paise % 100)
        return if (rem == 0L) whole.toString() else "$whole.${rem.toString().padStart(2, '0')}"
    }

    fun formatInr(paise: Long, symbol: String = "₹"): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remainder = absPaise % 100
        val formattedWhole = formatIndianNumber(rupees)
        val sign = if (negative) "-" else ""
        return if (remainder == 0L) {
            "$sign$symbol$formattedWhole"
        } else {
            "$sign$symbol$formattedWhole.${remainder.toString().padStart(2, '0')}"
        }
    }

    private fun formatIndianNumber(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree"
    }

    fun getDateRange(preset: DateFilterPreset, customStartMs: Long?, customEndMs: Long?): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val now = System.currentTimeMillis()
        return when (preset) {
            DateFilterPreset.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 1)
                start to (cal.timeInMillis - 1)
            }
            DateFilterPreset.WEEK -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis to now
            }
            DateFilterPreset.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis to now
            }
            DateFilterPreset.YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis to now
            }
            DateFilterPreset.ALL -> 0L to Long.MAX_VALUE
            DateFilterPreset.CUSTOM -> (customStartMs ?: 0L) to (customEndMs ?: Long.MAX_VALUE)
        }
    }

    fun isRevenueTransaction(tx: TransactionEntity, receiptLinkedUdharIds: Set<String>): Boolean {
        return when (TransactionType.fromRaw(tx.type)) {
            TransactionType.INCOME -> true
            TransactionType.RECEIPT_PAYMENT -> true
            TransactionType.CUSTOMER_PAYMENT -> tx.udharId != null && tx.udharId in receiptLinkedUdharIds
            else -> false
        }
    }

    fun isExpenseTransaction(tx: TransactionEntity): Boolean {
        return TransactionType.fromRaw(tx.type) == TransactionType.EXPENSE
    }

    fun computeDashboardSummary(
        transactions: List<TransactionEntity>,
        receipts: List<ReceiptEntity>,
        udharEntries: List<UdharEntryEntity>,
        customers: List<CustomerEntity>,
        filterRange: Pair<Long, Long>
    ): DashboardSummary {
        val todayRange = getDateRange(DateFilterPreset.TODAY, null, null)
        val monthRange = getDateRange(DateFilterPreset.MONTH, null, null)

        val receiptLinkedUdharIds = udharEntries
            .filter { it.receiptId != null }
            .map { it.id }
            .toSet()

        var todayIncome = 0L
        var todayExpense = 0L
        var monthIncome = 0L
        var monthExpense = 0L
        var filteredIncome = 0L
        var filteredExpense = 0L
        var totalIncome = 0L
        var totalExpense = 0L

        var cashBalance = 0L
        var upiBalance = 0L
        var bankBalance = 0L

        transactions.forEach { tx ->
            val type = TransactionType.fromRaw(tx.type)
            val method = PaymentMethod.fromRaw(tx.paymentMethod)
            val amount = tx.amountPaise

            // Income & Expense totals (Account transfers NEVER counted)
            if (isRevenueTransaction(tx, receiptLinkedUdharIds)) {
                totalIncome += amount
                if (tx.dateEpochMs in todayRange.first..todayRange.second) todayIncome += amount
                if (tx.dateEpochMs in monthRange.first..monthRange.second) monthIncome += amount
                if (tx.dateEpochMs in filterRange.first..filterRange.second) filteredIncome += amount
            } else if (isExpenseTransaction(tx)) {
                totalExpense += amount
                if (tx.dateEpochMs in todayRange.first..todayRange.second) todayExpense += amount
                if (tx.dateEpochMs in monthRange.first..monthRange.second) monthExpense += amount
                if (tx.dateEpochMs in filterRange.first..filterRange.second) filteredExpense += amount
            }

            // Account Balances (Cash, UPI, Bank)
            when (type) {
                TransactionType.INCOME,
                TransactionType.RECEIPT_PAYMENT,
                TransactionType.CUSTOMER_PAYMENT -> {
                    when (method) {
                        PaymentMethod.CASH -> cashBalance += amount
                        PaymentMethod.UPI -> upiBalance += amount
                        PaymentMethod.BANK -> bankBalance += amount
                        PaymentMethod.NONE -> Unit
                    }
                }
                TransactionType.EXPENSE,
                TransactionType.SUPPLIER_PAYMENT -> {
                    when (method) {
                        PaymentMethod.CASH -> cashBalance -= amount
                        PaymentMethod.UPI -> upiBalance -= amount
                        PaymentMethod.BANK -> bankBalance -= amount
                        PaymentMethod.NONE -> Unit
                    }
                }
                TransactionType.ACCOUNT_TRANSFER -> {
                    when (method) {
                        PaymentMethod.CASH -> cashBalance -= amount
                        PaymentMethod.UPI -> upiBalance -= amount
                        PaymentMethod.BANK -> bankBalance -= amount
                        PaymentMethod.NONE -> Unit
                    }
                    when (PaymentMethod.fromRaw(tx.toPaymentMethod)) {
                        PaymentMethod.CASH -> cashBalance += amount
                        PaymentMethod.UPI -> upiBalance += amount
                        PaymentMethod.BANK -> bankBalance += amount
                        PaymentMethod.NONE -> Unit
                    }
                }
            }
        }

        val receivables = udharEntries
            .filter { UdharDirection.fromRaw(it.direction) == UdharDirection.RECEIVABLE }
            .sumOf { it.remainingPaise } +
            customers.sumOf { it.openingBalancePaise.coerceAtLeast(0L) }

        val payables = udharEntries
            .filter { UdharDirection.fromRaw(it.direction) == UdharDirection.PAYABLE }
            .sumOf { it.remainingPaise }

        val billedSales = receipts.sumOf { it.grandTotalPaise }
        val receiptCollected = receipts.sumOf { it.paidPaise }
        val receiptDue = receipts.sumOf { it.duePaise }

        val hasDemo = transactions.any { it.isDemo } ||
            receipts.any { it.isDemo } ||
            udharEntries.any { it.isDemo } ||
            customers.any { it.isDemo }

        return DashboardSummary(
            todayIncomePaise = todayIncome,
            todayExpensePaise = todayExpense,
            monthIncomePaise = monthIncome,
            monthExpensePaise = monthExpense,
            filteredIncomePaise = filteredIncome,
            filteredExpensePaise = filteredExpense,
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            netProfitPaise = totalIncome - totalExpense,
            filteredProfitPaise = filteredIncome - filteredExpense,
            totalReceivablesPaise = receivables,
            totalPayablesPaise = payables,
            cashBalancePaise = cashBalance,
            upiBalancePaise = upiBalance,
            bankBalancePaise = bankBalance,
            totalBilledSalesPaise = billedSales,
            totalReceiptCollectedPaise = receiptCollected,
            totalReceiptDuePaise = receiptDue,
            hasDemoData = hasDemo
        )
    }

    fun computeCustomerSummaries(
        customers: List<CustomerEntity>,
        receipts: List<ReceiptEntity>,
        udharEntries: List<UdharEntryEntity>
    ): List<CustomerSummary> {
        return customers.map { customer ->
            val custReceipts = receipts.filter { it.customerId == customer.id }
            val custUdharDue = udharEntries
                .filter { it.partyId == customer.id && UdharDirection.fromRaw(it.direction) == UdharDirection.RECEIVABLE }
                .sumOf { it.remainingPaise }
            val totalBilled = custReceipts.sumOf { it.grandTotalPaise }
            val totalPaid = custReceipts.sumOf { it.paidPaise }
            CustomerSummary(
                customer = customer,
                totalBilledPaise = totalBilled,
                totalPaidPaise = totalPaid,
                outstandingPaise = customer.openingBalancePaise + custUdharDue,
                receiptCount = custReceipts.size
            )
        }
    }

    fun computeReportSummary(
        transactions: List<TransactionEntity>,
        receipts: List<ReceiptEntity>,
        udharEntries: List<UdharEntryEntity>,
        customers: List<CustomerEntity>,
        range: Pair<Long, Long>
    ): ReportSummary {
        val filteredTx = transactions.filter { it.dateEpochMs in range.first..range.second }
        val filteredReceipts = receipts.filter { it.dateEpochMs in range.first..range.second }
        val receiptLinkedUdharIds = udharEntries.filter { it.receiptId != null }.map { it.id }.toSet()

        val incomeTxs = filteredTx.filter { isRevenueTransaction(it, receiptLinkedUdharIds) }
        val expenseTxs = filteredTx.filter { isExpenseTransaction(it) }

        val totalIncome = incomeTxs.sumOf { it.amountPaise }
        val totalExpense = expenseTxs.sumOf { it.amountPaise }

        var inflow = 0L
        var outflow = 0L
        var cashNet = 0L
        var upiNet = 0L
        var bankNet = 0L

        filteredTx.forEach { tx ->
            val type = TransactionType.fromRaw(tx.type)
            val method = PaymentMethod.fromRaw(tx.paymentMethod)
            val amt = tx.amountPaise
            when (type) {
                TransactionType.INCOME, TransactionType.RECEIPT_PAYMENT, TransactionType.CUSTOMER_PAYMENT -> {
                    inflow += amt
                    when (method) {
                        PaymentMethod.CASH -> cashNet += amt
                        PaymentMethod.UPI -> upiNet += amt
                        PaymentMethod.BANK -> bankNet += amt
                        PaymentMethod.NONE -> Unit
                    }
                }
                TransactionType.EXPENSE, TransactionType.SUPPLIER_PAYMENT -> {
                    outflow += amt
                    when (method) {
                        PaymentMethod.CASH -> cashNet -= amt
                        PaymentMethod.UPI -> upiNet -= amt
                        PaymentMethod.BANK -> bankNet -= amt
                        PaymentMethod.NONE -> Unit
                    }
                }
                TransactionType.ACCOUNT_TRANSFER -> {
                    when (method) {
                        PaymentMethod.CASH -> cashNet -= amt
                        PaymentMethod.UPI -> upiNet -= amt
                        PaymentMethod.BANK -> bankNet -= amt
                        PaymentMethod.NONE -> Unit
                    }
                    when (PaymentMethod.fromRaw(tx.toPaymentMethod)) {
                        PaymentMethod.CASH -> cashNet += amt
                        PaymentMethod.UPI -> upiNet += amt
                        PaymentMethod.BANK -> bankNet += amt
                        PaymentMethod.NONE -> Unit
                    }
                }
            }
        }

        val incomeCats = incomeTxs.groupBy { it.category }.map { (cat, list) ->
            val sum = list.sumOf { it.amountPaise }
            CategoryBreakdown(cat, sum, if (totalIncome > 0) sum.toFloat() / totalIncome else 0f)
        }.sortedByDescending { it.amountPaise }

        val expenseCats = expenseTxs.groupBy { it.category }.map { (cat, list) ->
            val sum = list.sumOf { it.amountPaise }
            CategoryBreakdown(cat, sum, if (totalExpense > 0) sum.toFloat() / totalExpense else 0f)
        }.sortedByDescending { it.amountPaise }

        val dayBuckets = filteredTx
            .groupBy { dayLabelFormatter.format(Date(it.dateEpochMs)) }
            .entries
            .take(7)
            .map { (label, txs) ->
                DailyCashflowPoint(
                    label = label,
                    incomePaise = txs.filter { isRevenueTransaction(it, receiptLinkedUdharIds) }.sumOf { it.amountPaise },
                    expensePaise = txs.filter { isExpenseTransaction(it) }.sumOf { it.amountPaise }
                )
            }
            .reversed()

        val receivables = udharEntries
            .filter { UdharDirection.fromRaw(it.direction) == UdharDirection.RECEIVABLE }
            .sumOf { it.remainingPaise } +
            customers.sumOf { it.openingBalancePaise.coerceAtLeast(0L) }

        val payables = udharEntries
            .filter { UdharDirection.fromRaw(it.direction) == UdharDirection.PAYABLE }
            .sumOf { it.remainingPaise }

        return ReportSummary(
            totalBilledPaise = filteredReceipts.sumOf { it.grandTotalPaise },
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            netProfitPaise = totalIncome - totalExpense,
            cashInflowPaise = inflow,
            cashOutflowPaise = outflow,
            cashNetPaise = cashNet,
            upiNetPaise = upiNet,
            bankNetPaise = bankNet,
            receivablesPaise = receivables,
            payablesPaise = payables,
            incomeByCategory = incomeCats,
            expenseByCategory = expenseCats,
            cashflowSeries = dayBuckets,
            receiptCount = filteredReceipts.size,
            transactionCount = filteredTx.size
        )
    }

    fun isValidMobileNumber(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.isEmpty() || digits.length in 10..13
    }
}
