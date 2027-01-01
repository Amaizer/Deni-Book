package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class DeniBookRepository(private val db: DeniBookDatabase) {
    private val customerDao = db.customerDao()
    private val debtDao = db.debtDao()
    private val paymentDao = db.paymentDao()

    val customers: Flow<List<CustomerEntity>> = customerDao.observeAll()
    val debts: Flow<List<DebtEntity>> = debtDao.observeAll()
    val payments: Flow<List<PaymentEntity>> = paymentDao.observeAll()

    suspend fun addCustomer(name: String, phone: String, notes: String): Long {
        return customerDao.insert(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim(),
                notes = notes.trim(),
            )
        )
    }

    suspend fun updateCustomer(customer: CustomerEntity, name: String, phone: String, notes: String) {
        customerDao.update(
            customer.copy(
                name = name.trim(),
                phone = phone.trim(),
                notes = notes.trim(),
            )
        )
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        customerDao.delete(customer)
    }

    suspend fun addDebt(
        customerId: Long,
        amountCents: Long,
        item: String,
        dateEpochDay: Long,
        dueDateEpochDay: Long,
    ): Long {
        require(amountCents > 0L) { "Debt amount must be greater than zero" }
        return debtDao.insert(
            DebtEntity(
                customerId = customerId,
                amountCents = amountCents,
                item = item.trim(),
                dateEpochDay = dateEpochDay,
                dueDateEpochDay = dueDateEpochDay,
            )
        )
    }

    suspend fun deleteDebt(debt: DebtEntity) {
        debtDao.delete(debt)
    }

    suspend fun addPayment(
        customerId: Long,
        amountCents: Long,
        note: String,
        dateEpochDay: Long,
    ): Long {
        require(amountCents > 0L) { "Payment amount must be greater than zero" }
        return paymentDao.insert(
            PaymentEntity(
                customerId = customerId,
                amountCents = amountCents,
                note = note.trim(),
                dateEpochDay = dateEpochDay,
            )
        )
    }

    suspend fun deletePayment(payment: PaymentEntity) {
        paymentDao.delete(payment)
    }

    suspend fun createBackupPayload(): BackupPayload {
        return BackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            customers = customerDao.getAll(),
            debts = debtDao.getAll(),
            payments = paymentDao.getAll(),
        )
    }

    suspend fun restoreFromBackup(payload: BackupPayload) {
        db.withTransaction {
            paymentDao.deleteAll()
            debtDao.deleteAll()
            customerDao.deleteAll()
            customerDao.insertAll(payload.customers)
            debtDao.insertAll(payload.debts)
            paymentDao.insertAll(payload.payments)
        }
    }
}
