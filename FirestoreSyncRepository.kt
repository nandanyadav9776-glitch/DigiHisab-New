package com.example.data.remote

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class SyncSnapshotData(
    val profile: ShopProfileEntity?,
    val customers: List<CustomerEntity>,
    val services: List<ServiceEntity>,
    val receipts: List<ReceiptEntity>,
    val transactions: List<TransactionEntity>,
    val udharEntries: List<UdharEntryEntity>,
    val udharPayments: List<UdharPaymentEntity>
)

data class SyncResultSummary(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val pulledData: SyncSnapshotData
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Google Sign-In required before accessing cloud sync.")
        }
        return uid
    }

    private fun sanitizeId(id: String): String {
        val cleaned = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { UUID.randomUUID().toString() }
    }

    suspend fun pushAndPullSync(
        userId: String,
        localProfile: ShopProfileEntity?,
        localCustomers: List<CustomerEntity>,
        localServices: List<ServiceEntity>,
        localReceipts: List<ReceiptEntity>,
        localTransactions: List<TransactionEntity>,
        localUdharEntries: List<UdharEntryEntity>,
        localUdharPayments: List<UdharPaymentEntity>
    ): Result<SyncResultSummary> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user changed during sync." }
            val userDoc = db.collection("users").document(uid)

            var uploaded = 0

            // 1. Push Shop Profile (never sync demo flag; profile is always real)
            if (localProfile != null) {
                val profileRef = userDoc.collection("shopProfiles").document("default")
                val mutableFields = mapOf(
                    "shopName" to localProfile.shopName.take(120).ifBlank { "NANDAN DIGITAL SEVA KENDRA" },
                    "address" to localProfile.address.take(300),
                    "phone" to localProfile.phone.take(20),
                    "receiptHeader" to localProfile.receiptHeader.take(200),
                    "receiptFooter" to localProfile.receiptFooter.take(200),
                    "defaultReceiptLayout" to ReceiptLayout.fromRaw(localProfile.defaultReceiptLayout).name,
                    "language" to AppLanguage.fromCode(localProfile.language).code,
                    "currencySymbol" to localProfile.currencySymbol.take(5).ifBlank { "₹" },
                    "nextReceiptSeq" to localProfile.nextReceiptSeq.coerceAtLeast(1).toLong(),
                    "updatedAtMs" to localProfile.updatedAtMs.coerceAtLeast(0L)
                )
                upsertWithCreateOrUpdate(profileRef, uid, mutableFields)
                uploaded++
            }

            // 2. Push non-demo Customers
            localCustomers.filter { !it.isDemo }.forEach { c ->
                val ref = userDoc.collection("customers").document(sanitizeId(c.id))
                val fields = mapOf(
                    "name" to c.name.take(100).ifBlank { "Customer" },
                    "phone" to c.phone.take(20),
                    "address" to c.address.take(300),
                    "notes" to c.notes.take(300),
                    "openingBalancePaise" to c.openingBalancePaise,
                    "updatedAtMs" to c.updatedAtMs.coerceAtLeast(0L)
                )
                upsertWithCreateOrUpdate(ref, uid, fields)
                uploaded++
            }

            // 3. Push non-demo Services
            localServices.filter { !it.isDemo }.forEach { s ->
                val ref = userDoc.collection("services").document(sanitizeId(s.id))
                val fields = mapOf(
                    "name" to s.name.take(120).ifBlank { "Service" },
                    "category" to s.category.take(60).ifBlank { "General" },
                    "defaultPricePaise" to s.defaultPricePaise.coerceAtLeast(0L),
                    "unit" to s.unit.take(30),
                    "updatedAtMs" to s.updatedAtMs.coerceAtLeast(0L)
                )
                upsertWithCreateOrUpdate(ref, uid, fields)
                uploaded++
            }

            // 4. Push non-demo Receipts
            localReceipts.filter { !it.isDemo }.forEach { r ->
                val items = r.parsedItems().take(50).ifEmpty {
                    listOf(ReceiptLineItem(serviceName = "Service", quantity = 1, ratePaise = r.grandTotalPaise))
                }
                val ref = userDoc.collection("receipts").document(sanitizeId(r.id))
                val fields = mapOf<String, Any?>(
                    "receiptNumber" to r.receiptNumber.take(40).ifBlank { "DH-1" },
                    "dateEpochMs" to r.dateEpochMs.coerceAtLeast(0L),
                    "customerId" to r.customerId?.take(128),
                    "customerName" to r.customerName.take(100).ifBlank { "Walk-in" },
                    "customerPhone" to r.customerPhone.take(20),
                    "items" to items.map { it.toFirestoreMap() },
                    "subtotalPaise" to r.subtotalPaise.coerceAtLeast(0L),
                    "discountPaise" to r.discountPaise.coerceAtLeast(0L),
                    "grandTotalPaise" to r.grandTotalPaise.coerceAtLeast(0L),
                    "paidPaise" to r.paidPaise.coerceAtLeast(0L),
                    "duePaise" to r.duePaise.coerceAtLeast(0L),
                    "paymentMethod" to PaymentMethod.fromRaw(r.paymentMethod).name,
                    "paymentStatus" to PaymentStatus.fromRaw(r.paymentStatus).name,
                    "layoutType" to ReceiptLayout.fromRaw(r.layoutType).name,
                    "notes" to r.notes.take(500),
                    "updatedAtMs" to r.updatedAtMs.coerceAtLeast(0L)
                )
                upsertWithCreateOrUpdate(ref, uid, fields)
                uploaded++
            }

            // 5. Push non-demo Transactions
            localTransactions.filter { !it.isDemo && it.amountPaise > 0L }.forEach { t ->
                val ref = userDoc.collection("transactions").document(sanitizeId(t.id))
                val fields = mapOf<String, Any?>(
                    "type" to TransactionType.fromRaw(t.type).name,
                    "category" to t.category.take(80).ifBlank { "General" },
                    "amountPaise" to t.amountPaise,
                    "dateEpochMs" to t.dateEpochMs.coerceAtLeast(0L),
                    "paymentMethod" to PaymentMethod.fromRaw(t.paymentMethod).let {
                        if (it == PaymentMethod.NONE) PaymentMethod.CASH.name else it.name
                    },
                    "toPaymentMethod" to t.toPaymentMethod?.let { PaymentMethod.fromRaw(it).name }
                        ?.takeIf { it != PaymentMethod.NONE.name },
                    "description" to t.description.take(300),
                    "customerId" to t.customerId?.take(128),
                    "customerName" to t.customerName?.take(100),
                    "receiptId" to t.receiptId?.take(128),
                    "udharId" to t.udharId?.take(128),
                    "updatedAtMs" to t.updatedAtMs.coerceAtLeast(0L)
                )
                upsertWithCreateOrUpdate(ref, uid, fields)
                uploaded++
            }

            // 6. Push non-demo Udhar Entries
            localUdharEntries.filter { !it.isDemo && it.totalAmountPaise > 0L }.forEach { u ->
                val ref = userDoc.collection("udharEntries").document(sanitizeId(u.id))
                val fields = mapOf<String, Any?>(
                    "direction" to UdharDirection.fromRaw(u.direction).name,
                    "partyId" to u.partyId?.take(128),
                    "partyName" to u.partyName.take(100).ifBlank { "Party" },
                    "partyPhone" to u.partyPhone.take(20),
                    "totalAmountPaise" to u.totalAmountPaise,
                    "paidAmountPaise" to u.paidAmountPaise.coerceAtLeast(0L),
                    "remainingPaise" to u.remainingPaise.coerceAtLeast(0L),
                    "dueDateEpochMs" to u.dueDateEpochMs?.coerceAtLeast(0L),
                    "receiptId" to u.receiptId?.take(128),
                    "description" to u.description.take(300),
                    "status" to UdharStatus.fromRaw(u.status).name,
                    "updatedAtMs" to u.updatedAtMs.coerceAtLeast(0L)
                )
                upsertWithCreateOrUpdate(ref, uid, fields)
                uploaded++
            }

            // 7. Push non-demo Udhar Payments
            localUdharPayments.filter { !it.isDemo && it.amountPaise > 0L }.forEach { p ->
                val ref = userDoc.collection("udharPayments").document(sanitizeId(p.id))
                val fields = mapOf<String, Any?>(
                    "udharId" to sanitizeId(p.udharId),
                    "partyName" to p.partyName.take(100).ifBlank { "Party" },
                    "amountPaise" to p.amountPaise,
                    "paymentMethod" to PaymentMethod.fromRaw(p.paymentMethod).let {
                        if (it == PaymentMethod.NONE) PaymentMethod.CASH.name else it.name
                    },
                    "dateEpochMs" to p.dateEpochMs.coerceAtLeast(0L),
                    "note" to p.note.take(300),
                    "transactionId" to sanitizeId(p.transactionId)
                )
                upsertWithCreateOrUpdate(ref, uid, fields)
                uploaded++
            }

            // Pull latest cloud snapshot back
            val pulled = pullAllInternal(uid)
            val downloaded = (if (pulled.profile != null) 1 else 0) +
                pulled.customers.size + pulled.services.size + pulled.receipts.size +
                pulled.transactions.size + pulled.udharEntries.size + pulled.udharPayments.size

            Result.success(
                SyncResultSummary(
                    uploadedCount = uploaded,
                    downloadedCount = downloaded,
                    pulledData = pulled
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun pullFromCloud(userId: String): Result<SyncSnapshotData> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user changed during cloud pull." }
            Result.success(pullAllInternal(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, basePath)
            Result.failure(e)
        }
    }

    private suspend fun pullAllInternal(uid: String): SyncSnapshotData {
        val userDoc = db.collection("users").document(uid)

        val profileDoc = userDoc.collection("shopProfiles").document("default").get().await()
        val profile = if (profileDoc.exists()) parseShopProfile(profileDoc) else null

        val customersSnap = userDoc.collection("customers").get().await()
        val customers = customersSnap.documents.mapNotNull { parseCustomer(it) }

        val servicesSnap = userDoc.collection("services").get().await()
        val services = servicesSnap.documents.mapNotNull { parseService(it) }

        val receiptsSnap = userDoc.collection("receipts").get().await()
        val receipts = receiptsSnap.documents.mapNotNull { parseReceipt(it) }

        val txSnap = userDoc.collection("transactions").get().await()
        val transactions = txSnap.documents.mapNotNull { parseTransaction(it) }

        val udharSnap = userDoc.collection("udharEntries").get().await()
        val udharEntries = udharSnap.documents.mapNotNull { parseUdharEntry(it) }

        val paymentSnap = userDoc.collection("udharPayments").get().await()
        val udharPayments = paymentSnap.documents.mapNotNull { parseUdharPayment(it) }

        return SyncSnapshotData(
            profile = profile,
            customers = customers,
            services = services,
            receipts = receipts,
            transactions = transactions,
            udharEntries = udharEntries,
            udharPayments = udharPayments
        )
    }

    private suspend fun upsertWithCreateOrUpdate(
        ref: DocumentReference,
        uid: String,
        mutableFields: Map<String, Any?>
    ) {
        val cleanMutable = mutableFields.filterValues { it != null }
            .mapValues { (_, v) -> v!! }
        val existing = ref.get().await()
        if (existing.exists()) {
            val updatePayload = cleanMutable.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updatePayload).await()
        } else {
            val createPayload = cleanMutable.toMutableMap().apply {
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(createPayload).await()
        }
    }

    private fun parseShopProfile(doc: DocumentSnapshot): ShopProfileEntity? {
        val data = doc.data ?: return null
        val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return ShopProfileEntity(
            id = "default",
            shopName = (data["shopName"] as? String) ?: "NANDAN DIGITAL SEVA KENDRA",
            address = (data["address"] as? String) ?: "",
            phone = (data["phone"] as? String) ?: "",
            receiptHeader = (data["receiptHeader"] as? String) ?: "",
            receiptFooter = (data["receiptFooter"] as? String) ?: "",
            defaultReceiptLayout = ReceiptLayout.fromRaw(data["defaultReceiptLayout"] as? String).name,
            language = AppLanguage.fromCode(data["language"] as? String).code,
            currencySymbol = (data["currencySymbol"] as? String) ?: "₹",
            nextReceiptSeq = ((data["nextReceiptSeq"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: ts
        )
    }

    private fun parseCustomer(doc: DocumentSnapshot): CustomerEntity? {
        val data = doc.data ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return CustomerEntity(
            id = doc.id,
            name = (data["name"] as? String) ?: return null,
            phone = (data["phone"] as? String) ?: "",
            address = (data["address"] as? String) ?: "",
            notes = (data["notes"] as? String) ?: "",
            openingBalancePaise = (data["openingBalancePaise"] as? Number)?.toLong() ?: 0L,
            isDemo = false,
            createdAtMs = created,
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: created
        )
    }

    private fun parseService(doc: DocumentSnapshot): ServiceEntity? {
        val data = doc.data ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return ServiceEntity(
            id = doc.id,
            name = (data["name"] as? String) ?: return null,
            category = (data["category"] as? String) ?: "General",
            defaultPricePaise = (data["defaultPricePaise"] as? Number)?.toLong() ?: 0L,
            unit = (data["unit"] as? String) ?: "Per Service",
            isDemo = false,
            createdAtMs = created,
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: created
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseReceipt(doc: DocumentSnapshot): ReceiptEntity? {
        val data = doc.data ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        val rawItems = (data["items"] as? List<*>)?.mapNotNull { entry ->
            val map = entry as? Map<String, Any?> ?: return@mapNotNull null
            ReceiptLineItem(
                serviceName = (map["serviceName"] as? String) ?: "Service",
                quantity = ((map["qty"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                ratePaise = ((map["ratePaise"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
            )
        }.orEmpty()
        return ReceiptEntity(
            id = doc.id,
            receiptNumber = (data["receiptNumber"] as? String) ?: doc.id,
            dateEpochMs = (data["dateEpochMs"] as? Number)?.toLong() ?: created,
            customerId = data["customerId"] as? String,
            customerName = (data["customerName"] as? String) ?: "Customer",
            customerPhone = (data["customerPhone"] as? String) ?: "",
            itemsJson = ReceiptLineItem.listToJson(rawItems),
            subtotalPaise = (data["subtotalPaise"] as? Number)?.toLong() ?: 0L,
            discountPaise = (data["discountPaise"] as? Number)?.toLong() ?: 0L,
            grandTotalPaise = (data["grandTotalPaise"] as? Number)?.toLong() ?: 0L,
            paidPaise = (data["paidPaise"] as? Number)?.toLong() ?: 0L,
            duePaise = (data["duePaise"] as? Number)?.toLong() ?: 0L,
            paymentMethod = PaymentMethod.fromRaw(data["paymentMethod"] as? String).name,
            paymentStatus = PaymentStatus.fromRaw(data["paymentStatus"] as? String).name,
            layoutType = ReceiptLayout.fromRaw(data["layoutType"] as? String).name,
            notes = (data["notes"] as? String) ?: "",
            isDemo = false,
            createdAtMs = created,
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: created
        )
    }

    private fun parseTransaction(doc: DocumentSnapshot): TransactionEntity? {
        val data = doc.data ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return TransactionEntity(
            id = doc.id,
            type = TransactionType.fromRaw(data["type"] as? String).name,
            category = (data["category"] as? String) ?: "General",
            amountPaise = (data["amountPaise"] as? Number)?.toLong() ?: 0L,
            dateEpochMs = (data["dateEpochMs"] as? Number)?.toLong() ?: created,
            paymentMethod = PaymentMethod.fromRaw(data["paymentMethod"] as? String).name,
            toPaymentMethod = (data["toPaymentMethod"] as? String)?.let { PaymentMethod.fromRaw(it).name },
            description = (data["description"] as? String) ?: "",
            customerId = data["customerId"] as? String,
            customerName = data["customerName"] as? String,
            receiptId = data["receiptId"] as? String,
            udharId = data["udharId"] as? String,
            isDemo = false,
            createdAtMs = created,
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: created
        )
    }

    private fun parseUdharEntry(doc: DocumentSnapshot): UdharEntryEntity? {
        val data = doc.data ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return UdharEntryEntity(
            id = doc.id,
            direction = UdharDirection.fromRaw(data["direction"] as? String).name,
            partyId = data["partyId"] as? String,
            partyName = (data["partyName"] as? String) ?: "Party",
            partyPhone = (data["partyPhone"] as? String) ?: "",
            totalAmountPaise = (data["totalAmountPaise"] as? Number)?.toLong() ?: 0L,
            paidAmountPaise = (data["paidAmountPaise"] as? Number)?.toLong() ?: 0L,
            remainingPaise = (data["remainingPaise"] as? Number)?.toLong() ?: 0L,
            dueDateEpochMs = (data["dueDateEpochMs"] as? Number)?.toLong(),
            receiptId = data["receiptId"] as? String,
            description = (data["description"] as? String) ?: "",
            status = UdharStatus.fromRaw(data["status"] as? String).name,
            isDemo = false,
            createdAtMs = created,
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: created
        )
    }

    private fun parseUdharPayment(doc: DocumentSnapshot): UdharPaymentEntity? {
        val data = doc.data ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return UdharPaymentEntity(
            id = doc.id,
            udharId = (data["udharId"] as? String) ?: return null,
            partyName = (data["partyName"] as? String) ?: "Party",
            amountPaise = (data["amountPaise"] as? Number)?.toLong() ?: 0L,
            paymentMethod = PaymentMethod.fromRaw(data["paymentMethod"] as? String).name,
            dateEpochMs = (data["dateEpochMs"] as? Number)?.toLong() ?: created,
            note = (data["note"] as? String) ?: "",
            transactionId = (data["transactionId"] as? String) ?: UUID.randomUUID().toString(),
            isDemo = false,
            createdAtMs = created
        )
    }

    suspend fun deleteCloudDocument(userId: String, collectionName: String, docId: String): Result<Unit> {
        val path = "users/$userId/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection(collectionName).document(sanitizeId(docId))
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
