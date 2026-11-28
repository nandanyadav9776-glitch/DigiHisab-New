package com.example.data.model

enum class AppLanguage(val code: String, val displayName: String) {
    HI("hi", "हिंदी (Hindi)"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HI
    }
}

enum class PaymentMethod {
    CASH,
    UPI,
    BANK,
    NONE;

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PaymentStatus {
    PAID,
    PARTIAL,
    UNPAID;

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class ReceiptLayout {
    STANDARD,
    DETAILED;

    companion object {
        fun fromRaw(raw: String?): ReceiptLayout =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    RECEIPT_PAYMENT,
    CUSTOMER_PAYMENT,
    SUPPLIER_PAYMENT,
    ACCOUNT_TRANSFER;

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: INCOME
    }
}

enum class UdharDirection {
    RECEIVABLE,
    PAYABLE;

    companion object {
        fun fromRaw(raw: String?): UdharDirection =
            entries.firstOrNull { it.name == raw } ?: RECEIVABLE
    }
}

enum class UdharStatus {
    OPEN,
    PARTIAL,
    SETTLED;

    companion object {
        fun fromRaw(raw: String?): UdharStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class DateFilterPreset {
    TODAY,
    WEEK,
    MONTH,
    YEAR,
    ALL,
    CUSTOM
}
