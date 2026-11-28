package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Entity(tableName = "shop_profile")
data class ShopProfileEntity(
    @PrimaryKey val id: String = "default",
    val shopName: String = "NANDAN DIGITAL SEVA KENDRA",
    val address: String = "Main Market Road, Near Bus Stand",
    val phone: String = "9876543210",
    val logoUri: String? = null,
    val receiptHeader: String = "Digital Seva, CSC & Online Services",
    val receiptFooter: String = "Thank you for visiting! Please keep this receipt.",
    val defaultReceiptLayout: String = ReceiptLayout.STANDARD.name,
    val language: String = AppLanguage.HI.code,
    val currencySymbol: String = "₹",
    val nextReceiptSeq: Int = 1,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val openingBalancePaise: Long = 0L,
    val isDemo: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String = "General",
    val defaultPricePaise: Long = 0L,
    val unit: String = "Per Service",
    val isDemo: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ReceiptLineItem(
    val id: String = UUID.randomUUID().toString(),
    val serviceId: String? = null,
    val serviceName: String,
    val quantity: Int = 1,
    val ratePaise: Long = 0L
) {
    val lineTotalPaise: Long get() = quantity.toLong() * ratePaise

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        if (serviceId != null) put("serviceId", serviceId)
        put("serviceName", serviceName)
        put("qty", quantity)
        put("ratePaise", ratePaise)
        put("totalPaise", lineTotalPaise)
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "serviceName" to serviceName,
        "qty" to quantity.toLong(),
        "ratePaise" to ratePaise,
        "totalPaise" to lineTotalPaise
    )

    companion object {
        fun listToJson(items: List<ReceiptLineItem>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJsonObject()) }
            return arr.toString()
        }

        fun listFromJson(json: String): List<ReceiptLineItem> {
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val obj = arr.getJSONObject(idx)
                    ReceiptLineItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        serviceId = obj.optString("serviceId").takeIf { it.isNotBlank() },
                        serviceName = obj.optString("serviceName", "Service"),
                        quantity = obj.optInt("qty", 1).coerceAtLeast(1),
                        ratePaise = obj.optLong("ratePaise", 0L).coerceAtLeast(0L)
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val receiptNumber: String,
    val dateEpochMs: Long = System.currentTimeMillis(),
    val customerId: String? = null,
    val customerName: String,
    val customerPhone: String = "",
    val itemsJson: String,
    val subtotalPaise: Long,
    val discountPaise: Long = 0L,
    val grandTotalPaise: Long,
    val paidPaise: Long,
    val duePaise: Long,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val layoutType: String = ReceiptLayout.STANDARD.name,
    val notes: String = "",
    val isDemo: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun parsedItems(): List<ReceiptLineItem> = ReceiptLineItem.listFromJson(itemsJson)
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val type: String,
    val category: String,
    val amountPaise: Long,
    val dateEpochMs: Long = System.currentTimeMillis(),
    val paymentMethod: String = PaymentMethod.CASH.name,
    val toPaymentMethod: String? = null,
    val description: String = "",
    val customerId: String? = null,
    val customerName: String? = null,
    val receiptId: String? = null,
    val udharId: String? = null,
    val isDemo: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "udhar_entries")
data class UdharEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val direction: String,
    val partyId: String? = null,
    val partyName: String,
    val partyPhone: String = "",
    val totalAmountPaise: Long,
    val paidAmountPaise: Long = 0L,
    val remainingPaise: Long,
    val dueDateEpochMs: Long? = null,
    val receiptId: String? = null,
    val description: String = "",
    val status: String = UdharStatus.OPEN.name,
    val isDemo: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "udhar_payments")
data class UdharPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val udharId: String,
    val partyName: String,
    val amountPaise: Long,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val dateEpochMs: Long = System.currentTimeMillis(),
    val note: String = "",
    val transactionId: String,
    val isDemo: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)
