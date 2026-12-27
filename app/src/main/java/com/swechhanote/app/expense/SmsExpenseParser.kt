package com.swechhanote.app.expense

import java.security.MessageDigest

object SmsExpenseParser {

    /**
     * Parses one or multiple pasted/shared Bank or UPI SMS messages cleanly without requiring
     * Android restricted READ_SMS / RECEIVE_SMS permissions.
     */
    fun parsePastedOrSharedText(
        rawText: String,
        userName: String,
        deviceId: String
    ): List<ExpenseTransaction> {
        val cleaned = rawText.trim()
        if (cleaned.isBlank()) return emptyList()

        // First try parsing entire block as a single SMS
        val single = parseTransactionSms("SMS", cleaned, System.currentTimeMillis(), userName, deviceId)
        if (single != null && !cleaned.contains("\n\n")) {
            return listOf(single)
        }

        // Otherwise split by blank lines or individual lines to support pasting multiple messages
        val blocks = cleaned.split(Regex("\\n\\s*\\n|\\n"))
            .map { it.trim() }
            .filter { it.length >= 10 }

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
        if (text.length < 8) return null
        val lower = text.lowercase()

        // Privacy filter: ignore OTPs & login verification codes
        if (lower.containsAny(
                "otp", "one time password", "verification code", "do not share",
                "login code", "cvv", "requested money", "collect request", "has requested"
            )
        ) {
            return null
        }

        val isDebit = lower.containsAny(
            "debited", "spent", "paid to", "paid rs", "paid inr", "sent rs", "sent inr",
            "withdrawn", "purchase of", "txn of rs", "deducted", "transferred to", "dr.",
            "paid", "sent", "ఖర్చు", "కట్టారు"
        )
        val isCredit = lower.containsAny(
            "credited", "received rs", "received inr", "deposited", "refund of", "cr.",
            "received", "జమ"
        )

        val amtRegex = Regex(
            """(?:rs\.?|inr|₹)\s*([0-9][0-9,]*(?:\.\d{1,2})?)""",
            RegexOption.IGNORE_CASE
        )
        val amtMatch = amtRegex.find(text)
            ?: Regex("""\b([0-9][0-9,]*(?:\.\d{1,2})?)\s*(?:rs\.?|inr|రూపాయలు|రూ\.?|/-)""", RegexOption.IGNORE_CASE).find(text)
            ?: return null

        val amount = amtMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0 || amount > 50_000_000.0) return null

        val finalIsDebit = if (!isDebit && isCredit) false else true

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

        val idSeed = "${text.take(40)}_${timestampMillis / 60_000L}_$amount"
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
            note = text.take(120),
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