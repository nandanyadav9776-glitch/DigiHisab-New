package com.example.data.repository

import com.example.data.local.AppSecurityPrefs
import com.example.data.local.DigiHisabDao
import com.example.data.local.PreferencesManager
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ReceiptEntity
import com.example.data.model.ReceiptLayout
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ServiceEntity
import com.example.data.model.ShopProfileEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UdharDirection
import com.example.data.model.UdharEntryEntity
import com.example.data.model.UdharPaymentEntity
import com.example.data.model.UdharStatus
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.SyncResultSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class DigiHisabRepository(
    private val dao: DigiHisabDao,
    private val syncRepository: FirestoreSyncRepository,
    private val prefsManager: PreferencesManager
) {
    val shopProfile: Flow<ShopProfileEntity> = dao.observeShopProfile().map { it ?: ShopProfileEntity() }
    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val services: Flow<List<ServiceEntity>> = dao.observeServices()
    val receipts: Flow<List<ReceiptEntity>> = dao.observeReceipts()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val udharEntries: Flow<List<UdharEntryEntity>> = dao.observeUdharEntries()
    val udharPayments: Flow<List<UdharPaymentEntity>> = dao.observeUdharPayments()
    val securityPrefs: Flow<AppSecurityPrefs> = prefsManager.prefsFlow

    suspend fun ensureDefaultProfile(): ShopProfileEntity {
        val existing = dao.getShopProfileOnce()
        if (existing != null) return existing
        val defaultProfile = ShopProfileEntity()
        dao.upsertShopProfile(defaultProfile)
        return defaultProfile
    }

    suspend fun saveShopProfile(profile: ShopProfileEntity) {
        val updated = profile.copy(updatedAtMs = System.currentTimeMillis())
        dao.upsertShopProfile(updated)
        prefsManager.setLanguageCode(updated.language)
    }

    suspend fun setLanguage(language: AppLanguage) {
        val current = ensureDefaultProfile()
        dao.upsertShopProfile(current.copy(language = language.code, updatedAtMs = System.currentTimeMillis()))
        prefsManager.setLanguageCode(language.code)
    }

    suspend fun saveCustomer(customer: CustomerEntity) {
        dao.upsertCustomer(customer.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteCustomer(userId: String, customerId: String) {
        dao.deleteCustomerById(customerId)
        syncRepository.deleteCloudDocument(userId, "customers", customerId)
    }

    suspend fun saveService(service: ServiceEntity) {
        dao.upsertService(service.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteService(userId: String, serviceId: String) {
        dao.deleteServiceById(serviceId)
        syncRepository.deleteCloudDocument(userId, "services", serviceId)
    }

    suspend fun saveReceipt(
        existingReceiptId: String?,
        existingReceiptNumber: String?,
        customerId: String?,
        customerName: String,
        customerPhone: String,
        items: List<ReceiptLineItem>,
        discountPaise: Long,
        paidPaise: Long,
        paymentMethod: PaymentMethod,
        layoutType: ReceiptLayout,
        notes: String,
        dateEpochMs: Long
    ): ReceiptEntity {
        val profile = ensureDefaultProfile()
        val subtotal = items.sumOf { it.lineTotalPaise }
        val safeDiscount = discountPaise.coerceIn(0L, subtotal)
        val grandTotal = (subtotal - safeDiscount).coerceAtLeast(0L)
        val safePaid = paidPaise.coerceIn(0L, grandTotal)
        val due = (grandTotal - safePaid).coerceAtLeast(0L)
        val status = when {
            due == 0L -> PaymentStatus.PAID
            safePaid > 0L -> PaymentStatus.PARTIAL
            else -> PaymentStatus.UNPAID
        }
        val effectiveMethod = if (safePaid > 0L) {
            if (paymentMethod == PaymentMethod.NONE) PaymentMethod.CASH else paymentMethod
        } else {
            PaymentMethod.NONE
        }

        val isNew = existingReceiptId == null
        val seq = profile.nextReceiptSeq.coerceAtLeast(1)
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val receiptNo = existingReceiptNumber ?: "DH-$year-${seq.toString().padStart(4, '0')}"
        val now = System.currentTimeMillis()
        val existing = existingReceiptId?.let { dao.getReceiptById(it) }

        val entity = ReceiptEntity(
            id = existingReceiptId ?: UUID.randomUUID().toString(),
            receiptNumber = receiptNo,
            dateEpochMs = dateEpochMs,
            customerId = customerId,
            customerName = customerName.trim().ifBlank { "Walk-in Customer" },
            customerPhone = customerPhone.trim(),
            itemsJson = ReceiptLineItem.listToJson(items),
            subtotalPaise = subtotal,
            discountPaise = safeDiscount,
            grandTotalPaise = grandTotal,
            paidPaise = safePaid,
            duePaise = due,
            paymentMethod = effectiveMethod.name,
            paymentStatus = status.name,
            layoutType = layoutType.name,
            notes = notes.trim(),
            isDemo = existing?.isDemo ?: false,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now
        )

        val nextProfile = if (isNew) {
            profile.copy(nextReceiptSeq = seq + 1, updatedAtMs = now)
        } else null

        dao.saveReceiptAtomically(
            receipt = entity,
            isNewReceipt = isNew,
            incrementSequenceProfile = nextProfile
        )
        return entity
    }

    suspend fun deleteReceipt(userId: String, receiptId: String) {
        val linkedTx = dao.getReceiptPaymentTransaction(receiptId)
        val linkedUdhar = dao.getUdharByReceiptId(receiptId)
        val linkedPayments = linkedUdhar?.let { dao.getPaymentsForUdhar(it.id) }.orEmpty()
        dao.deleteReceiptAtomically(receiptId)
        syncRepository.deleteCloudDocument(userId, "receipts", receiptId)
        if (linkedTx != null) syncRepository.deleteCloudDocument(userId, "transactions", linkedTx.id)
        if (linkedUdhar != null) {
            syncRepository.deleteCloudDocument(userId, "udharEntries", linkedUdhar.id)
            linkedPayments.forEach { p ->
                syncRepository.deleteCloudDocument(userId, "udharPayments", p.id)
                syncRepository.deleteCloudDocument(userId, "transactions", p.transactionId)
            }
        }
    }

    suspend fun saveManualTransaction(transaction: TransactionEntity) {
        dao.upsertTransaction(transaction.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteTransactionSafely(userId: String, txId: String) {
        dao.deleteTransactionSafely(txId)
        syncRepository.deleteCloudDocument(userId, "transactions", txId)
    }

    suspend fun saveUdharEntry(entry: UdharEntryEntity) {
        dao.upsertUdharEntry(entry.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun recordUdharPayment(
        udharId: String,
        amountPaise: Long,
        paymentMethod: PaymentMethod,
        dateEpochMs: Long,
        note: String
    ) {
        dao.recordUdharPaymentAtomically(udharId, amountPaise, paymentMethod, dateEpochMs, note)
    }

    suspend fun deleteUdharEntry(userId: String, udharId: String) {
        val payments = dao.getPaymentsForUdhar(udharId)
        dao.deleteUdharAtomically(udharId)
        syncRepository.deleteCloudDocument(userId, "udharEntries", udharId)
        payments.forEach { p ->
            syncRepository.deleteCloudDocument(userId, "udharPayments", p.id)
            syncRepository.deleteCloudDocument(userId, "transactions", p.transactionId)
        }
    }

    // Security PIN
    suspend fun setPin(pin: String) = prefsManager.setPin(pin)
    suspend fun disablePin() = prefsManager.disablePin()
    fun verifyPin(pin: String, storedHash: String) = prefsManager.verifyPin(pin, storedHash)

    // Cloud Sync (excludes demo records so demo data never pollutes cloud khata)
    suspend fun syncWithCloud(userId: String): Result<SyncResultSummary> {
        val profile = ensureDefaultProfile()
        val result = syncRepository.pushAndPullSync(
            userId = userId,
            localProfile = profile,
            localCustomers = dao.getCustomersOnce(),
            localServices = dao.getServicesOnce(),
            localReceipts = dao.getReceiptsOnce(),
            localTransactions = dao.getTransactionsOnce(),
            localUdharEntries = dao.getUdharEntriesOnce(),
            localUdharPayments = dao.getUdharPaymentsOnce()
        )
        result.onSuccess { summary ->
            val pulled = summary.pulledData
            dao.mergeBackupAtomically(
                profile = pulled.profile,
                customers = pulled.customers,
                services = pulled.services,
                receipts = pulled.receipts,
                transactions = pulled.transactions,
                udharEntries = pulled.udharEntries,
                udharPayments = pulled.udharPayments
            )
            prefsManager.updateLastSyncTime(System.currentTimeMillis())
        }
        return result
    }

    suspend fun pullFromCloudOnly(userId: String): Result<Int> {
        val res = syncRepository.pullFromCloud(userId)
        return res.map { pulled ->
            dao.mergeBackupAtomically(
                profile = pulled.profile,
                customers = pulled.customers,
                services = pulled.services,
                receipts = pulled.receipts,
                transactions = pulled.transactions,
                udharEntries = pulled.udharEntries,
                udharPayments = pulled.udharPayments
            )
            prefsManager.updateLastSyncTime(System.currentTimeMillis())
            pulled.customers.size + pulled.services.size + pulled.receipts.size +
                pulled.transactions.size + pulled.udharEntries.size + pulled.udharPayments.size
        }
    }

    // Offline JSON Backup & Restore with validation and duplicate-safe IDs
    suspend fun exportBackupJson(): String {
        val profile = ensureDefaultProfile()
        val customers = dao.getCustomersOnce().filter { !it.isDemo }
        val services = dao.getServicesOnce().filter { !it.isDemo }
        val receipts = dao.getReceiptsOnce().filter { !it.isDemo }
        val transactions = dao.getTransactionsOnce().filter { !it.isDemo }
        val udharEntries = dao.getUdharEntriesOnce().filter { !it.isDemo }
        val udharPayments = dao.getUdharPaymentsOnce().filter { !it.isDemo }

        return JSONObject().apply {
            put("app", "DigiHisab")
            put("schemaVersion", 1)
            put("exportedAtMs", System.currentTimeMillis())
            put("shopProfile", JSONObject().apply {
                put("shopName", profile.shopName)
                put("address", profile.address)
                put("phone", profile.phone)
                put("receiptHeader", profile.receiptHeader)
                put("receiptFooter", profile.receiptFooter)
                put("defaultReceiptLayout", profile.defaultReceiptLayout)
                put("language", profile.language)
                put("currencySymbol", profile.currencySymbol)
                put("nextReceiptSeq", profile.nextReceiptSeq)
            })
            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id); put("name", c.name); put("phone", c.phone)
                        put("address", c.address); put("notes", c.notes)
                        put("openingBalancePaise", c.openingBalancePaise)
                        put("createdAtMs", c.createdAtMs); put("updatedAtMs", c.updatedAtMs)
                    })
                }
            })
            put("services", JSONArray().apply {
                services.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("name", s.name); put("category", s.category)
                        put("defaultPricePaise", s.defaultPricePaise); put("unit", s.unit)
                        put("createdAtMs", s.createdAtMs); put("updatedAtMs", s.updatedAtMs)
                    })
                }
            })
            put("receipts", JSONArray().apply {
                receipts.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id); put("receiptNumber", r.receiptNumber)
                        put("dateEpochMs", r.dateEpochMs); put("customerId", r.customerId ?: "")
                        put("customerName", r.customerName); put("customerPhone", r.customerPhone)
                        put("itemsJson", r.itemsJson); put("subtotalPaise", r.subtotalPaise)
                        put("discountPaise", r.discountPaise); put("grandTotalPaise", r.grandTotalPaise)
                        put("paidPaise", r.paidPaise); put("duePaise", r.duePaise)
                        put("paymentMethod", r.paymentMethod); put("paymentStatus", r.paymentStatus)
                        put("layoutType", r.layoutType); put("notes", r.notes)
                        put("createdAtMs", r.createdAtMs); put("updatedAtMs", r.updatedAtMs)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("type", t.type); put("category", t.category)
                        put("amountPaise", t.amountPaise); put("dateEpochMs", t.dateEpochMs)
                        put("paymentMethod", t.paymentMethod)
                        put("toPaymentMethod", t.toPaymentMethod ?: "")
                        put("description", t.description)
                        put("customerId", t.customerId ?: "")
                        put("customerName", t.customerName ?: "")
                        put("receiptId", t.receiptId ?: "")
                        put("udharId", t.udharId ?: "")
                        put("createdAtMs", t.createdAtMs); put("updatedAtMs", t.updatedAtMs)
                    })
                }
            })
            put("udharEntries", JSONArray().apply {
                udharEntries.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id); put("direction", u.direction)
                        put("partyId", u.partyId ?: ""); put("partyName", u.partyName)
                        put("partyPhone", u.partyPhone); put("totalAmountPaise", u.totalAmountPaise)
                        put("paidAmountPaise", u.paidAmountPaise); put("remainingPaise", u.remainingPaise)
                        if (u.dueDateEpochMs != null) put("dueDateEpochMs", u.dueDateEpochMs)
                        put("receiptId", u.receiptId ?: ""); put("description", u.description)
                        put("status", u.status)
                        put("createdAtMs", u.createdAtMs); put("updatedAtMs", u.updatedAtMs)
                    })
                }
            })
            put("udharPayments", JSONArray().apply {
                udharPayments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("udharId", p.udharId); put("partyName", p.partyName)
                        put("amountPaise", p.amountPaise); put("paymentMethod", p.paymentMethod)
                        put("dateEpochMs", p.dateEpochMs); put("note", p.note)
                        put("transactionId", p.transactionId); put("createdAtMs", p.createdAtMs)
                    })
                }
            })
        }.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return try {
            val root = JSONObject(rawJson)
            if (root.optString("app") != "DigiHisab") {
                return Result.failure(IllegalArgumentException("Invalid backup file: not a DigiHisab backup."))
            }
            val profileObj = root.optJSONObject("shopProfile")
            val profile = profileObj?.let {
                ShopProfileEntity(
                    id = "default",
                    shopName = it.optString("shopName", "NANDAN DIGITAL SEVA KENDRA"),
                    address = it.optString("address", ""),
                    phone = it.optString("phone", ""),
                    receiptHeader = it.optString("receiptHeader", ""),
                    receiptFooter = it.optString("receiptFooter", ""),
                    defaultReceiptLayout = ReceiptLayout.fromRaw(it.optString("defaultReceiptLayout")).name,
                    language = AppLanguage.fromCode(it.optString("language")).code,
                    currencySymbol = it.optString("currencySymbol", "₹"),
                    nextReceiptSeq = it.optInt("nextReceiptSeq", 1).coerceAtLeast(1)
                )
            }

            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            val customers = (0 until customersArr.length()).map { i ->
                val o = customersArr.getJSONObject(i)
                CustomerEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone", ""),
                    address = o.optString("address", ""),
                    notes = o.optString("notes", ""),
                    openingBalancePaise = o.optLong("openingBalancePaise", 0L),
                    isDemo = false,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }.distinctBy { it.id }

            val servicesArr = root.optJSONArray("services") ?: JSONArray()
            val services = (0 until servicesArr.length()).map { i ->
                val o = servicesArr.getJSONObject(i)
                ServiceEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    category = o.optString("category", "General"),
                    defaultPricePaise = o.optLong("defaultPricePaise", 0L),
                    unit = o.optString("unit", "Per Service"),
                    isDemo = false,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }.distinctBy { it.id }

            val receiptsArr = root.optJSONArray("receipts") ?: JSONArray()
            val receipts = (0 until receiptsArr.length()).map { i ->
                val o = receiptsArr.getJSONObject(i)
                ReceiptEntity(
                    id = o.getString("id"),
                    receiptNumber = o.getString("receiptNumber"),
                    dateEpochMs = o.optLong("dateEpochMs", System.currentTimeMillis()),
                    customerId = o.optString("customerId").takeIf { it.isNotBlank() },
                    customerName = o.getString("customerName"),
                    customerPhone = o.optString("customerPhone", ""),
                    itemsJson = o.getString("itemsJson"),
                    subtotalPaise = o.getLong("subtotalPaise"),
                    discountPaise = o.optLong("discountPaise", 0L),
                    grandTotalPaise = o.getLong("grandTotalPaise"),
                    paidPaise = o.getLong("paidPaise"),
                    duePaise = o.getLong("duePaise"),
                    paymentMethod = PaymentMethod.fromRaw(o.optString("paymentMethod")).name,
                    paymentStatus = PaymentStatus.fromRaw(o.optString("paymentStatus")).name,
                    layoutType = ReceiptLayout.fromRaw(o.optString("layoutType")).name,
                    notes = o.optString("notes", ""),
                    isDemo = false,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }.distinctBy { it.id }

            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val txs = (0 until txArr.length()).map { i ->
                val o = txArr.getJSONObject(i)
                TransactionEntity(
                    id = o.getString("id"),
                    type = TransactionType.fromRaw(o.getString("type")).name,
                    category = o.getString("category"),
                    amountPaise = o.getLong("amountPaise"),
                    dateEpochMs = o.optLong("dateEpochMs", System.currentTimeMillis()),
                    paymentMethod = PaymentMethod.fromRaw(o.optString("paymentMethod")).name,
                    toPaymentMethod = o.optString("toPaymentMethod").takeIf { it.isNotBlank() },
                    description = o.optString("description", ""),
                    customerId = o.optString("customerId").takeIf { it.isNotBlank() },
                    customerName = o.optString("customerName").takeIf { it.isNotBlank() },
                    receiptId = o.optString("receiptId").takeIf { it.isNotBlank() },
                    udharId = o.optString("udharId").takeIf { it.isNotBlank() },
                    isDemo = false,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }.distinctBy { it.id }

            val udharArr = root.optJSONArray("udharEntries") ?: JSONArray()
            val udhars = (0 until udharArr.length()).map { i ->
                val o = udharArr.getJSONObject(i)
                UdharEntryEntity(
                    id = o.getString("id"),
                    direction = UdharDirection.fromRaw(o.getString("direction")).name,
                    partyId = o.optString("partyId").takeIf { it.isNotBlank() },
                    partyName = o.getString("partyName"),
                    partyPhone = o.optString("partyPhone", ""),
                    totalAmountPaise = o.getLong("totalAmountPaise"),
                    paidAmountPaise = o.optLong("paidAmountPaise", 0L),
                    remainingPaise = o.getLong("remainingPaise"),
                    dueDateEpochMs = if (o.has("dueDateEpochMs")) o.getLong("dueDateEpochMs") else null,
                    receiptId = o.optString("receiptId").takeIf { it.isNotBlank() },
                    description = o.optString("description", ""),
                    status = UdharStatus.fromRaw(o.optString("status")).name,
                    isDemo = false,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }.distinctBy { it.id }

            val paymentArr = root.optJSONArray("udharPayments") ?: JSONArray()
            val payments = (0 until paymentArr.length()).map { i ->
                val o = paymentArr.getJSONObject(i)
                UdharPaymentEntity(
                    id = o.getString("id"),
                    udharId = o.getString("udharId"),
                    partyName = o.getString("partyName"),
                    amountPaise = o.getLong("amountPaise"),
                    paymentMethod = PaymentMethod.fromRaw(o.optString("paymentMethod")).name,
                    dateEpochMs = o.optLong("dateEpochMs", System.currentTimeMillis()),
                    note = o.optString("note", ""),
                    transactionId = o.getString("transactionId"),
                    isDemo = false,
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                )
            }.distinctBy { it.id }

            dao.mergeBackupAtomically(profile, customers, services, receipts, txs, udhars, payments)
            val totalImported = customers.size + services.size + receipts.size + txs.size + udhars.size + payments.size
            Result.success(totalImported)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Optional clearly-labeled DEMO data
    suspend fun loadSampleDemoData() {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val customers = listOf(
            CustomerEntity("demo_c1", "राजेश कुमार वर्मा", "9876501122", "स्टेशन रोड, वार्ड 5", "नियमित CSC ग्राहक", 0L, isDemo = true, createdAtMs = now - 5 * dayMs, updatedAtMs = now),
            CustomerEntity("demo_c2", "सुनीता देवी", "9812345670", "आदर्श नगर", "बैंकिंग व आधार सेवा", 0L, isDemo = true, createdAtMs = now - 4 * dayMs, updatedAtMs = now),
            CustomerEntity("demo_c3", "अमित शर्मा", "9900112233", "मेन मार्केट", "", 0L, isDemo = true, createdAtMs = now - 2 * dayMs, updatedAtMs = now)
        )

        val services = listOf(
            ServiceEntity("demo_s1", "PAN Card New / Correction", "CSC & Govt", 25000L, "Per Form", isDemo = true),
            ServiceEntity("demo_s2", "Aadhaar Print & Lamination", "CSC & Govt", 5000L, "Per Card", isDemo = true),
            ServiceEntity("demo_s3", "Ayushman Bharat Card", "Health", 10000L, "Per Card", isDemo = true),
            ServiceEntity("demo_s4", "Passport Size Photo (8 Pcs)", "Print & Photo", 6000L, "Per Set", isDemo = true),
            ServiceEntity("demo_s5", "Color Photocopy / Print", "Print & Photo", 1000L, "Per Page", isDemo = true),
            ServiceEntity("demo_s6", "AEPS Cash Withdrawal Fee", "Banking", 2000L, "Per Txn", isDemo = true)
        )

        val r1Items = listOf(
            ReceiptLineItem("di_1", "demo_s1", "PAN Card New / Correction", 1, 25000L),
            ReceiptLineItem("di_2", "demo_s4", "Passport Size Photo (8 Pcs)", 1, 6000L)
        )
        val r2Items = listOf(
            ReceiptLineItem("di_3", "demo_s3", "Ayushman Bharat Card", 2, 10000L),
            ReceiptLineItem("di_4", "demo_s2", "Aadhaar Print & Lamination", 2, 5000L)
        )

        val receipts = listOf(
            ReceiptEntity(
                id = "demo_r1",
                receiptNumber = "DEMO-2026-0001",
                dateEpochMs = now,
                customerId = "demo_c1",
                customerName = "राजेश कुमार वर्मा",
                customerPhone = "9876501122",
                itemsJson = ReceiptLineItem.listToJson(r1Items),
                subtotalPaise = 31000L,
                discountPaise = 1000L,
                grandTotalPaise = 30000L,
                paidPaise = 30000L,
                duePaise = 0L,
                paymentMethod = PaymentMethod.UPI.name,
                paymentStatus = PaymentStatus.PAID.name,
                layoutType = ReceiptLayout.STANDARD.name,
                notes = "DEMO Sample Receipt",
                isDemo = true,
                createdAtMs = now,
                updatedAtMs = now
            ),
            ReceiptEntity(
                id = "demo_r2",
                receiptNumber = "DEMO-2026-0002",
                dateEpochMs = now - dayMs,
                customerId = "demo_c2",
                customerName = "सुनीता देवी",
                customerPhone = "9812345670",
                itemsJson = ReceiptLineItem.listToJson(r2Items),
                subtotalPaise = 30000L,
                discountPaise = 0L,
                grandTotalPaise = 30000L,
                paidPaise = 15000L,
                duePaise = 15000L,
                paymentMethod = PaymentMethod.CASH.name,
                paymentStatus = PaymentStatus.PARTIAL.name,
                layoutType = ReceiptLayout.DETAILED.name,
                notes = "DEMO Partial Receipt",
                isDemo = true,
                createdAtMs = now - dayMs,
                updatedAtMs = now - dayMs
            )
        )

        val txs = listOf(
            TransactionEntity(
                id = "demo_t1",
                type = TransactionType.RECEIPT_PAYMENT.name,
                category = "Receipt Payment",
                amountPaise = 30000L,
                dateEpochMs = now,
                paymentMethod = PaymentMethod.UPI.name,
                description = "DEMO Receipt DEMO-2026-0001",
                customerId = "demo_c1",
                customerName = "राजेश कुमार वर्मा",
                receiptId = "demo_r1",
                isDemo = true
            ),
            TransactionEntity(
                id = "demo_t2",
                type = TransactionType.RECEIPT_PAYMENT.name,
                category = "Receipt Payment",
                amountPaise = 15000L,
                dateEpochMs = now - dayMs,
                paymentMethod = PaymentMethod.CASH.name,
                description = "DEMO Receipt DEMO-2026-0002",
                customerId = "demo_c2",
                customerName = "सुनीता देवी",
                receiptId = "demo_r2",
                isDemo = true
            ),
            TransactionEntity(
                id = "demo_t3",
                type = TransactionType.INCOME.name,
                category = "CSC Commission",
                amountPaise = 125000L,
                dateEpochMs = now - 2 * dayMs,
                paymentMethod = PaymentMethod.BANK.name,
                description = "DEMO Monthly CSC Payout",
                isDemo = true
            ),
            TransactionEntity(
                id = "demo_t4",
                type = TransactionType.INCOME.name,
                category = "Photocopy & Print",
                amountPaise = 45000L,
                dateEpochMs = now,
                paymentMethod = PaymentMethod.CASH.name,
                description = "DEMO Morning counter collection",
                isDemo = true
            ),
            TransactionEntity(
                id = "demo_t5",
                type = TransactionType.EXPENSE.name,
                category = "Printer Ink & Paper",
                amountPaise = 38000L,
                dateEpochMs = now - dayMs,
                paymentMethod = PaymentMethod.UPI.name,
                description = "DEMO A4 Rim & Ink bottle",
                isDemo = true
            ),
            TransactionEntity(
                id = "demo_t6",
                type = TransactionType.EXPENSE.name,
                category = "Internet & Electricity",
                amountPaise = 22000L,
                dateEpochMs = now,
                paymentMethod = PaymentMethod.BANK.name,
                description = "DEMO Broadband recharge",
                isDemo = true
            )
        )

        val udhars = listOf(
            UdharEntryEntity(
                id = "demo_u1",
                direction = UdharDirection.RECEIVABLE.name,
                partyId = "demo_c2",
                partyName = "सुनीता देवी",
                partyPhone = "9812345670",
                totalAmountPaise = 15000L,
                paidAmountPaise = 0L,
                remainingPaise = 15000L,
                dueDateEpochMs = now + 3 * dayMs,
                receiptId = "demo_r2",
                description = "DEMO Due on DEMO-2026-0002",
                status = UdharStatus.OPEN.name,
                isDemo = true
            ),
            UdharEntryEntity(
                id = "demo_u2",
                direction = UdharDirection.RECEIVABLE.name,
                partyId = "demo_c3",
                partyName = "अमित शर्मा",
                partyPhone = "9900112233",
                totalAmountPaise = 50000L,
                paidAmountPaise = 20000L,
                remainingPaise = 30000L,
                dueDateEpochMs = now + 5 * dayMs,
                description = "DEMO Online Form & Print Udhar",
                status = UdharStatus.PARTIAL.name,
                isDemo = true
            ),
            UdharEntryEntity(
                id = "demo_u3",
                direction = UdharDirection.PAYABLE.name,
                partyName = "गुप्ता स्टेशनरी होलसेल",
                partyPhone = "9415001122",
                totalAmountPaise = 85000L,
                paidAmountPaise = 25000L,
                remainingPaise = 60000L,
                dueDateEpochMs = now + 7 * dayMs,
                description = "DEMO Lamination Pouch & Paper Stock",
                status = UdharStatus.PARTIAL.name,
                isDemo = true
            )
        )

        dao.seedDemoDataAtomically(customers, services, receipts, txs, udhars, emptyList())
    }

    suspend fun removeAllDemoData() {
        dao.clearDemoDataAtomically()
    }
}
