package com.chittilekkalu.app.model

import java.util.UUID

data class EmiItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "పర్సనల్ లోన్",
    val colorKey: String = ChittiColor.ROYAL_BLUE.key,
    val loanAmount: Double = 300000.0,
    val annualInterestRate: Double = 12.0,
    val tenureMonths: Int = 36,
    val startMonth: Int = TeluguCalendarHelper.currentMonth(),
    val startYear: Int = TeluguCalendarHelper.currentYear(),
    val dueDay: Int = 5,
    val reminderEnabled: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class EmiMonthEntry(
    val monthNumber: Int,
    val calendarLabel: String,
    val isPaid: Boolean,
    val emiAmount: Double,
    val principalComponent: Double,
    val interestComponent: Double,
    val closingBalance: Double
)

data class EmiCalculationResult(
    val monthlyEmi: Double,
    val totalPayable: Double,
    val totalInterest: Double,
    val interestSharePercent: Double,
    val startLabel: String,
    val endLabel: String,
    val monthsPaidSoFar: Int,
    val monthsRemaining: Int,
    val paidAmountSoFar: Double,
    val remainingAmountToPay: Double,
    val remainingPrincipal: Double,
    val nextDueDateLabel: String,
    val schedule: List<EmiMonthEntry>,
    val teluguExplanation: String
)
