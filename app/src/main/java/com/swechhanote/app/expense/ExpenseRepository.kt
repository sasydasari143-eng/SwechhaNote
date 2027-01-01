package com.swechhanote.app.expense

import android.content.Context
import com.swechhanote.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ExpenseRepository(context: Context) {

    private val appContext = context.applicationContext
    private val file = File(appContext.filesDir, "swechha_expenses_db.json")
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val _expenses = MutableStateFlow<List<ExpenseTransaction>>(emptyList())
    val expenses: StateFlow<List<ExpenseTransaction>> = _expenses.asStateFlow()

    init {
        _expenses.value = loadSync()
    }

    fun loadSync(): List<ExpenseTransaction> {
        return try {
            if (!file.exists()) {
                emptyList()
            } else {
                val raw = file.readText(Charsets.UTF_8)
                if (raw.isBlank()) emptyList()
                else json.decodeFromString<List<ExpenseTransaction>>(raw)
                    .sortedByDescending { it.timestampMillis }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveSync(list: List<ExpenseTransaction>) {
        try {
            file.writeText(json.encodeToString(list), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    suspend fun addOrUpdate(tx: ExpenseTransaction) {
        val merged = (listOf(tx) + _expenses.value.filterNot { it.id == tx.id })
            .sortedByDescending { it.timestampMillis }
        _expenses.value = merged
        withContext(Dispatchers.IO) { saveSync(merged) }
        WidgetUpdater.updateAll(appContext)
    }

    suspend fun mergeBatch(items: List<ExpenseTransaction>): List<ExpenseTransaction> {
        val byId = _expenses.value.associateBy { it.id }.toMutableMap()
        val newlyAdded = mutableListOf<ExpenseTransaction>()
        items.forEach { item ->
            if (!byId.containsKey(item.id)) {
                byId[item.id] = item
                newlyAdded.add(item)
            }
        }
        val sorted = byId.values.sortedByDescending { it.timestampMillis }
        _expenses.value = sorted
        withContext(Dispatchers.IO) { saveSync(sorted) }
        WidgetUpdater.updateAll(appContext)
        return newlyAdded
    }

    suspend fun delete(id: String) {
        val updated = _expenses.value.filterNot { it.id == id }
        _expenses.value = updated
        withContext(Dispatchers.IO) { saveSync(updated) }
        WidgetUpdater.updateAll(appContext)
    }

    suspend fun replaceAllFromCloud(items: List<ExpenseTransaction>) {
        val sorted = items.sortedByDescending { it.timestampMillis }
        _expenses.value = sorted
        withContext(Dispatchers.IO) { saveSync(sorted) }
        WidgetUpdater.updateAll(appContext)
    }
}