package com.example.domain

import com.example.data.CustomerEntity
import com.example.data.DebtEntity
import com.example.data.PaymentEntity

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalDebtsCents: Long,
    val totalPaidCents: Long,
    val balanceCents: Long,
    val overdueCents: Long,
    val earliestUnpaidDueDay: Long?,
    val isOverdue: Boolean,
    val debts: List<DebtEntity>,
    val payments: List<PaymentEntity>,
)

data class DashboardSummary(
    val totalOwedCents: Long,
    val totalOverdueCents: Long,
    val owingCustomersCount: Int,
    val overdueCustomersCount: Int,
    val collectedThisWeekCents: Long,
    val collectedThisMonthCents: Long,
    val customerSummaries: List<CustomerSummary>,
    val recentPayments: List<Pair<PaymentEntity, CustomerEntity?>>,
)

sealed class LedgerEntry {
    abstract val sortDay: Long
    abstract val createdAt: Long
    abstract val key: String

    data class Debt(val entity: DebtEntity) : LedgerEntry() {
        override val sortDay: Long = entity.dateEpochDay
        override val createdAt: Long = entity.createdAt
        override val key: String = "debt_${entity.id}"
    }

    data class Payment(val entity: PaymentEntity) : LedgerEntry() {
        override val sortDay: Long = entity.dateEpochDay
        override val createdAt: Long = entity.createdAt
        override val key: String = "payment_${entity.id}"
    }
}

object LedgerCalculator {

    fun computeCustomerSummary(
        customer: CustomerEntity,
        debts: List<DebtEntity>,
        payments: List<PaymentEntity>,
        todayEpochDay: Long,
    ): CustomerSummary {
        val totalDebts = debts.sumOf { it.amountCents }
        val totalPaid = payments.sumOf { it.amountCents }
        val balance = (totalDebts - totalPaid).coerceAtLeast(0L)

        // Allocate payments FIFO across debts ordered by due date, then debt date, then creation time.
        var remainingPayment = totalPaid
        var overdueCents = 0L
        var earliestUnpaidDue: Long? = null

        val fifoDebts = debts.sortedWith(
            compareBy<DebtEntity>({ it.dueDateEpochDay }, { it.dateEpochDay }, { it.createdAt })
        )
        for (debt in fifoDebts) {
            val applied = minOf(remainingPayment, debt.amountCents)
            remainingPayment -= applied
            val unpaidPart = debt.amountCents - applied
            if (unpaidPart > 0L) {
                if (earliestUnpaidDue == null || debt.dueDateEpochDay < earliestUnpaidDue) {
                    earliestUnpaidDue = debt.dueDateEpochDay
                }
                if (debt.dueDateEpochDay < todayEpochDay) {
                    overdueCents += unpaidPart
                }
            }
        }

        val sortedDebts = debts.sortedWith(
            compareByDescending<DebtEntity> { it.dateEpochDay }.thenByDescending { it.createdAt }
        )
        val sortedPayments = payments.sortedWith(
            compareByDescending<PaymentEntity> { it.dateEpochDay }.thenByDescending { it.createdAt }
        )

        return CustomerSummary(
            customer = customer,
            totalDebtsCents = totalDebts,
            totalPaidCents = totalPaid,
            balanceCents = balance,
            overdueCents = overdueCents,
            earliestUnpaidDueDay = earliestUnpaidDue,
            isOverdue = overdueCents > 0L,
            debts = sortedDebts,
            payments = sortedPayments,
        )
    }

    fun computeDashboard(
        customers: List<CustomerEntity>,
        debts: List<DebtEntity>,
        payments: List<PaymentEntity>,
        todayEpochDay: Long,
    ): DashboardSummary {
        val debtsByCustomer = debts.groupBy { it.customerId }
        val paymentsByCustomer = payments.groupBy { it.customerId }
        val customersById = customers.associateBy { it.id }

        val summaries = customers.map { customer ->
            computeCustomerSummary(
                customer = customer,
                debts = debtsByCustomer[customer.id].orEmpty(),
                payments = paymentsByCustomer[customer.id].orEmpty(),
                todayEpochDay = todayEpochDay,
            )
        }.sortedWith(
            compareByDescending<CustomerSummary> { it.isOverdue }
                .thenByDescending { it.overdueCents }
                .thenByDescending { it.balanceCents > 0L }
                .thenBy { it.earliestUnpaidDueDay ?: Long.MAX_VALUE }
                .thenByDescending { it.balanceCents }
                .thenBy { it.customer.name.lowercase() }
        )

        val totalOwed = summaries.sumOf { it.balanceCents }
        val totalOverdue = summaries.sumOf { it.overdueCents }
        val owingCount = summaries.count { it.balanceCents > 0L }
        val overdueCount = summaries.count { it.isOverdue }

        val weekStart = DateUtils.startOfWeekEpochDay(todayEpochDay)
        val monthStart = DateUtils.startOfMonthEpochDay(todayEpochDay)

        val collectedThisWeek = payments
            .filter { it.dateEpochDay in weekStart..todayEpochDay }
            .sumOf { it.amountCents }

        val collectedThisMonth = payments
            .filter { it.dateEpochDay in monthStart..todayEpochDay }
            .sumOf { it.amountCents }

        val recentPayments = payments
            .sortedWith(compareByDescending<PaymentEntity> { it.dateEpochDay }.thenByDescending { it.createdAt })
            .take(20)
            .map { payment -> payment to customersById[payment.customerId] }

        return DashboardSummary(
            totalOwedCents = totalOwed,
            totalOverdueCents = totalOverdue,
            owingCustomersCount = owingCount,
            overdueCustomersCount = overdueCount,
            collectedThisWeekCents = collectedThisWeek,
            collectedThisMonthCents = collectedThisMonth,
            customerSummaries = summaries,
            recentPayments = recentPayments,
        )
    }

    fun buildLedgerEntries(summary: CustomerSummary): List<LedgerEntry> {
        val entries = mutableListOf<LedgerEntry>()
        summary.debts.forEach { entries.add(LedgerEntry.Debt(it)) }
        summary.payments.forEach { entries.add(LedgerEntry.Payment(it)) }
        return entries.sortedWith(
            compareByDescending<LedgerEntry> { it.sortDay }.thenByDescending { it.createdAt }
        )
    }
}
