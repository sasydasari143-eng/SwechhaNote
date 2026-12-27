package com.chittilekkalu.app.logic

import com.chittilekkalu.app.model.EmiCalculationResult
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.model.EmiMonthEntry
import com.chittilekkalu.app.model.TeluguCalendarHelper
import kotlin.math.pow

object EmiCalculator {

    fun calculate(item: EmiItem): EmiCalculationResult {
        val p = item.loanAmount.coerceAtLeast(0.0)
        val n = item.tenureMonths.coerceAtLeast(1)
        val r = (item.annualInterestRate.coerceAtLeast(0.0) / 12.0) / 100.0

        val monthlyEmi = if (r == 0.0) {
            p / n
        } else {
            val factor = (1.0 + r).pow(n.toDouble())
            p * r * factor / (factor - 1.0)
        }

        val totalPayable = monthlyEmi * n
        val totalInterest = (totalPayable - p).coerceAtLeast(0.0)
        val interestShare = if (totalPayable > 0) (totalInterest / totalPayable) * 100.0 else 0.0

        val monthsPaidSoFar = TeluguCalendarHelper.computePaidMonthsCount(
            item.startMonth, item.startYear, item.dueDay, n
        )
        val monthsRemaining = (n - monthsPaidSoFar).coerceAtLeast(0)
        val startLabel = TeluguCalendarHelper.formatMonthYear(item.startMonth, item.startYear, short = true)
        val (endM, endY) = TeluguCalendarHelper.addMonths(item.startMonth, item.startYear, n - 1)
        val endLabel = TeluguCalendarHelper.formatMonthYear(endM, endY, short = true)
        val nextDueLabel = TeluguCalendarHelper.computeNextDueLabel(
            item.startMonth, item.startYear, item.dueDay, n
        )

        val schedule = mutableListOf<EmiMonthEntry>()
        var balance = p
        var remainingPrincipal = p

        for (m in 1..n) {
            val interestPart = balance * r
            val principalPart = (monthlyEmi - interestPart).coerceIn(0.0, balance)
            balance = (balance - principalPart).coerceAtLeast(0.0)
            if (m == monthsPaidSoFar) {
                remainingPrincipal = balance
            }
            val (cm, cy) = TeluguCalendarHelper.addMonths(item.startMonth, item.startYear, m - 1)
            schedule.add(
                EmiMonthEntry(
                    monthNumber = m,
                    calendarLabel = TeluguCalendarHelper.formatMonthYear(cm, cy, short = true),
                    isPaid = m <= monthsPaidSoFar,
                    emiAmount = monthlyEmi,
                    principalComponent = principalPart,
                    interestComponent = interestPart,
                    closingBalance = balance
                )
            )
        }
        if (monthsPaidSoFar == 0) remainingPrincipal = p
        if (monthsPaidSoFar >= n) remainingPrincipal = 0.0

        val paidAmountSoFar = monthlyEmi * monthsPaidSoFar
        val remainingAmountToPay = (totalPayable - paidAmountSoFar).coerceAtLeast(0.0)

        val explanation = buildString {
            append("🏦 లోన్ & EMI సారాంశం ($startLabel → $endLabel):\n")
            append("మీరు ${ChittiCalculator.formatRupees(p)} లోన్‌పై సంవత్సరానికి ${ChittiCalculator.formatDecimal(item.annualInterestRate)}% వడ్డీతో $n నెలల పాటు ప్రతి నెల ${ChittiCalculator.formatRupees(monthlyEmi)} EMI కట్టాలి.\n\n")
            append("📊 అసలు & వడ్డీ వివరాలు:\n")
            append("• లోన్ అసలు: ${ChittiCalculator.formatRupees(p)}\n")
            append("• మొత్తం వడ్డీ ($n నెలలకు): ${ChittiCalculator.formatRupees(totalInterest)} (${ChittiCalculator.formatDecimal(interestShare)}%)\n")
            append("• మొత్తం కట్టే అమౌంట్: ${ChittiCalculator.formatRupees(totalPayable)}\n\n")
            append("📅 ప్రస్తుత స్థితి:\n")
            append("• ఇప్పటివరకు కట్టిన EMIలు: $monthsPaidSoFar / $n (${ChittiCalculator.formatRupees(paidAmountSoFar)})\n")
            append("• ఇంకా మిగిలిన EMIలు: $monthsRemaining నెలలు (${ChittiCalculator.formatRupees(remainingAmountToPay)})\n")
            append("• మిగిలిన అసలు బ్యాలెన్స్: ${ChittiCalculator.formatRupees(remainingPrincipal)}\n")
            if (monthsRemaining > 0) {
                append("• తదుపరి EMI తేదీ: $nextDueLabel (ప్రతి నెల ${item.dueDay}వ తేదీ)")
            } else {
                append("• ఈ లోన్ పూర్తిగా తీరిపోయింది! 🎉")
            }
        }

        return EmiCalculationResult(
            monthlyEmi = monthlyEmi,
            totalPayable = totalPayable,
            totalInterest = totalInterest,
            interestSharePercent = interestShare,
            startLabel = startLabel,
            endLabel = endLabel,
            monthsPaidSoFar = monthsPaidSoFar,
            monthsRemaining = monthsRemaining,
            paidAmountSoFar = paidAmountSoFar,
            remainingAmountToPay = remainingAmountToPay,
            remainingPrincipal = remainingPrincipal,
            nextDueDateLabel = nextDueLabel,
            schedule = schedule,
            teluguExplanation = explanation
        )
    }
}
