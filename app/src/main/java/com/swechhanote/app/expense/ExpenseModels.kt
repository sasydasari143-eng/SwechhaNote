package com.swechhanote.app.expense

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ExpenseTransaction(
    val id: String = UUID.randomUUID().toString(),
    val merchant: String,
    val amount: Double,
    val isDebit: Boolean = true,
    val paymentMode: String = "UPI",
    val category: String = "చెల్లింపు",
    val categoryEmoji: String = "💸",
    val fromSms: Boolean = false,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val updatedByUser: String = "నా ఫోన్",
    val updatedByDeviceId: String = ""
)