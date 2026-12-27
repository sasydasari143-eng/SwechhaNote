package com.chittilekkalu.app.logic

import com.chittilekkalu.app.model.*
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

object ChittiCalculator {

    fun formatRupees(amount: Double): String {
        val negative = amount < 0
        val rounded = abs(amount).roundToLong()
        val str = rounded.toString()
        val formatted = if (str.length <= 3) {
            str
        } else {
            val last3 = str.takeLast(3)
            val rest = str.dropLast(3)
            val sb = StringBuilder()
            var count = 0
            for (i in rest.length - 1 downTo 0) {
                sb.append(rest[i])
                count++
                if (count == 2 && i != 0) {
                    sb.append(',')
                    count = 0
                }
            }
            sb.reverse().append(',').append(last3).toString()
        }
        return if (negative) "-₹$formatted" else "₹$formatted"
    }

    fun formatDecimal(value: Double): String = String.format("%.2f", value)

    fun calculate(item: ChittiItem): ChittiCalculationResult {
        val months = item.totalMonths.coerceAtLeast(1)
        val liftedM = if (item.isLifted) item.liftedMonth.coerceIn(1, months) else months + 1
        val fixedStartMonth = if (!item.isLifted) {
            months + 1
        } else if (item.fixedStartsFromLiftedMonth) {
            liftedM
        } else {
            liftedM + 1
        }

        val monthsPaidSoFar = TeluguCalendarHelper.computePaidMonthsCount(
            item.startMonth, item.startYear, item.dueDay, months
        )
        val monthsRemaining = (months - monthsPaidSoFar).coerceAtLeast(0)
        val startLabel = TeluguCalendarHelper.formatMonthYear(item.startMonth, item.startYear, short = true)
        val (endM, endY) = TeluguCalendarHelper.addMonths(item.startMonth, item.startYear, months - 1)
        val endLabel = TeluguCalendarHelper.formatMonthYear(endM, endY, short = true)
        val nextDueDateLabel = TeluguCalendarHelper.computeNextDueLabel(
            item.startMonth, item.startYear, item.dueDay, months
        )

        val schedule = mutableListOf<MonthEntry>()
        var cumulative = 0.0
        var preLiftTotal = 0.0
        var postLiftTotal = 0.0
        var preLiftCount = 0
        var postLiftCount = 0
        var paidAmountSoFar = 0.0

        val fallbackPreLift = if (item.isFixedPreLift) {
            item.preLiftAmount
        } else {
            item.variableMonthlyAmounts.lastOrNull() ?: item.preLiftAmount
        }

        for (m in 1..months) {
            val isPostFixed = m >= fixedStartMonth
            val payment = if (isPostFixed) {
                item.postLiftFixedAmount
            } else if (item.isFixedPreLift) {
                item.preLiftAmount
            } else {
                val idx = m - 1
                if (idx < item.variableMonthlyAmounts.size) {
                    item.variableMonthlyAmounts[idx]
                } else {
                    fallbackPreLift
                }
            }

            cumulative += payment
            if (m <= monthsPaidSoFar) {
                paidAmountSoFar += payment
            }

            if (isPostFixed) {
                postLiftTotal += payment
                postLiftCount++
            } else {
                preLiftTotal += payment
                preLiftCount++
            }

            val status = when {
                item.isLifted && m == liftedM -> MonthStatus.LIFTED
                isPostFixed -> MonthStatus.POST_LIFT_FIXED
                else -> MonthStatus.PRE_LIFT
            }

            val (cm, cy) = TeluguCalendarHelper.addMonths(item.startMonth, item.startYear, m - 1)
            val calLabel = TeluguCalendarHelper.formatMonthYear(cm, cy, short = true)
            val isCustom = !isPostFixed && !item.isFixedPreLift && (m - 1) < item.variableMonthlyAmounts.size

            schedule.add(
                MonthEntry(
                    monthNumber = m,
                    calendarLabel = calLabel,
                    isPastOrDue = m <= monthsPaidSoFar,
                    payment = payment,
                    cumulativePaid = cumulative,
                    status = status,
                    isEnteredCustom = isCustom
                )
            )
        }

        val grandTotalPaid = cumulative
        val remainingAmountToPay = (grandTotalPaid - paidAmountSoFar).coerceAtLeast(0.0)
        val nextDueAmount = if (monthsPaidSoFar < schedule.size) {
            schedule[monthsPaidSoFar].payment
        } else 0.0

        val payout = if (item.isLifted) item.payoutAmount else item.totalAmount
        val netDiff = payout - grandTotalPaid
        val totalInterest = abs(netDiff)
        val monthlyAvgInterest = totalInterest / months
        val twoMonthsInterest = monthlyAvgInterest * 2.0

        val cashFlows = DoubleArray(months + 1)
        for (entry in schedule) {
            cashFlows[entry.monthNumber] -= entry.payment
        }
        val inflowMonth = if (item.isLifted) liftedM else months
        cashFlows[inflowMonth] += payout

        val monthlyIrr = computeMonthlyIrr(cashFlows, netDiff < 0)
        val per100MonthlyRate = abs(monthlyIrr) * 100.0
        val annualRatePercent = per100MonthlyRate * 12.0

        val rdRateMonthly = 0.07 / 12.0
        val sipRateMonthly = 0.12 / 12.0
        var bankRdMaturity = 0.0
        var sipMaturity = 0.0
        for (entry in schedule) {
            val remaining = (months - entry.monthNumber + 1).coerceAtLeast(1)
            bankRdMaturity += entry.payment * (1.0 + rdRateMonthly).pow(remaining.toDouble())
            sipMaturity += entry.payment * (1.0 + sipRateMonthly).pow(remaining.toDouble())
        }
        val bankRdProfit = bankRdMaturity - grandTotalPaid
        val sipProfit = sipMaturity - grandTotalPaid

        val avgPreLift = if (preLiftCount > 0) preLiftTotal / preLiftCount else item.preLiftAmount
        val lastMonthLiftTotalPaid = if (item.fixedStartsFromLiftedMonth) {
            (months - 1) * avgPreLift + item.postLiftFixedAmount
        } else {
            months * avgPreLift
        }
        val lastMonthLiftProfit = item.totalAmount - lastMonthLiftTotalPaid

        val remainingMonthsAfterLift = (months - inflowMonth).coerceAtLeast(1)
        val rOut = 0.02
        val emiOut = if (remainingMonthsAfterLift > 0 && payout > 0) {
            val factor = (1.0 + rOut).pow(remainingMonthsAfterLift.toDouble())
            payout * rOut * factor / (factor - 1.0)
        } else 0.0
        val outsideTwoRupeeInterest = ((emiOut * remainingMonthsAfterLift) - payout).coerceAtLeast(0.0)
        val savingsVsOutside = outsideTwoRupeeInterest - totalInterest

        val verdictLevel = when {
            !item.isLifted -> VerdictLevel.NOT_LIFTED_YET
            netDiff >= 0 -> VerdictLevel.PROFIT_EXCELLENT
            per100MonthlyRate <= 2.0 -> VerdictLevel.BORROW_GOOD
            else -> VerdictLevel.BORROW_EXPENSIVE
        }

        val verdictBadge = when (verdictLevel) {
            VerdictLevel.PROFIT_EXCELLENT -> "లాభం (పొదుపు)"
            VerdictLevel.BORROW_GOOD -> "₹${formatDecimal(per100MonthlyRate)} నూటికి (మంచిదే)"
            VerdictLevel.BORROW_EXPENSIVE -> "అధిక వడ్డీ (₹${formatDecimal(per100MonthlyRate)})"
            VerdictLevel.NOT_LIFTED_YET -> "ఇంకా లేపలేదు"
        }

        val verdictHeadline = when (verdictLevel) {
            VerdictLevel.PROFIT_EXCELLENT ->
                "అభినందనలు! ఈ చిట్టి వల్ల మీకు ${formatRupees(netDiff)} నికర లాభం వస్తుంది."
            VerdictLevel.BORROW_GOOD ->
                "అత్యవసర డబ్బు కోసం మంచిదే — బయట ₹2 వడ్డీ కంటే తక్కువ ఖర్చు!"
            VerdictLevel.BORROW_EXPENSIVE ->
                "జాగ్రత్త! ఇందులో వడ్డీ ఖర్చు ఎక్కువగా ఉంది (నూటికి ₹${formatDecimal(per100MonthlyRate)})."
            VerdictLevel.NOT_LIFTED_YET ->
                "చివరి వరకు ఆగితే మీకు సుమారు ${formatRupees(lastMonthLiftProfit)} లాభం వచ్చే అవకాశం ఉంది."
        }

        val logicalDesc = buildLogicalTeluguDescription(
            item, months, liftedM, preLiftCount, postLiftCount, preLiftTotal, postLiftTotal,
            grandTotalPaid, payout, netDiff, totalInterest, monthlyAvgInterest, twoMonthsInterest,
            per100MonthlyRate, annualRatePercent, bankRdMaturity, bankRdProfit, sipMaturity,
            lastMonthLiftProfit, outsideTwoRupeeInterest, savingsVsOutside, verdictLevel,
            startLabel, endLabel, monthsPaidSoFar, monthsRemaining, paidAmountSoFar, remainingAmountToPay,
            nextDueDateLabel, nextDueAmount
        )

        val goodPoints = mutableListOf<String>()
        val cautionPoints = mutableListOf<String>()

        if (verdictLevel == VerdictLevel.PROFIT_EXCELLENT) {
            goodPoints.add("మీరు కట్టిన ${formatRupees(grandTotalPaid)} పై ${formatRupees(netDiff)} నికర లాభం (~${formatDecimal(annualRatePercent)}%/సం.) వస్తుంది.")
            if (netDiff > bankRdProfit) {
                goodPoints.add("బ్యాంక్ RD (7% — ${formatRupees(bankRdProfit)} లాభం) కంటే ఈ చిట్టిలో ${formatRupees(netDiff - bankRdProfit)} ఎక్కువ లాభం ఉంది.")
            }
            cautionPoints.add("నమ్మకమైన చిట్టి నిర్వహించే వారి దగ్గరే వేయండి; బ్యాంక్ RD కంటే రిస్క్ కొంచెం ఎక్కువ.")
        } else if (verdictLevel == VerdictLevel.BORROW_GOOD) {
            goodPoints.add("అత్యవసర డబ్బు కోసం బయట ₹2 వడ్డీ అప్పు తీసుకుంటే ${formatRupees(outsideTwoRupeeInterest)} వడ్డీ అయ్యేది. చిట్టి వల్ల సుమారు ${formatRupees(savingsVsOutside.coerceAtLeast(0.0))} ఆదా అవుతుంది.")
            goodPoints.add("నెలవారీ వాయిదాల్లో కట్టే అవకాశం ఉండటం వల్ల ఒకేసారి పెద్ద భారం పడదు.")
            cautionPoints.add("కేవలం పొదుపు కోసమే అయితే ముందుగా లేపడం వల్ల ${formatRupees(totalInterest)} నష్టం వస్తుంది. అదే డబ్బు బ్యాంక్ RD లో వేస్తే ${formatRupees(bankRdMaturity)} వచ్చేవి.")
        } else if (verdictLevel == VerdictLevel.BORROW_EXPENSIVE) {
            goodPoints.add("బ్యాంకు లోన్ దొరకని అత్యవసర పరిస్థితుల్లో వెంటనే నగదు చేతికి వస్తుంది.")
            cautionPoints.add("నూటికి ₹${formatDecimal(per100MonthlyRate)} వడ్డీ (${formatDecimal(annualRatePercent)}%/సం.) అంటే బ్యాంక్ గోల్డ్ లోన్ (9–10%) లేదా పర్సనల్ లోన్ (12–14%) కంటే ఎక్కువ ఖర్చు.")
            cautionPoints.add("అత్యవసరం కాకపోతే చివరి నెలల వరకు ఆగితే ${formatRupees(lastMonthLiftProfit)} లాభం వస్తుంది.")
        } else {
            goodPoints.add("ఇప్పటివరకు చిట్టి లేపలేదు కాబట్టి చివరి నెలల్లో లేపితే సుమారు ${formatRupees(lastMonthLiftProfit)} లాభం పొందవచ్చు.")
            cautionPoints.add("ముందుగానే తక్కువ అమౌంట్‌కు లేపితే వడ్డీ ఖర్చు పెరిగి నష్టం రావచ్చు.")
        }

        return ChittiCalculationResult(
            schedule = schedule,
            preLiftMonthsCount = preLiftCount,
            postLiftMonthsCount = postLiftCount,
            preLiftTotal = preLiftTotal,
            postLiftTotal = postLiftTotal,
            grandTotalPaid = grandTotalPaid,
            payoutReceived = payout,
            netProfitOrLoss = netDiff,
            totalInterestAmount = totalInterest,
            monthlyAvgInterest = monthlyAvgInterest,
            twoMonthsInterest = twoMonthsInterest,
            per100MonthlyRate = per100MonthlyRate,
            annualRatePercent = annualRatePercent,
            bankRdMaturity = bankRdMaturity,
            bankRdProfit = bankRdProfit,
            sipMaturity = sipMaturity,
            sipProfit = sipProfit,
            lastMonthLiftTotalPaid = lastMonthLiftTotalPaid,
            lastMonthLiftProfit = lastMonthLiftProfit,
            outsideTwoRupeeLoanInterest = outsideTwoRupeeInterest,
            savingsVsOutsideLoan = savingsVsOutside,
            startLabel = startLabel,
            endLabel = endLabel,
            monthsPaidSoFar = monthsPaidSoFar,
            monthsRemaining = monthsRemaining,
            paidAmountSoFar = paidAmountSoFar,
            remainingAmountToPay = remainingAmountToPay,
            nextDueDateLabel = nextDueDateLabel,
            nextDueAmount = nextDueAmount,
            verdictLevel = verdictLevel,
            verdictBadgeTelugu = verdictBadge,
            verdictHeadlineTelugu = verdictHeadline,
            logicalTeluguDescription = logicalDesc,
            adviceGoodPoints = goodPoints,
            adviceCautionPoints = cautionPoints
        )
    }

    private fun computeMonthlyIrr(cashFlows: DoubleArray, isBorrower: Boolean): Double {
        fun npv(r: Double): Double {
            var sum = 0.0
            for (t in 1 until cashFlows.size) {
                sum += cashFlows[t] / (1.0 + r).pow(t.toDouble())
            }
            return sum
        }
        var low = 0.0001
        var high = 0.20
        var fLow = npv(low)
        val fHigh = npv(high)
        if (fLow * fHigh <= 0) {
            for (i in 0 until 60) {
                val mid = (low + high) / 2.0
                val fMid = npv(mid)
                if (abs(fMid) < 1e-4) return mid
                if (fLow * fMid <= 0) {
                    high = mid
                } else {
                    low = mid
                    fLow = fMid
                }
            }
            return (low + high) / 2.0
        }
        val totalOut = cashFlows.filter { it < 0 }.sumOf { -it }
        val totalIn = cashFlows.filter { it > 0 }.sumOf { it }
        val months = (cashFlows.size - 1).coerceAtLeast(1)
        if (totalIn <= 0 || totalOut <= 0) return 0.0
        val diff = abs(totalIn - totalOut)
        val base = if (isBorrower) totalIn else totalOut
        return (diff / base) / (months / 2.0).coerceAtLeast(1.0)
    }

    private fun buildLogicalTeluguDescription(
        item: ChittiItem,
        months: Int,
        liftedM: Int,
        preLiftCount: Int,
        postLiftCount: Int,
        preLiftTotal: Double,
        postLiftTotal: Double,
        grandTotalPaid: Double,
        payout: Double,
        netDiff: Double,
        totalInterest: Double,
        monthlyAvgInterest: Double,
        twoMonthsInterest: Double,
        per100MonthlyRate: Double,
        annualRatePercent: Double,
        bankRdMaturity: Double,
        bankRdProfit: Double,
        sipMaturity: Double,
        lastMonthLiftProfit: Double,
        outsideTwoRupeeInterest: Double,
        savingsVsOutside: Double,
        verdictLevel: VerdictLevel,
        startLabel: String,
        endLabel: String,
        monthsPaidSoFar: Int,
        monthsRemaining: Int,
        paidAmountSoFar: Double,
        remainingAmountToPay: Double,
        nextDueDateLabel: String,
        nextDueAmount: Double
    ): String {
        val sb = StringBuilder()
        sb.append("📅 ప్రస్తుత కాలపు స్థితి ($startLabel → $endLabel):\n")
        sb.append("• ఇప్పటివరకు కట్టినవి: $monthsPaidSoFar / $months నెలలు (${formatRupees(paidAmountSoFar)})\n")
        sb.append("• ఇంకా కట్టాల్సినవి: $monthsRemaining నెలలు (${formatRupees(remainingAmountToPay)})\n")
        if (monthsRemaining > 0) {
            sb.append("• తదుపరి చెల్లింపు: $nextDueDateLabel — ${formatRupees(nextDueAmount)} (ప్రతి నెల ${item.dueDay}వ తేదీ)\n\n")
        } else {
            sb.append("• ఈ చిట్టి అన్ని నెలలూ పూర్తయ్యాయి! ✅\n\n")
        }

        sb.append("📌 చెల్లింపుల వివరణ:\n")
        sb.append("ఈ ${formatRupees(item.totalAmount)} చిట్టి మొత్తం $months నెలలు నడుస్తుంది. ")
        if (item.isLifted) {
            if (preLiftCount > 0) {
                sb.append("లేపకముందు $preLiftCount నెలలకు ${formatRupees(preLiftTotal)} కట్టారు. ")
            }
            sb.append("${liftedM}వ నెలలో లేపడం వల్ల చేతికి ${formatRupees(payout)} వస్తుంది. ")
            if (postLiftCount > 0) {
                sb.append("లేపిన తర్వాత $postLiftCount నెలలు ఫిక్స్డ్‌గా నెలకు ${formatRupees(item.postLiftFixedAmount)} చొప్పున ${formatRupees(postLiftTotal)} కట్టాలి. ")
            }
            sb.append("మొత్తం కట్టేది ${formatRupees(grandTotalPaid)}.\n\n")
        } else {
            sb.append("ఇంకా చిట్టి లేపలేదు. అంచనా ప్రకారం $months నెలల్లో ${formatRupees(grandTotalPaid)} కడతారు.\n\n")
        }

        sb.append("📊 వడ్డీ & లాభనష్ట లెక్క:\n")
        if (netDiff >= 0) {
            sb.append("• నికర లాభం: ${formatRupees(netDiff)} (1 నెలకు ${formatRupees(monthlyAvgInterest)} | 2 నెలలకు ${formatRupees(twoMonthsInterest)})\n")
            sb.append("• రాబడి రేటు: నూటికి ₹${formatDecimal(per100MonthlyRate)} / నెల (వార్షికం ${formatDecimal(annualRatePercent)}%).\n\n")
        } else {
            sb.append("• $months నెలల మొత్తం వడ్డీ ఖర్చు: ${formatRupees(totalInterest)}\n")
            sb.append("• 1 నెలకు వడ్డీ: ${formatRupees(monthlyAvgInterest)} | 2 నెలల వడ్డీ: ${formatRupees(twoMonthsInterest)}\n")
            sb.append("• వడ్డీ రేటు: నూటికి ₹${formatDecimal(per100MonthlyRate)} / నెల (వార్షికం ${formatDecimal(annualRatePercent)}%).\n\n")
        }

        sb.append("💡 తుది సలహా (చిట్టి vs వేరే పొదుపు):\n")
        when (verdictLevel) {
            VerdictLevel.PROFIT_EXCELLENT ->
                sb.append("ఇదే ${formatRupees(grandTotalPaid)} బ్యాంక్ RD (7%) లో వేస్తే ${formatRupees(bankRdMaturity)} (${formatRupees(bankRdProfit)} లాభం), SIP (12%) లో ${formatRupees(sipMaturity)} వచ్చేవి. చిట్టిలో ${formatRupees(netDiff)} లాభం వస్తోంది కాబట్టి నమ్మకమైన చిట్టి అయితే చాలా మంచిది.")
            VerdictLevel.BORROW_GOOD ->
                sb.append("అత్యవసర డబ్బు కోసం బయట ₹2 వడ్డీకి అప్పు తీసుకుంటే ${formatRupees(outsideTwoRupeeInterest)} వడ్డీ అయ్యేది — చిట్టి వల్ల ${formatRupees(savingsVsOutside.coerceAtLeast(0.0))} ఆదా అవుతుంది. కానీ పొదుపు కోసం అయితే బ్యాంక్ RD (${formatRupees(bankRdMaturity)}) లేదా చివరి నెల వరకు ఆగడం (+${formatRupees(lastMonthLiftProfit)}) ఉత్తమం.")
            VerdictLevel.BORROW_EXPENSIVE ->
                sb.append("నూటికి ₹${formatDecimal(per100MonthlyRate)} వడ్డీ ఎక్కువ! బ్యాంక్ గోల్డ్ లోన్ (9–10%) లేదా పర్సనల్ లోన్ (12–14%) కంటే ఇది ఖరీదైనది. అత్యవసరం కాకపోతే ఇంత తక్కువకు లేపకపోవడమే మంచిది.")
            VerdictLevel.NOT_LIFTED_YET ->
                sb.append("చివరి నెల వరకు ఆగితే సుమారు ${formatRupees(lastMonthLiftProfit)} లాభం వస్తుంది. బ్యాంక్ RD లో అయితే ${formatRupees(bankRdMaturity)} (${formatRupees(bankRdProfit)} లాభం) వస్తాయి.")
        }
        return sb.toString()
    }
}
