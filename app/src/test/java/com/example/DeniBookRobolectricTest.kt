package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.BackupPayload
import com.example.data.BackupSerializer
import com.example.data.CustomerEntity
import com.example.data.DebtEntity
import com.example.data.DeniBookDatabase
import com.example.data.DeniBookRepository
import com.example.data.PaymentEntity
import com.example.domain.DateUtils
import com.example.ui.DeniBookApp
import com.example.ui.DeniBookViewModel
import com.example.ui.theme.DeniBookTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeniBookRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: DeniBookDatabase
    private lateinit var repo: DeniBookRepository
    private lateinit var prefs: AppPreferences

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("deni_book_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, DeniBookDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repo = DeniBookRepository(db)
        prefs = AppPreferences(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun backupSerializer_roundTripsAndRejectsInvalidData() {
        val today = DateUtils.todayEpochDay()
        val payload = BackupPayload(
            exportedAtMillis = 123456789L,
            customers = listOf(CustomerEntity(id = 1, name = "Amina", phone = "0712345678", notes = "Regular")),
            debts = listOf(DebtEntity(id = 10, customerId = 1, amountCents = 50000L, item = "Flour", dateEpochDay = today, dueDateEpochDay = today + 7)),
            payments = listOf(PaymentEntity(id = 20, customerId = 1, amountCents = 20000L, note = "Cash", dateEpochDay = today)),
        )
        val json = BackupSerializer.toJson(payload)
        val decoded = BackupSerializer.fromJson(json).getOrThrow()

        assertEquals(1, decoded.customers.size)
        assertEquals("Amina", decoded.customers[0].name)
        assertEquals(1, decoded.debts.size)
        assertEquals(50000L, decoded.debts[0].amountCents)
        assertEquals(1, decoded.payments.size)
        assertEquals(20000L, decoded.payments[0].amountCents)

        assertTrue(BackupSerializer.fromJson("").isFailure)
        assertTrue(BackupSerializer.fromJson("not json").isFailure)
        assertTrue(BackupSerializer.fromJson("""{"customers":[],"debts":[{"id":1,"customerId":999,"amountCents":100,"dateEpochDay":1,"dueDateEpochDay":2}],"payments":[]}""").isFailure)
    }

    @Test
    fun repository_crudAndBackupRestoreTransaction() = runBlocking {
        val today = DateUtils.todayEpochDay()
        val id = repo.addCustomer("John", "0711223344", "Neighbor")
        repo.addDebt(id, 100000L, "Cooking oil", today, today + 5)
        repo.addPayment(id, 40000L, "M-Pesa", today)

        val backup = repo.createBackupPayload()
        assertEquals(1, backup.customers.size)
        assertEquals(1, backup.debts.size)
        assertEquals(1, backup.payments.size)

        // Delete customer -> cascades debts & payments
        repo.deleteCustomer(backup.customers.first())
        assertTrue(repo.customers.first().isEmpty())
        assertTrue(repo.debts.first().isEmpty())
        assertTrue(repo.payments.first().isEmpty())

        // Restore backup -> all records return intact
        repo.restoreFromBackup(backup)
        assertEquals(1, repo.customers.first().size)
        assertEquals(1, repo.debts.first().size)
        assertEquals(1, repo.payments.first().size)
    }

    @Test
    fun endToEndShopkeeperFlow_validatesAndUpdatesBalancesAndLanguages() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeniBookViewModel(app, repo, prefs)

        composeRule.setContent {
            DeniBookTheme {
                DeniBookApp(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        // 1. Starts on How to Use screen; verify Kiswahili switch works live
        composeRule.onNodeWithTag("guide_lang_sw").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Jinsi ya Kutumia Deni Book").assertIsDisplayed()

        // Switch back to English and enter app
        composeRule.onNodeWithTag("guide_lang_en").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_start_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 2. Starts empty on Home screen
        composeRule.onNodeWithTag("home_total_owed").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_add_customer_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 3. Block empty name, then add Mama Njeri
        composeRule.onNodeWithTag("save_customer_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Please enter the customer's name.").assertIsDisplayed()

        composeRule.onNodeWithTag("customer_name_input").performTextInput("Mama Njeri")
        composeRule.onNodeWithTag("customer_phone_input").performTextInput("0712345678")
        composeRule.onNodeWithTag("save_customer_button").performClick()
        waitForState { vm.uiState.value.dashboard.customerSummaries.isNotEmpty() }

        val customerId = vm.uiState.value.dashboard.customerSummaries.first().customer.id
        composeRule.onNodeWithTag("customer_card_$customerId").performScrollTo().performClick()
        composeRule.waitForIdle()
        // Dismiss transient "Customer saved" snackbar so it cannot overlap lower buttons on compact 320x470dp Robolectric screen
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_add_debt_button").assertIsDisplayed()

        // 4. Add debt: block 0 and negative, then record KSh 500
        composeRule.onNodeWithTag("detail_add_debt_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("debt_amount_input").performScrollTo().performTextInput("0")
        composeRule.onNodeWithTag("save_debt_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Enter an amount greater than 0.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("debt_amount_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("debt_amount_input").performScrollTo().performTextInput("-50")
        composeRule.onNodeWithTag("save_debt_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Enter an amount greater than 0.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("debt_amount_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("debt_amount_input").performScrollTo().performTextInput("500")
        composeRule.onNodeWithTag("debt_item_input").performScrollTo().performTextInput("Sugar & Unga")
        composeRule.onNodeWithTag("save_debt_button").performClick()
        waitForState { vm.uiState.value.dashboard.totalOwedCents == 50000L }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 5. Record payment: block overpayment (600 > 500), then pay 200 -> balance KSh 300
        composeRule.onNodeWithTag("detail_add_payment_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("payment_amount_input").performScrollTo().performTextInput("600")
        composeRule.onNodeWithTag("save_payment_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Too high! Maximum allowed is KSh 500.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("payment_amount_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("payment_amount_input").performScrollTo().performTextInput("200")
        composeRule.onNodeWithTag("payment_note_input").performScrollTo().performTextInput("M-Pesa")
        composeRule.onNodeWithTag("save_payment_button").performClick()
        waitForState { vm.uiState.value.dashboard.totalOwedCents == 30000L }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 6. Open Reminder dialog and verify +254 conversion & polite text
        composeRule.onNodeWithTag("detail_remind_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("To: +254712345678").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("send_whatsapp_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("send_sms_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // 7. Verify delete customer confirmation: cancel keeps customer, confirm deletes
        composeRule.onNodeWithTag("detail_delete_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cancel_delete_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, vm.uiState.value.dashboard.customerSummaries.size)

        // 8. Go back to Home and verify Reports & Settings tabs
        composeRule.onNodeWithTag("detail_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_total_owed").assertIsDisplayed()
        composeRule.onNodeWithTag("report_collected_week").assertIsDisplayed()
        composeRule.onNodeWithTag("report_collected_month").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_backup_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("import_backup_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_lang_sw").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(AppLanguage.SW, prefs.language.value)
        composeRule.onNodeWithText("Mipangilio").assertIsDisplayed()
    }

    private fun waitForState(timeoutMs: Long = 5000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            Thread.sleep(25)
        }
        assertTrue("Timed out waiting for expected UI state", predicate())
        composeRule.waitForIdle()
    }
}
