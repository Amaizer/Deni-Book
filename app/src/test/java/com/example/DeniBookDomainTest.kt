package com.example

import com.example.data.AppLanguage
import com.example.data.CustomerEntity
import com.example.data.DebtEntity
import com.example.data.PaymentEntity
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyUtils
import com.example.domain.PhoneUtils
import com.example.domain.ReminderFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeniBookDomainTest {

    @Test
    fun moneyUtils_parsesValidAndBlocksInvalid() {
        assertEquals(50000L, MoneyUtils.parsePositiveAmountCents("500"))
        assertEquals(125050L, MoneyUtils.parsePositiveAmountCents("1,250.50"))
        assertEquals(20000L, MoneyUtils.parsePositiveAmountCents("KSh 200"))
        assertEquals(100L, MoneyUtils.parsePositiveAmountCents("1"))

        assertNull(MoneyUtils.parsePositiveAmountCents(""))
        assertNull(MoneyUtils.parsePositiveAmountCents("   "))
        assertNull(MoneyUtils.parsePositiveAmountCents("0"))
        assertNull(MoneyUtils.parsePositiveAmountCents("0.00"))
        assertNull(MoneyUtils.parsePositiveAmountCents("-50"))
        assertNull(MoneyUtils.parsePositiveAmountCents("abc"))
    }

    @Test
    fun moneyUtils_formatsCleanly() {
        assertEquals("KSh 0", MoneyUtils.formatKsh(0L))
        assertEquals("KSh 1,250", MoneyUtils.formatKsh(125000L))
        assertEquals("KSh 1,250.50", MoneyUtils.formatKsh(125050L))
        assertEquals("500", MoneyUtils.toPlainInput(50000L))
        assertEquals("500.25", MoneyUtils.toPlainInput(50025L))
    }

    @Test
    fun phoneUtils_normalizesKenyanNumbersForWhatsApp() {
        assertEquals("+254712345678", PhoneUtils.normalizeForWhatsAppDisplay("0712 345 678"))
        assertEquals("+254112345678", PhoneUtils.normalizeForWhatsAppDisplay("0112345678"))
        assertEquals("+254712345678", PhoneUtils.normalizeForWhatsAppDisplay("712345678"))
        assertEquals("+254112345678", PhoneUtils.normalizeForWhatsAppDisplay("112345678"))
        assertEquals("+254712345678", PhoneUtils.normalizeForWhatsAppDisplay("+254712345678"))
        assertEquals("+254712345678", PhoneUtils.normalizeForWhatsAppDisplay("254712345678"))
        assertEquals("+254712345678", PhoneUtils.normalizeForWhatsAppDisplay("2540712345678"))
        assertEquals("+254712345678", PhoneUtils.normalizeForWhatsAppDisplay("00254712345678"))
        assertEquals("254712345678", PhoneUtils.toWhatsAppWaMeDigits("0712 345 678"))

        assertNull(PhoneUtils.normalizeForWhatsAppDisplay(""))
        assertNull(PhoneUtils.normalizeForWhatsAppDisplay("123"))
    }

    @Test
    fun dateUtils_roundTripsAndComputesWeekAndMonthStart() {
        val day = DateUtils.epochDayFromYmd(2027, 1, 6) // Wednesday
        val (y, m, d) = DateUtils.ymdFromEpochDay(day)
        assertEquals(2027, y)
        assertEquals(1, m)
        assertEquals(6, d)

        val monday = DateUtils.startOfWeekEpochDay(day)
        assertEquals(DateUtils.epochDayFromYmd(2027, 1, 4), monday)

        val monthStart = DateUtils.startOfMonthEpochDay(day)
        assertEquals(DateUtils.epochDayFromYmd(2027, 1, 1), monthStart)

        assertEquals("Today", DateUtils.formatRelativeDate(day, day, AppLanguage.EN))
        assertEquals("Leo", DateUtils.formatRelativeDate(day, day, AppLanguage.SW))
    }

    @Test
    fun ledgerCalculator_fifoOverdueAndSortingAndReports() {
        val today = DateUtils.epochDayFromYmd(2027, 1, 15)

        val alice = CustomerEntity(id = 1, name = "Alice", phone = "0711111111")
        val bob = CustomerEntity(id = 2, name = "Bob", phone = "0722222222")
        val carol = CustomerEntity(id = 3, name = "Carol", phone = "0733333333")

        val debts = listOf(
            // Bob has an overdue debt of 500 due Jan 10, plus upcoming 300 due Jan 20
            DebtEntity(id = 1, customerId = 2, amountCents = 50000L, item = "Unga", dateEpochDay = today - 10, dueDateEpochDay = today - 5),
            DebtEntity(id = 2, customerId = 2, amountCents = 30000L, item = "Sugar", dateEpochDay = today - 2, dueDateEpochDay = today + 5),
            // Alice has upcoming debt of 400 due Jan 22
            DebtEntity(id = 3, customerId = 1, amountCents = 40000L, item = "Milk", dateEpochDay = today - 1, dueDateEpochDay = today + 7),
            // Carol fully paid off
            DebtEntity(id = 4, customerId = 3, amountCents = 25000L, item = "Bread", dateEpochDay = today - 12, dueDateEpochDay = today - 6),
        )

        val payments = listOf(
            // Bob paid 200 this week (reduces oldest overdue debt from 500 to 300)
            PaymentEntity(id = 1, customerId = 2, amountCents = 20000L, note = "Cash", dateEpochDay = today - 1),
            // Carol paid 250 earlier this month (outside current week: today Jan 15 -> Mon Jan 11, so Jan 5 is month only)
            PaymentEntity(id = 2, customerId = 3, amountCents = 25000L, note = "M-Pesa", dateEpochDay = DateUtils.epochDayFromYmd(2027, 1, 5)),
        )

        val dashboard = LedgerCalculator.computeDashboard(
            customers = listOf(alice, bob, carol),
            debts = debts,
            payments = payments,
            todayEpochDay = today,
        )

        // Overdue customer (Bob) comes FIRST, then owing (Alice), then settled (Carol)
        assertEquals(listOf("Bob", "Alice", "Carol"), dashboard.customerSummaries.map { it.customer.name })

        // Totals: Bob owes 600 (300 overdue), Alice owes 400 (0 overdue), Carol owes 0
        assertEquals(100000L, dashboard.totalOwedCents)
        assertEquals(30000L, dashboard.totalOverdueCents)
        assertEquals(2, dashboard.owingCustomersCount)
        assertEquals(1, dashboard.overdueCustomersCount)

        // Reports
        assertEquals(20000L, dashboard.collectedThisWeekCents)
        assertEquals(45000L, dashboard.collectedThisMonthCents)
    }

    @Test
    fun reminderFormatter_buildsPoliteEnglishAndSwahiliMessages() {
        val due = DateUtils.epochDayFromYmd(2027, 1, 20)
        val en = ReminderFormatter.buildPoliteReminder("Mama Njeri", 35000L, due, AppLanguage.EN)
        val sw = ReminderFormatter.buildPoliteReminder("Mama Njeri", 35000L, due, AppLanguage.SW)

        assertTrue(en.contains("Mama Njeri"))
        assertTrue(en.contains("KSh 350"))
        assertTrue(en.contains("20 Jan 2027"))
        assertTrue(en.contains("Thank you"))
        assertFalse(en.contains("police", ignoreCase = true))
        assertFalse(en.contains("shame", ignoreCase = true))

        assertTrue(sw.contains("Mama Njeri"))
        assertTrue(sw.contains("KSh 350"))
        assertTrue(sw.contains("20 Jan 2027"))
        assertTrue(sw.contains("Asante"))
        assertFalse(sw.contains("polisi", ignoreCase = true))
    }
}
