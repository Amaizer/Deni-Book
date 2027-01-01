package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val version: Int = CURRENT_VERSION,
    val exportedAtMillis: Long,
    val customers: List<CustomerEntity>,
    val debts: List<DebtEntity>,
    val payments: List<PaymentEntity>,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

object BackupSerializer {

    fun toJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "Deni Book")
        root.put("version", payload.version)
        root.put("exportedAtMillis", payload.exportedAtMillis)

        val customersArray = JSONArray()
        for (c in payload.customers) {
            customersArray.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("notes", c.notes)
                    put("createdAt", c.createdAt)
                }
            )
        }
        root.put("customers", customersArray)

        val debtsArray = JSONArray()
        for (d in payload.debts) {
            debtsArray.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("customerId", d.customerId)
                    put("amountCents", d.amountCents)
                    put("item", d.item)
                    put("dateEpochDay", d.dateEpochDay)
                    put("dueDateEpochDay", d.dueDateEpochDay)
                    put("createdAt", d.createdAt)
                }
            )
        }
        root.put("debts", debtsArray)

        val paymentsArray = JSONArray()
        for (p in payload.payments) {
            paymentsArray.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("customerId", p.customerId)
                    put("amountCents", p.amountCents)
                    put("note", p.note)
                    put("dateEpochDay", p.dateEpochDay)
                    put("createdAt", p.createdAt)
                }
            )
        }
        root.put("payments", paymentsArray)

        return root.toString(2)
    }

    fun fromJson(json: String): Result<BackupPayload> = runCatching {
        require(json.isNotBlank()) { "Empty backup file" }
        val root = JSONObject(json)
        val version = root.optInt("version", 1)
        require(root.has("customers") && root.has("debts") && root.has("payments")) {
            "Missing required backup sections"
        }

        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

        val customersJson = root.getJSONArray("customers")
        val customers = mutableListOf<CustomerEntity>()
        val validCustomerIds = mutableSetOf<Long>()
        for (i in 0 until customersJson.length()) {
            val obj = customersJson.getJSONObject(i)
            val id = obj.getLong("id")
            val name = obj.getString("name").trim()
            require(name.isNotEmpty()) { "Customer name cannot be empty" }
            customers.add(
                CustomerEntity(
                    id = id,
                    name = name,
                    phone = obj.optString("phone", ""),
                    notes = obj.optString("notes", ""),
                    createdAt = obj.optLong("createdAt", exportedAt),
                )
            )
            validCustomerIds.add(id)
        }

        val debtsJson = root.getJSONArray("debts")
        val debts = mutableListOf<DebtEntity>()
        for (i in 0 until debtsJson.length()) {
            val obj = debtsJson.getJSONObject(i)
            val customerId = obj.getLong("customerId")
            require(customerId in validCustomerIds) { "Debt references missing customer" }
            val amountCents = obj.getLong("amountCents")
            require(amountCents > 0L) { "Debt amount must be positive" }
            debts.add(
                DebtEntity(
                    id = obj.getLong("id"),
                    customerId = customerId,
                    amountCents = amountCents,
                    item = obj.optString("item", ""),
                    dateEpochDay = obj.getLong("dateEpochDay"),
                    dueDateEpochDay = obj.getLong("dueDateEpochDay"),
                    createdAt = obj.optLong("createdAt", exportedAt),
                )
            )
        }

        val paymentsJson = root.getJSONArray("payments")
        val payments = mutableListOf<PaymentEntity>()
        for (i in 0 until paymentsJson.length()) {
            val obj = paymentsJson.getJSONObject(i)
            val customerId = obj.getLong("customerId")
            require(customerId in validCustomerIds) { "Payment references missing customer" }
            val amountCents = obj.getLong("amountCents")
            require(amountCents > 0L) { "Payment amount must be positive" }
            payments.add(
                PaymentEntity(
                    id = obj.getLong("id"),
                    customerId = customerId,
                    amountCents = amountCents,
                    note = obj.optString("note", ""),
                    dateEpochDay = obj.getLong("dateEpochDay"),
                    createdAt = obj.optLong("createdAt", exportedAt),
                )
            )
        }

        BackupPayload(
            version = version,
            exportedAtMillis = exportedAt,
            customers = customers,
            debts = debts,
            payments = payments,
        )
    }
}
