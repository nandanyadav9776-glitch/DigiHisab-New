package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ReceiptEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.ShopProfileEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UdharDirection
import com.example.data.model.UdharEntryEntity
import com.example.data.model.UdharPaymentEntity
import com.example.data.model.UdharStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface DigiHisabDao {

    // Reactive Streams
    @Query("SELECT * FROM shop_profile WHERE id = 'default' LIMIT 1")
    fun observeShopProfile(): Flow<ShopProfileEntity?>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM services ORDER BY category COLLATE NOCASE ASC, name COLLATE NOCASE ASC")
    fun observeServices(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM receipts ORDER BY dateEpochMs DESC, createdAtMs DESC")
    fun observeReceipts(): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateEpochMs DESC, createdAtMs DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM udhar_entries ORDER BY CASE WHEN status = 'SETTLED' THEN 1 ELSE 0 END ASC, updatedAtMs DESC")
    fun observeUdharEntries(): Flow<List<UdharEntryEntity>>

    @Query("SELECT * FROM udhar_payments ORDER BY dateEpochMs DESC, createdAtMs DESC")
    fun observeUdharPayments(): Flow<List<UdharPaymentEntity>>

    // One-shot getters for Backup & Cloud Sync
    @Query("SELECT * FROM shop_profile WHERE id = 'default' LIMIT 1")
    suspend fun getShopProfileOnce(): ShopProfileEntity?

    @Query("SELECT * FROM customers")
    suspend fun getCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM services")
    suspend fun getServicesOnce(): List<ServiceEntity>

    @Query("SELECT * FROM receipts")
    suspend fun getReceiptsOnce(): List<ReceiptEntity>

    @Query("SELECT * FROM receipts WHERE id = :id LIMIT 1")
    suspend fun getReceiptById(id: String): ReceiptEntity?

    @Query("SELECT * FROM transactions")
    suspend fun getTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM udhar_entries")
    suspend fun getUdharEntriesOnce(): List<UdharEntryEntity>

    @Query("SELECT * FROM udhar_entries WHERE receiptId = :receiptId LIMIT 1")
    suspend fun getUdharByReceiptId(receiptId: String): UdharEntryEntity?

    @Query("SELECT * FROM udhar_entries WHERE id = :id LIMIT 1")
    suspend fun getUdharById(id: String): UdharEntryEntity?

    @Query("SELECT * FROM udhar_payments")
    suspend fun getUdharPaymentsOnce(): List<UdharPaymentEntity>

    @Query("SELECT * FROM udhar_payments WHERE udharId = :udharId")
    suspend fun getPaymentsForUdhar(udharId: String): List<UdharPaymentEntity>

    @Query("SELECT * FROM transactions WHERE receiptId = :receiptId AND type = 'RECEIPT_PAYMENT' LIMIT 1")
    suspend fun getReceiptPaymentTransaction(receiptId: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): TransactionEntity?

    // Basic Upserts & Deletes
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopProfile(profile: ShopProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertService(service: ServiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServices(services: List<ServiceEntity>)

    @Query("DELETE FROM services WHERE id = :id")
    suspend fun deleteServiceById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceipt(receipt: ReceiptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceipts(receipts: List<ReceiptEntity>)

    @Query("DELETE FROM receipts WHERE id = :id")
    suspend fun deleteReceiptRow(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionRow(id: String)

    @Query("DELETE FROM transactions WHERE udharId = :udharId")
    suspend fun deleteTransactionsByUdharId(udharId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUdharEntry(entry: UdharEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUdharEntries(entries: List<UdharEntryEntity>)

    @Query("DELETE FROM udhar_entries WHERE id = :id")
    suspend fun deleteUdharEntryRow(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUdharPayment(payment: UdharPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUdharPayments(payments: List<UdharPaymentEntity>)

    @Query("DELETE FROM udhar_payments WHERE udharId = :udharId")
    suspend fun deleteUdharPaymentsByUdharId(udharId: String)

    @Query("DELETE FROM udhar_payments WHERE transactionId = :txId")
    suspend fun deleteUdharPaymentByTransactionId(txId: String)

    // Atomic Accounting Operations

    @Transaction
    suspend fun saveReceiptAtomically(
        receipt: ReceiptEntity,
        isNewReceipt: Boolean,
        incrementSequenceProfile: ShopProfileEntity?
    ) {
        if (incrementSequenceProfile != null) {
            upsertShopProfile(incrementSequenceProfile)
        }
        upsertReceipt(receipt)

        val now = System.currentTimeMillis()
        val existingTx = getReceiptPaymentTransaction(receipt.id)

        // 1. Sync initial receipt payment transaction (ONLY for paidPaise > 0)
        if (receipt.paidPaise > 0L && receipt.paymentMethod != PaymentMethod.NONE.name) {
            val tx = TransactionEntity(
                id = existingTx?.id ?: UUID.randomUUID().toString(),
                type = TransactionType.RECEIPT_PAYMENT.name,
                category = "Receipt Payment",
                amountPaise = receipt.paidPaise,
                dateEpochMs = receipt.dateEpochMs,
                paymentMethod = receipt.paymentMethod,
                description = "Receipt ${receipt.receiptNumber} (${receipt.customerName})",
                customerId = receipt.customerId,
                customerName = receipt.customerName,
                receiptId = receipt.id,
                isDemo = receipt.isDemo,
                createdAtMs = existingTx?.createdAtMs ?: now,
                updatedAtMs = now
            )
            upsertTransaction(tx)
        } else if (existingTx != null) {
            deleteTransactionRow(existingTx.id)
        }

        // 2. Sync Udhar receivable entry for unpaid/partial receipts
        val existingUdhar = getUdharByReceiptId(receipt.id)
        if (receipt.duePaise > 0L) {
            val alreadyCollectedLater = existingUdhar?.paidAmountPaise ?: 0L
            val newRemaining = (receipt.duePaise - alreadyCollectedLater).coerceAtLeast(0L)
            val status = when {
                newRemaining == 0L -> UdharStatus.SETTLED.name
                alreadyCollectedLater > 0L -> UdharStatus.PARTIAL.name
                else -> UdharStatus.OPEN.name
            }
            val udhar = UdharEntryEntity(
                id = existingUdhar?.id ?: UUID.randomUUID().toString(),
                direction = UdharDirection.RECEIVABLE.name,
                partyId = receipt.customerId,
                partyName = receipt.customerName,
                partyPhone = receipt.customerPhone,
                totalAmountPaise = receipt.duePaise,
                paidAmountPaise = alreadyCollectedLater,
                remainingPaise = newRemaining,
                dueDateEpochMs = existingUdhar?.dueDateEpochMs,
                receiptId = receipt.id,
                description = "Due on Receipt ${receipt.receiptNumber}",
                status = status,
                isDemo = receipt.isDemo,
                createdAtMs = existingUdhar?.createdAtMs ?: now,
                updatedAtMs = now
            )
            upsertUdharEntry(udhar)
        } else if (existingUdhar != null) {
            // Receipt became fully paid -> cleanly remove receipt-linked Udhar if no post-payments exist
            deleteUdharPaymentsByUdharId(existingUdhar.id)
            deleteTransactionsByUdharId(existingUdhar.id)
            deleteUdharEntryRow(existingUdhar.id)
        }
    }

    @Transaction
    suspend fun deleteReceiptAtomically(receiptId: String) {
        val existingTx = getReceiptPaymentTransaction(receiptId)
        if (existingTx != null) {
            deleteTransactionRow(existingTx.id)
        }
        val existingUdhar = getUdharByReceiptId(receiptId)
        if (existingUdhar != null) {
            deleteUdharPaymentsByUdharId(existingUdhar.id)
            deleteTransactionsByUdharId(existingUdhar.id)
            deleteUdharEntryRow(existingUdhar.id)
        }
        deleteReceiptRow(receiptId)
    }

    @Transaction
    suspend fun recordUdharPaymentAtomically(
        udharId: String,
        amountPaise: Long,
        paymentMethod: PaymentMethod,
        dateEpochMs: Long,
        note: String
    ) {
        val entry = getUdharById(udharId) ?: return
        val safePay = amountPaise.coerceAtMost(entry.remainingPaise).coerceAtLeast(0L)
        if (safePay <= 0L) return

        val now = System.currentTimeMillis()
        val newPaid = entry.paidAmountPaise + safePay
        val newRemaining = (entry.totalAmountPaise - newPaid).coerceAtLeast(0L)
        val newStatus = when {
            newRemaining == 0L -> UdharStatus.SETTLED.name
            newPaid > 0L -> UdharStatus.PARTIAL.name
            else -> UdharStatus.OPEN.name
        }

        val txId = UUID.randomUUID().toString()
        val txType = if (entry.direction == UdharDirection.RECEIVABLE.name) {
            TransactionType.CUSTOMER_PAYMENT.name
        } else {
            TransactionType.SUPPLIER_PAYMENT.name
        }
        val txCategory = if (entry.direction == UdharDirection.RECEIVABLE.name) {
            "Udhar Recovery"
        } else {
            "Payable Settlement"
        }

        val tx = TransactionEntity(
            id = txId,
            type = txType,
            category = txCategory,
            amountPaise = safePay,
            dateEpochMs = dateEpochMs,
            paymentMethod = paymentMethod.name,
            description = note.ifBlank { "${entry.partyName} - Udhar payment" },
            customerId = entry.partyId,
            customerName = entry.partyName,
            receiptId = entry.receiptId,
            udharId = entry.id,
            isDemo = entry.isDemo,
            createdAtMs = now,
            updatedAtMs = now
        )
        upsertTransaction(tx)

        val payment = UdharPaymentEntity(
            id = UUID.randomUUID().toString(),
            udharId = entry.id,
            partyName = entry.partyName,
            amountPaise = safePay,
            paymentMethod = paymentMethod.name,
            dateEpochMs = dateEpochMs,
            note = note,
            transactionId = txId,
            isDemo = entry.isDemo,
            createdAtMs = now
        )
        upsertUdharPayment(payment)

        upsertUdharEntry(
            entry.copy(
                paidAmountPaise = newPaid,
                remainingPaise = newRemaining,
                status = newStatus,
                updatedAtMs = now
            )
        )

        // If this udhar was linked to a receipt, keep receipt paid/due synced accurately
        val receiptId = entry.receiptId
        if (receiptId != null) {
            val receipt = getReceiptById(receiptId)
            if (receipt != null) {
                val updatedPaid = (receipt.paidPaise + safePay).coerceAtMost(receipt.grandTotalPaise)
                val updatedDue = (receipt.grandTotalPaise - updatedPaid).coerceAtLeast(0L)
                val updatedStatus = when {
                    updatedDue == 0L -> PaymentStatus.PAID.name
                    updatedPaid > 0L -> PaymentStatus.PARTIAL.name
                    else -> PaymentStatus.UNPAID.name
                }
                upsertReceipt(
                    receipt.copy(
                        paidPaise = updatedPaid,
                        duePaise = updatedDue,
                        paymentStatus = updatedStatus,
                        updatedAtMs = now
                    )
                )
            }
        }
    }

    @Transaction
    suspend fun deleteUdharAtomically(udharId: String) {
        deleteUdharPaymentsByUdharId(udharId)
        deleteTransactionsByUdharId(udharId)
        deleteUdharEntryRow(udharId)
    }

    @Transaction
    suspend fun deleteTransactionSafely(txId: String) {
        val tx = getTransactionById(txId) ?: return
        val type = TransactionType.fromRaw(tx.type)
        val now = System.currentTimeMillis()

        // Reverse impact on receipt if this was a receipt payment
        if (type == TransactionType.RECEIPT_PAYMENT && tx.receiptId != null) {
            val receipt = getReceiptById(tx.receiptId)
            if (receipt != null) {
                val updatedPaid = (receipt.paidPaise - tx.amountPaise).coerceAtLeast(0L)
                val updatedDue = (receipt.grandTotalPaise - updatedPaid).coerceAtLeast(0L)
                val status = when {
                    updatedDue == 0L -> PaymentStatus.PAID.name
                    updatedPaid > 0L -> PaymentStatus.PARTIAL.name
                    else -> PaymentStatus.UNPAID.name
                }
                upsertReceipt(
                    receipt.copy(
                        paidPaise = updatedPaid,
                        duePaise = updatedDue,
                        paymentStatus = status,
                        updatedAtMs = now
                    )
                )
            }
        }

        // Reverse impact on udhar if this was an udhar settlement payment
        if ((type == TransactionType.CUSTOMER_PAYMENT || type == TransactionType.SUPPLIER_PAYMENT) && tx.udharId != null) {
            deleteUdharPaymentByTransactionId(tx.id)
            val entry = getUdharById(tx.udharId)
            if (entry != null) {
                val newPaid = (entry.paidAmountPaise - tx.amountPaise).coerceAtLeast(0L)
                val newRemaining = (entry.totalAmountPaise - newPaid).coerceAtLeast(0L)
                val status = when {
                    newRemaining == 0L -> UdharStatus.SETTLED.name
                    newPaid > 0L -> UdharStatus.PARTIAL.name
                    else -> UdharStatus.OPEN.name
                }
                upsertUdharEntry(
                    entry.copy(
                        paidAmountPaise = newPaid,
                        remainingPaise = newRemaining,
                        status = status,
                        updatedAtMs = now
                    )
                )
            }
        }

        deleteTransactionRow(txId)
    }

    @Query("DELETE FROM customers WHERE isDemo = 1")
    suspend fun deleteDemoCustomers()

    @Query("DELETE FROM services WHERE isDemo = 1")
    suspend fun deleteDemoServices()

    @Query("DELETE FROM receipts WHERE isDemo = 1")
    suspend fun deleteDemoReceipts()

    @Query("DELETE FROM transactions WHERE isDemo = 1")
    suspend fun deleteDemoTransactions()

    @Query("DELETE FROM udhar_entries WHERE isDemo = 1")
    suspend fun deleteDemoUdharEntries()

    @Query("DELETE FROM udhar_payments WHERE isDemo = 1")
    suspend fun deleteDemoUdharPayments()

    @Transaction
    suspend fun clearDemoDataAtomically() {
        deleteDemoUdharPayments()
        deleteDemoUdharEntries()
        deleteDemoTransactions()
        deleteDemoReceipts()
        deleteDemoServices()
        deleteDemoCustomers()
    }

    @Transaction
    suspend fun seedDemoDataAtomically(
        customers: List<CustomerEntity>,
        services: List<ServiceEntity>,
        receipts: List<ReceiptEntity>,
        transactions: List<TransactionEntity>,
        udharEntries: List<UdharEntryEntity>,
        udharPayments: List<UdharPaymentEntity>
    ) {
        clearDemoDataAtomically()
        upsertCustomers(customers)
        upsertServices(services)
        upsertReceipts(receipts)
        upsertTransactions(transactions)
        upsertUdharEntries(udharEntries)
        upsertUdharPayments(udharPayments)
    }

    @Transaction
    suspend fun mergeBackupAtomically(
        profile: ShopProfileEntity?,
        customers: List<CustomerEntity>,
        services: List<ServiceEntity>,
        receipts: List<ReceiptEntity>,
        transactions: List<TransactionEntity>,
        udharEntries: List<UdharEntryEntity>,
        udharPayments: List<UdharPaymentEntity>
    ) {
        if (profile != null) upsertShopProfile(profile)
        upsertCustomers(customers)
        upsertServices(services)
        upsertReceipts(receipts)
        upsertTransactions(transactions)
        upsertUdharEntries(udharEntries)
        upsertUdharPayments(udharPayments)
    }
}
