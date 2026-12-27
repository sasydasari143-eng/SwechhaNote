package com.chittilekkalu.app.model

import androidx.compose.ui.graphics.Color
import java.util.Calendar
import java.util.UUID

object TeluguCalendarHelper {
    val fullMonths = listOf(
        "జనవరి", "ఫిబ్రవరి", "మార్చి", "ఏప్రిల్", "మే", "జూన్",
        "జూలై", "ఆగస్టు", "సెప్టెంబర్", "అక్టోబర్", "నవంబర్", "డిసెంబర్"
    )
    val shortMonths = listOf(
        "జన", "ఫిబ్ర", "మార్చి", "ఏప్రి", "మే", "జూన్",
        "జూలై", "ఆగ", "సెప్టెం", "అక్టో", "నవం", "డిసెం"
    )

    fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1
    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)
    fun currentDay(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

    fun monthName(month1To12: Int): String = fullMonths[(month1To12 - 1).coerceIn(0, 11)]
    fun shortMonthName(month1To12: Int): String = shortMonths[(month1To12 - 1).coerceIn(0, 11)]

    fun addMonths(startMonth: Int, startYear: Int, offsetMonths: Int): Pair<Int, Int> {
        val total = (startYear * 12 + (startMonth - 1)) + offsetMonths
        val y = total / 12
        val m = (total % 12) + 1
        return Pair(m, y)
    }

    fun formatMonthYear(month: Int, year: Int, short: Boolean = false): String {
        val name = if (short) shortMonthName(month) else monthName(month)
        return "$name $year"
    }

    fun computePaidMonthsCount(startMonth: Int, startYear: Int, dueDay: Int, totalMonths: Int): Int {
        val now = Calendar.getInstance()
        val curY = now.get(Calendar.YEAR)
        val curM = now.get(Calendar.MONTH) + 1
        val curD = now.get(Calendar.DAY_OF_MONTH)
        val monthDiff = (curY - startYear) * 12 + (curM - startMonth)
        val count = when {
            monthDiff < 0 -> 0
            curD >= dueDay -> monthDiff + 1
            else -> monthDiff
        }
        return count.coerceIn(0, totalMonths)
    }

    fun computeNextDueLabel(startMonth: Int, startYear: Int, dueDay: Int, totalMonths: Int): String {
        val paid = computePaidMonthsCount(startMonth, startYear, dueDay, totalMonths)
        if (paid >= totalMonths) return "పూర్తయింది ✅"
        val (m, y) = addMonths(startMonth, startYear, paid)
        return "${shortMonthName(m)} $dueDay, $y"
    }
}

enum class ChittiColor(
    val key: String,
    val teluguName: String,
    val startColor: Color,
    val endColor: Color
) {
    EMERALD("emerald", "ఆకుపచ్చ", Color(0xFF0D6E53), Color(0xFF159973)),
    ROYAL_BLUE("blue", "నీలం", Color(0xFF1D4ED8), Color(0xFF3B82F6)),
    PURPLE("purple", "ఊదా", Color(0xFF6D28D9), Color(0xFF9333EA)),
    ORANGE("orange", "నారింజ", Color(0xFFC2410C), Color(0xFFEA580C)),
    CRIMSON("crimson", "ఎరుపు", Color(0xFFB91C1C), Color(0xFFEF4444)),
    TEAL("teal", "సముద్ర నీలం", Color(0xFF0F766E), Color(0xFF14B8A6));

    companion object {
        fun fromKey(key: String): ChittiColor =
            entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

data class ChittiItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "నా చిట్టి",
    val colorKey: String = ChittiColor.EMERALD.key,
    val totalAmount: Double = 100000.0,
    val totalMonths: Int = 20,
    val isLifted: Boolean = true,
    val liftedMonth: Int = 5,
    val payoutAmount: Double = 82000.0,
    val isFixedPreLift: Boolean = true,
    val preLiftAmount: Double = 4000.0,
    val postLiftFixedAmount: Double = 5500.0,
    val fixedStartsFromLiftedMonth: Boolean = true,
    val variableMonthlyAmounts: List<Double> = listOf(3800.0, 3950.0, 4100.0, 4250.0),
    val startMonth: Int = TeluguCalendarHelper.currentMonth(),
    val startYear: Int = TeluguCalendarHelper.currentYear(),
    val dueDay: Int = 10,
    val reminderEnabled: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class MonthStatus {
    PRE_LIFT,
    LIFTED,
    POST_LIFT_FIXED
}

data class MonthEntry(
    val monthNumber: Int,
    val calendarLabel: String,
    val isPastOrDue: Boolean,
    val payment: Double,
    val cumulativePaid: Double,
    val status: MonthStatus,
    val isEnteredCustom: Boolean = false
)

enum class VerdictLevel {
    PROFIT_EXCELLENT,
    BORROW_GOOD,
    BORROW_EXPENSIVE,
    NOT_LIFTED_YET
}

data class ChittiCalculationResult(
    val schedule: List<MonthEntry>,
    val preLiftMonthsCount: Int,
    val postLiftMonthsCount: Int,
    val preLiftTotal: Double,
    val postLiftTotal: Double,
    val grandTotalPaid: Double,
    val payoutReceived: Double,
    val netProfitOrLoss: Double,
    val totalInterestAmount: Double,
    val monthlyAvgInterest: Double,
    val twoMonthsInterest: Double,
    val per100MonthlyRate: Double,
    val annualRatePercent: Double,
    val bankRdMaturity: Double,
    val bankRdProfit: Double,
    val sipMaturity: Double,
    val sipProfit: Double,
    val lastMonthLiftTotalPaid: Double,
    val lastMonthLiftProfit: Double,
    val outsideTwoRupeeLoanInterest: Double,
    val savingsVsOutsideLoan: Double,
    val startLabel: String,
    val endLabel: String,
    val monthsPaidSoFar: Int,
    val monthsRemaining: Int,
    val paidAmountSoFar: Double,
    val remainingAmountToPay: Double,
    val nextDueDateLabel: String,
    val nextDueAmount: Double,
    val verdictLevel: VerdictLevel,
    val verdictBadgeTelugu: String,
    val verdictHeadlineTelugu: String,
    val logicalTeluguDescription: String,
    val adviceGoodPoints: List<String>,
    val adviceCautionPoints: List<String>
)
