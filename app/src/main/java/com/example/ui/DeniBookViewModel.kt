package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.BackupPayload
import com.example.data.BackupSerializer
import com.example.data.CustomerEntity
import com.example.data.DebtEntity
import com.example.data.DeniBookDatabase
import com.example.data.DeniBookRepository
import com.example.data.PaymentEntity
import com.example.domain.CustomerSummary
import com.example.domain.DashboardSummary
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HomeFilter {
    ALL,
    OVERDUE,
    OWING,
}

sealed interface UiMessage {
    data class Text(val value: String) : UiMessage
}

data class DeniBookUiState(
    val isLoading: Boolean = true,
    val language: AppLanguage = AppLanguage.EN,
    val hasSeenGuide: Boolean = false,
    val lastBackupMillis: Long = 0L,
    val todayEpochDay: Long = DateUtils.todayEpochDay(),
    val dashboard: DashboardSummary = DashboardSummary(
        totalOwedCents = 0L,
        totalOverdueCents = 0L,
        owingCustomersCount = 0,
        overdueCustomersCount = 0,
        collectedThisWeekCents = 0L,
        collectedThisMonthCents = 0L,
        customerSummaries = emptyList(),
        recentPayments = emptyList(),
    ),
    val searchQuery: String = "",
    val activeFilter: HomeFilter = HomeFilter.ALL,
    val pendingRestorePayload: BackupPayload? = null,
) {
    val filteredCustomers: List<CustomerSummary>
        get() {
            val query = searchQuery.trim().lowercase()
            return dashboard.customerSummaries.filter { summary ->
                val matchesFilter = when (activeFilter) {
                    HomeFilter.ALL -> true
                    HomeFilter.OVERDUE -> summary.isOverdue
                    HomeFilter.OWING -> summary.balanceCents > 0L
                }
                val matchesQuery = query.isEmpty() ||
                    summary.customer.name.lowercase().contains(query) ||
                    summary.customer.phone.contains(query)
                matchesFilter && matchesQuery
            }
        }

    val shouldShowBackupBanner: Boolean
        get() {
            if (dashboard.customerSummaries.isEmpty()) return false
            if (lastBackupMillis <= 0L) return true
            val sevenDaysMs = 7L * 86_400_000L
            return (System.currentTimeMillis() - lastBackupMillis) >= sevenDaysMs
        }
}

class DeniBookViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: DeniBookRepository = DeniBookRepository(DeniBookDatabase.getInstance(application)),
    private val prefs: AppPreferences = AppPreferences(application),
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(HomeFilter.ALL)
    private val _pendingRestore = MutableStateFlow<BackupPayload?>(null)
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    val todayEpochDay: StateFlow<Long> = MutableStateFlow(DateUtils.todayEpochDay()).asStateFlow()

    private val currentStrings: AppStrings
        get() = stringsFor(prefs.language.value)

    private data class DataBundle(
        val customers: List<CustomerEntity>,
        val debts: List<DebtEntity>,
        val payments: List<PaymentEntity>,
    )

    private data class PrefBundle(
        val language: AppLanguage,
        val hasSeenGuide: Boolean,
        val lastBackupMillis: Long,
    )

    private data class FilterBundle(
        val searchQuery: String,
        val activeFilter: HomeFilter,
        val pendingRestore: BackupPayload?,
    )

    private val dataFlow = combine(
        repository.customers,
        repository.debts,
        repository.payments,
    ) { customers, debts, payments ->
        DataBundle(customers, debts, payments)
    }

    private val prefFlow = combine(
        prefs.language,
        prefs.hasSeenGuide,
        prefs.lastBackupMillis,
    ) { lang, seen, backup ->
        PrefBundle(lang, seen, backup)
    }

    private val filterFlow = combine(
        _searchQuery,
        _activeFilter,
        _pendingRestore,
    ) { q, filter, pending ->
        FilterBundle(q, filter, pending)
    }

    val uiState: StateFlow<DeniBookUiState> = combine(
        dataFlow,
        prefFlow,
        filterFlow,
    ) { data, pref, filter ->
        val today = DateUtils.todayEpochDay()
        val dashboard = LedgerCalculator.computeDashboard(
            customers = data.customers,
            debts = data.debts,
            payments = data.payments,
            todayEpochDay = today,
        )
        DeniBookUiState(
            isLoading = false,
            language = pref.language,
            hasSeenGuide = pref.hasSeenGuide,
            lastBackupMillis = pref.lastBackupMillis,
            todayEpochDay = today,
            dashboard = dashboard,
            searchQuery = filter.searchQuery,
            activeFilter = filter.activeFilter,
            pendingRestorePayload = filter.pendingRestore,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeniBookUiState(
            isLoading = true,
            language = prefs.language.value,
            hasSeenGuide = prefs.hasSeenGuide.value,
            lastBackupMillis = prefs.lastBackupMillis.value,
        ),
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setActiveFilter(filter: HomeFilter) {
        _activeFilter.value = filter
    }

    fun setLanguage(language: AppLanguage) {
        prefs.setLanguage(language)
    }

    fun markGuideSeen() {
        prefs.markGuideSeen()
    }

    fun addCustomer(name: String, phone: String, notes: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.addCustomer(name, phone, notes)
            _messages.tryEmit(UiMessage.Text(currentStrings.customerSavedMsg))
            onCreated(id)
        }
    }

    fun updateCustomer(customer: CustomerEntity, name: String, phone: String, notes: String) {
        viewModelScope.launch {
            repository.updateCustomer(customer, name, phone, notes)
            _messages.tryEmit(UiMessage.Text(currentStrings.customerSavedMsg))
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _messages.tryEmit(UiMessage.Text(currentStrings.customerDeletedMsg))
            onDeleted()
        }
    }

    fun addDebt(
        customerId: Long,
        amountCents: Long,
        item: String,
        dateEpochDay: Long,
        dueDateEpochDay: Long,
    ) {
        if (amountCents <= 0L) {
            _messages.tryEmit(UiMessage.Text(currentStrings.errorAmountInvalid))
            return
        }
        viewModelScope.launch {
            val cleanItem = item.trim().ifEmpty { currentStrings.defaultDebtItem }
            repository.addDebt(customerId, amountCents, cleanItem, dateEpochDay, dueDateEpochDay)
            _messages.tryEmit(UiMessage.Text(currentStrings.debtAddedMsg))
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
            _messages.tryEmit(UiMessage.Text(currentStrings.debtDeletedMsg))
        }
    }

    fun addPayment(
        customerId: Long,
        amountCents: Long,
        currentBalanceCents: Long,
        note: String,
        dateEpochDay: Long,
    ): Boolean {
        if (amountCents <= 0L) {
            _messages.tryEmit(UiMessage.Text(currentStrings.errorAmountInvalid))
            return false
        }
        if (amountCents > currentBalanceCents) {
            _messages.tryEmit(
                UiMessage.Text(
                    currentStrings.errorOverpayment(
                        com.example.domain.MoneyUtils.formatKsh(currentBalanceCents)
                    )
                )
            )
            return false
        }
        viewModelScope.launch {
            val cleanNote = note.trim().ifEmpty { currentStrings.defaultPaymentNote }
            repository.addPayment(customerId, amountCents, cleanNote, dateEpochDay)
            _messages.tryEmit(UiMessage.Text(currentStrings.paymentAddedMsg))
        }
        return true
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
            _messages.tryEmit(UiMessage.Text(currentStrings.paymentDeletedMsg))
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = repository.createBackupPayload()
                    val json = BackupSerializer.toJson(payload)
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Cannot open output stream")
                }.isSuccess
            }
            if (ok) {
                prefs.recordBackupTimestamp()
                _messages.tryEmit(UiMessage.Text(currentStrings.backupExportedSuccess))
            } else {
                _messages.tryEmit(UiMessage.Text(currentStrings.backupExportFailed))
            }
        }
    }

    fun inspectBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val content = resolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Cannot open input stream")
                    BackupSerializer.fromJson(content).getOrThrow()
                }
            }
            parsed.onSuccess { payload ->
                _pendingRestore.value = payload
            }.onFailure {
                _messages.tryEmit(UiMessage.Text(currentStrings.backupImportInvalid))
            }
        }
    }

    fun dismissPendingRestore() {
        _pendingRestore.value = null
    }

    fun confirmPendingRestore() {
        val payload = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            repository.restoreFromBackup(payload)
            _messages.tryEmit(
                UiMessage.Text(currentStrings.backupImportSuccess(payload.customers.size))
            )
        }
    }

    fun showMessage(text: String) {
        _messages.tryEmit(UiMessage.Text(text))
    }
}
