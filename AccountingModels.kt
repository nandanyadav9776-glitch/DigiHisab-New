package com.example.data.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardSummary(
    val todayIncomePaise: Long = 0L,
    val todayExpensePaise: Long = 0L,
    val monthIncomePaise: Long = 0L,
    val monthExpensePaise: Long = 0L,
    val filteredIncomePaise: Long = 0L,
    val filteredExpensePaise: Long = 0L,
    val totalIncomePaise: Long = 0L,
    val totalExpensePaise: Long = 0L,
    val netProfitPaise: Long = 0L,
    val filteredProfitPaise: Long = 0L,
    val totalReceivablesPaise: Long = 0L,
    val totalPayablesPaise: Long = 0L,
    val cashBalancePaise: Long = 0L,
    val upiBalancePaise: Long = 0L,
    val bankBalancePaise: Long = 0L,
    val totalBilledSalesPaise: Long = 0L,
    val totalReceiptCollectedPaise: Long = 0L,
    val totalReceiptDuePaise: Long = 0L,
    val hasDemoData: Boolean = false
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalBilledPaise: Long,
    val totalPaidPaise: Long,
    val outstandingPaise: Long,
    val receiptCount: Int
)

data class CategoryBreakdown(
    val category: String,
    val amountPaise: Long,
    val fraction: Float
)

data class DailyCashflowPoint(
    val label: String,
    val incomePaise: Long,
    val expensePaise: Long
)

data class ReportSummary(
    val totalBilledPaise: Long = 0L,
    val totalIncomePaise: Long = 0L,
    val totalExpensePaise: Long = 0L,
    val netProfitPaise: Long = 0L,
    val cashInflowPaise: Long = 0L,
    val cashOutflowPaise: Long = 0L,
    val cashNetPaise: Long = 0L,
    val upiNetPaise: Long = 0L,
    val bankNetPaise: Long = 0L,
    val receivablesPaise: Long = 0L,
    val payablesPaise: Long = 0L,
    val incomeByCategory: List<CategoryBreakdown> = emptyList(),
    val expenseByCategory: List<CategoryBreakdown> = emptyList(),
    val cashflowSeries: List<DailyCashflowPoint> = emptyList(),
    val receiptCount: Int = 0,
    val transactionCount: Int = 0
)

sealed interface CloudSyncStatus {
    data object Idle : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data class Synced(val timestampMs: Long, val uploadedCount: Int, val downloadedCount: Int) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}
