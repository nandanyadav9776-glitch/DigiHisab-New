package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSecurityPrefs
import com.example.data.model.AppLanguage
import com.example.data.model.CloudSyncStatus
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerSummary
import com.example.data.model.DashboardSummary
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentMethod
import com.example.data.model.ReceiptEntity
import com.example.data.model.ReceiptLayout
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ReportSummary
import com.example.data.model.ServiceEntity
import com.example.data.model.ShopProfileEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UdharDirection
import com.example.data.model.UdharEntryEntity
import com.example.data.model.UdharPaymentEntity
import com.example.data.model.UdharStatus
import com.example.data.repository.AccountingCalculator
import com.example.data.repository.DigiHisabRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(
    private val repository: DigiHisabRepository,
    private val currentUserId: String
) : ViewModel() {

    val shopProfile: StateFlow<ShopProfileEntity> = repository.shopProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopProfileEntity())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val services: StateFlow<List<ServiceEntity>> = repository.services
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receipts: StateFlow<List<ReceiptEntity>> = repository.receipts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val udharEntries: StateFlow<List<UdharEntryEntity>> = repository.udharEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val udharPayments: StateFlow<List<UdharPaymentEntity>> = repository.udharPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityPrefs: StateFlow<AppSecurityPrefs> = repository.securityPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSecurityPrefs())

    private val _datePreset = MutableStateFlow(DateFilterPreset.MONTH)
    val datePreset: StateFlow<DateFilterPreset> = _datePreset.asStateFlow()

    private val _customRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customRange: StateFlow<Pair<Long, Long>?> = _customRange.asStateFlow()

    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _preselectedServiceForReceipt = MutableStateFlow<ServiceEntity?>(null)
    val preselectedServiceForReceipt: StateFlow<ServiceEntity?> = _preselectedServiceForReceipt.asStateFlow()

    private val _editingReceipt = MutableStateFlow<ReceiptEntity?>(null)
    val editingReceipt: StateFlow<ReceiptEntity?> = _editingReceipt.asStateFlow()

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        transactions, receipts, udharEntries, customers, combine(_datePreset, _customRange) { p, r -> p to r }
    ) { txList, recList, udhList, custList, (preset, custom) ->
        val range = AccountingCalculator.getDateRange(preset, custom?.first, custom?.second)
        AccountingCalculator.computeDashboardSummary(txList, recList, udhList, custList, range)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val customerSummaries: StateFlow<List<CustomerSummary>> = combine(
        customers, receipts, udharEntries
    ) { custList, recList, udhList ->
        AccountingCalculator.computeCustomerSummaries(custList, recList, udhList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportSummary: StateFlow<ReportSummary> = combine(
        transactions, receipts, udharEntries, customers, combine(_datePreset, _customRange) { p, r -> p to r }
    ) { txList, recList, udhList, custList, (preset, custom) ->
        val range = AccountingCalculator.getDateRange(preset, custom?.first, custom?.second)
        AccountingCalculator.computeReportSummary(txList, recList, udhList, custList, range)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportSummary())

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
        }
    }

    fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    fun setDateFilter(preset: DateFilterPreset, customStartMs: Long? = null, customEndMs: Long? = null) {
        _datePreset.value = preset
        if (preset == DateFilterPreset.CUSTOM && customStartMs != null && customEndMs != null) {
            _customRange.value = customStartMs to customEndMs
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun saveShopProfile(profile: ShopProfileEntity, successMsg: String) {
        viewModelScope.launch {
            repository.saveShopProfile(profile)
            emitToast(successMsg)
        }
    }

    // Customers
    fun saveCustomer(
        existing: CustomerEntity?,
        name: String,
        phone: String,
        address: String,
        notes: String,
        openingBalancePaise: Long,
        successMsg: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = CustomerEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                phone = phone.trim(),
                address = address.trim(),
                notes = notes.trim(),
                openingBalancePaise = openingBalancePaise.coerceAtLeast(0L),
                isDemo = existing?.isDemo ?: false,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
            repository.saveCustomer(entity)
            emitToast(successMsg)
        }
    }

    fun deleteCustomer(customerId: String, successMsg: String) {
        viewModelScope.launch {
            repository.deleteCustomer(currentUserId, customerId)
            emitToast(successMsg)
        }
    }

    // Services
    fun saveService(
        existing: ServiceEntity?,
        name: String,
        category: String,
        defaultPricePaise: Long,
        unit: String,
        successMsg: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = ServiceEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                category = category.trim().ifBlank { "General" },
                defaultPricePaise = defaultPricePaise.coerceAtLeast(0L),
                unit = unit.trim().ifBlank { "Per Service" },
                isDemo = existing?.isDemo ?: false,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
            repository.saveService(entity)
            emitToast(successMsg)
        }
    }

    fun deleteService(serviceId: String, successMsg: String) {
        viewModelScope.launch {
            repository.deleteService(currentUserId, serviceId)
            emitToast(successMsg)
        }
    }

    fun queueServiceForNewReceipt(service: ServiceEntity) {
        _editingReceipt.value = null
        _preselectedServiceForReceipt.value = service
    }

    fun consumePreselectedService() {
        _preselectedServiceForReceipt.value = null
    }

    fun startEditingReceipt(receipt: ReceiptEntity) {
        _editingReceipt.value = receipt
    }

    fun clearEditingReceipt() {
        _editingReceipt.value = null
    }

    // Receipts
    fun saveReceipt(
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
    ) {
        viewModelScope.launch {
            val saved = repository.saveReceipt(
                existingReceiptId = existing?.id,
                existingReceiptNumber = existing?.receiptNumber,
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                items = items,
                discountPaise = discountPaise,
                paidPaise = paidPaise,
                paymentMethod = paymentMethod,
                layoutType = layoutType,
                notes = notes,
                dateEpochMs = dateEpochMs
            )
            _editingReceipt.value = null
            onSaved(saved)
        }
    }

    fun deleteReceipt(receiptId: String, successMsg: String) {
        viewModelScope.launch {
            repository.deleteReceipt(currentUserId, receiptId)
            emitToast(successMsg)
        }
    }

    // Transactions (Income, Expense, Transfer)
    fun saveManualTransaction(
        existing: TransactionEntity?,
        type: TransactionType,
        category: String,
        amountPaise: Long,
        dateEpochMs: Long,
        paymentMethod: PaymentMethod,
        toPaymentMethod: PaymentMethod? = null,
        description: String,
        successMsg: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val tx = TransactionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                type = type.name,
                category = category.trim().ifBlank { type.name },
                amountPaise = amountPaise.coerceAtLeast(1L),
                dateEpochMs = dateEpochMs,
                paymentMethod = paymentMethod.name,
                toPaymentMethod = toPaymentMethod?.name,
                description = description.trim(),
                customerId = existing?.customerId,
                customerName = existing?.customerName,
                receiptId = existing?.receiptId,
                udharId = existing?.udharId,
                isDemo = existing?.isDemo ?: false,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
            repository.saveManualTransaction(tx)
            emitToast(successMsg)
        }
    }

    fun deleteTransaction(txId: String, successMsg: String) {
        viewModelScope.launch {
            repository.deleteTransactionSafely(currentUserId, txId)
            emitToast(successMsg)
        }
    }

    // Udhar Khata
    fun saveUdharEntry(
        existing: UdharEntryEntity?,
        direction: UdharDirection,
        partyId: String?,
        partyName: String,
        partyPhone: String,
        totalAmountPaise: Long,
        dueDateEpochMs: Long?,
        description: String,
        successMsg: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val paid = existing?.paidAmountPaise ?: 0L
            val remaining = (totalAmountPaise - paid).coerceAtLeast(0L)
            val status = when {
                remaining == 0L -> UdharStatus.SETTLED.name
                paid > 0L -> UdharStatus.PARTIAL.name
                else -> UdharStatus.OPEN.name
            }
            val entry = UdharEntryEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                direction = direction.name,
                partyId = partyId,
                partyName = partyName.trim(),
                partyPhone = partyPhone.trim(),
                totalAmountPaise = totalAmountPaise.coerceAtLeast(1L),
                paidAmountPaise = paid,
                remainingPaise = remaining,
                dueDateEpochMs = dueDateEpochMs,
                receiptId = existing?.receiptId,
                description = description.trim(),
                status = status,
                isDemo = existing?.isDemo ?: false,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
            repository.saveUdharEntry(entry)
            emitToast(successMsg)
        }
    }

    fun recordUdharPayment(
        udharId: String,
        amountPaise: Long,
        paymentMethod: PaymentMethod,
        dateEpochMs: Long,
        note: String,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.recordUdharPayment(udharId, amountPaise, paymentMethod, dateEpochMs, note)
            emitToast(successMsg)
        }
    }

    fun deleteUdharEntry(udharId: String, successMsg: String) {
        viewModelScope.launch {
            repository.deleteUdharEntry(currentUserId, udharId)
            emitToast(successMsg)
        }
    }

    // Security PIN
    fun setPin(pin: String, successMsg: String) {
        viewModelScope.launch {
            repository.setPin(pin)
            emitToast(successMsg)
        }
    }

    fun disablePin(successMsg: String) {
        viewModelScope.launch {
            repository.disablePin()
            emitToast(successMsg)
        }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean = repository.verifyPin(pin, storedHash)

    // Cloud Sync
    fun syncWithCloud() {
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val res = repository.syncWithCloud(currentUserId)
            res.onSuccess { summary ->
                _syncStatus.value = CloudSyncStatus.Synced(
                    timestampMs = System.currentTimeMillis(),
                    uploadedCount = summary.uploadedCount,
                    downloadedCount = summary.downloadedCount
                )
            }.onFailure { err ->
                _syncStatus.value = CloudSyncStatus.Error(err.localizedMessage ?: "Cloud sync failed")
            }
        }
    }

    fun pullFromCloud(onComplete: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val res = repository.pullFromCloudOnly(currentUserId)
            res.onSuccess { count ->
                _syncStatus.value = CloudSyncStatus.Synced(System.currentTimeMillis(), 0, count)
            }.onFailure { err ->
                _syncStatus.value = CloudSyncStatus.Error(err.localizedMessage ?: "Cloud restore failed")
            }
            onComplete(res)
        }
    }

    // Local JSON Backup & Restore
    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun restoreFromJson(rawJson: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val res = repository.importBackupJson(rawJson)
            onResult(res)
        }
    }

    // Demo Data
    fun loadDemoData(successMsg: String) {
        viewModelScope.launch {
            repository.loadSampleDemoData()
            emitToast(successMsg)
        }
    }

    fun removeDemoData(successMsg: String) {
        viewModelScope.launch {
            repository.removeAllDemoData()
            emitToast(successMsg)
        }
    }
}
