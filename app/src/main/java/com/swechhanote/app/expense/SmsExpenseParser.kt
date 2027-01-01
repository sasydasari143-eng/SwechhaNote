package com.swechhanote.app.expense

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.swechhanote.app.cloud.CloudSyncManager
import com.swechhanote.app.data.SwechhaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest

object SmsExpenseParser {

    fun hasSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun scanRecentBankSms(
        context: Context,
        daysBack: Int = 90,
        userName: String,
        deviceId: String
    ): List<ExpenseTransaction> {
        if (!hasSmsPermission(context)) return emptyList()
        val results = mutableListOf<ExpenseTransaction>()
        val cutoff = System.currentTimeMillis() - daysBack * 24L * 3600_000L

        try {
            val cursor = context.contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf("_id", "address", "body", "date"),
                "date >= ?",
                arrayOf(cutoff.toString()),
                "date DESC"
            )
            cursor?.use { c ->
                val idxAddr = c.getColumnIndex("address")
                val idxBody = c.getColumnIndex("body")
                val idxDate = c.getColumnIndex("date")
                var count = 0
                while (c.moveToNext() && count < 900) {
                    count++
                    val sender = if (idxAddr >= 0) c.getString(idxAddr).orEmpty() else ""
                    val body = if (idxBody >= 0) c.getString(idxBody).orEmpty() else ""
                    val date = if (idxDate >= 0) c.getLong(idxDate) else System.currentTimeMillis()
                    parseTransactionSms(sender, body, date, userName, deviceId)?.let {
                        results.add(it)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return results
    }

    fun parsePastedOrSharedText(
        rawText: String,
        userName: String,
        deviceId: String
    ): List<ExpenseTransaction> {
        val cleaned = rawText.trim()
        if (cleaned.isBlank()) return emptyList()
        val single = parseTransactionSms("SMS", cleaned, System.currentTimeMillis(), userName, deviceId)
        if (single != null && !cleaned.contains("\n\n")) return listOf(single)

        val blocks = cleaned.split(Regex("\\n\\s*\\n|\\n")).map { it.trim() }.filter { it.length >= 10 }
        val results = mutableListOf<ExpenseTransaction>()
        blocks.forEachIndexed { idx, block ->
            parseTransactionSms("SMS", block, System.currentTimeMillis() - idx * 1000L, userName, deviceId)
                ?.let { results.add(it) }
        }
        return if (results.isNotEmpty()) results else listOfNotNull(single)
    }

    fun parseTransactionSms(
        sender: String,
        body: String,
        timestampMillis: Long,
        userName: String,
        deviceId: String
    ): ExpenseTransaction? {
        val text = body.trim()
        if (text.length < 10) return null
        val lower = text.lowercase()

        // Privacy filter: ignore OTPs, promotional & login messages
        if (lower.containsAny(
                "otp", "one time password", "verification code", "do not share",
                "login code", "cvv", "requested money", "collect request", "has requested",
                "will be debited", "upcoming", "due on", "cashback up to", "loan approved"
            )
        ) {
            return null
        }

        val isDebit = lower.containsAny(
            "debited", "spent", "paid to", "paid rs", "paid inr", "sent rs", "sent inr",
            "withdrawn", "purchase of", "txn of rs", "deducted", "transferred to", "dr."
        )
        val isCredit = lower.containsAny(
            "credited", "received rs", "received inr", "received ₹", "money received", "received from", "sent you", "deposited", "refund of", "credit alert", "cr."
        )

        if (!isDebit && !isCredit) return null

        val amtRegex = Regex("""(?:rs\.?|inr|₹)\s*([0-9][0-9,]*(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        val amtMatch = amtRegex.find(text)
            ?: Regex("""\b([0-9][0-9,]*(?:\.\d{1,2})?)\s*(?:rs\.?|inr|రూపాయలు|రూ\.?|/-)""", RegexOption.IGNORE_CASE).find(text)
            ?: return null

        val amount = amtMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0 || amount > 50_000_000.0) return null

        val finalIsDebit = when { isCredit && !isDebit -> false; lower.contains("credited to") || lower.contains("received from") || lower.contains("money received") -> false; else -> true }
        val paymentMode = when {
            lower.contains("phonepe") -> "PhonePe"
            lower.contains("gpay") || lower.contains("google pay") -> "GPay"
            lower.contains("paytm") -> "Paytm"
            lower.contains("upi") || lower.contains("vpa") || lower.contains("@") -> "UPI"
            lower.contains("card") || lower.contains("pos") -> "Card"
            lower.contains("imps") || lower.contains("neft") || lower.contains("rtgs") -> "Bank"
            else -> "UPI/Bank"
        }

        val merchant = extractMerchant(text, sender, finalIsDebit)
        val (cat, emoji) = classifyExpense("$merchant $lower")
        val idSeed = "${sender.take(12)}_${timestampMillis / 60_000L}_$amount"
        val hashId = "sms_" + sha256Short(idSeed)

        return ExpenseTransaction(
            id = hashId,
            merchant = merchant,
            amount = amount,
            isDebit = finalIsDebit,
            paymentMode = paymentMode,
            category = cat,
            categoryEmoji = emoji,
            fromSms = true,
            note = sender.take(28),
            timestampMillis = timestampMillis,
            updatedByUser = userName.ifBlank { "యూజర్" },
            updatedByDeviceId = deviceId
        )
    }

    private fun extractMerchant(body: String, sender: String, isDebit: Boolean): String {
        val patterns = listOf(
            Regex("""(?:to|at|towards|trf to|paid to)\s+([A-Za-z0-9 &._@-]{3,36}?)(?:\s*(?:on|via|ref|utr|upi|avl|bal|not|if|\.|,|$))""", RegexOption.IGNORE_CASE),
            Regex("""(?:by|from)\s+([A-Za-z0-9 &._@-]{3,36}?)(?:\s*(?:on|via|ref|utr|avl|bal|\.|,|$))""", RegexOption.IGNORE_CASE),
            Regex("""VPA\s+([A-Za-z0-9._-]+@[A-Za-z0-9]+)""", RegexOption.IGNORE_CASE),
            Regex("""UPI/[A-Z0-9]+/([A-Za-z0-9 ._-]{3,28})""", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val m = p.find(body)?.groupValues?.getOrNull(1)?.trim()
            if (!m.isNullOrBlank() && m.length >= 3 && !m.all { it.isDigit() }) {
                return m.take(32)
            }
        }
        val cleanSender = sender.replace(Regex("^[A-Z]{2}-"), "").trim()
        return if (cleanSender.isNotBlank() && cleanSender != "SMS") {
            if (isDebit) "$cleanSender పేమెంట్" else "$cleanSender జమ"
        } else {
            if (isDebit) "ఆన్‌లైన్ పేమెంట్" else "బ్యాంక్ జమ"
        }
    }

    private fun classifyExpense(text: String): Pair<String, String> {
        val l = text.lowercase()
        return when {
            l.containsAny("petrol", "fuel", "hpcl", "bpcl", "iocl", "shell", "పెట్రోల్") -> "పెట్రోల్" to "⛽"
            l.containsAny("mart", "super", "kirana", "grocery", "dmart", "bigbasket", "blinkit", "zepto", "కిరాణా", "సరుకులు", "కూరగాయ") -> "సరుకులు" to "🛒"
            l.containsAny("swiggy", "zomato", "hotel", "restaurant", "cafe", "bakery", "ఫుడ్", "టిఫిన్") -> "ఫుడ్" to "🍽️"
            l.containsAny("apollo", "medplus", "pharma", "hospital", "clinic", "medical", "వైద్యం", "మెడికల్") -> "వైద్యం" to "🏥"
            l.containsAny("electricity", "power", "bill", "airtel", "jio", "bsnl", "wifi", "recharge", "బిల్లు", "కరెంట్") -> "బిల్లులు" to "💡"
            l.containsAny("chitti", "chit", "emi", "loan", "చిట్టి") -> "చిట్టి/EMI" to "💰"
            else -> "చెల్లింపు" to "💸"
        }
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(10).joinToString("") { "%02x".format(it) }
    }

    private fun String.containsAny(vararg keys: String): Boolean = keys.any { this.contains(it) }
}

class SmsExpenseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.first().displayOriginatingAddress.orEmpty()
        val fullBody = messages.joinToString("") { it.messageBody.orEmpty() }
        val ts = messages.first().timestampMillis

        val settings = SwechhaRepository(context).loadSettings()
        val cloud = CloudSyncManager(context)
        val parsed = SmsExpenseParser.parseTransactionSms(
            sender = sender,
            body = fullBody,
            timestampMillis = ts,
            userName = settings.deviceNickname.ifBlank { "యూజర్" },
            deviceId = cloud.deviceId
        ) ?: return

        val expRepo = ExpenseRepository(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                expRepo.addOrUpdate(parsed)
                if (cloud.userState.value.isSignedIn) {
                    cloud.uploadExpense(parsed)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}