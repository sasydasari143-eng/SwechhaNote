package com.chittilekkalu.app.data

import android.content.Context
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.model.TeluguCalendarHelper
import org.json.JSONArray
import org.json.JSONObject

class EmiRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chitti_lekkalu_prefs", Context.MODE_PRIVATE)
    private val keyEmis = "saved_emis_v1"
    private val keyInit = "initialized_emi_sample_v1"

    fun loadAll(): List<EmiItem> {
        val raw = prefs.getString(keyEmis, null)
        if (raw == null) {
            if (!prefs.getBoolean(keyInit, false)) {
                val sample = defaultSampleEmis()
                saveAll(sample)
                prefs.edit().putBoolean(keyInit, true).apply()
                return sample
            }
            return emptyList()
        }
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<EmiItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    EmiItem(
                        id = o.optString("id"),
                        name = o.optString("name", "నా లోన్"),
                        colorKey = o.optString("colorKey", ChittiColor.ROYAL_BLUE.key),
                        loanAmount = o.optDouble("loanAmount", 300000.0),
                        annualInterestRate = o.optDouble("annualInterestRate", 12.0),
                        tenureMonths = o.optInt("tenureMonths", 36),
                        startMonth = o.optInt("startMonth", TeluguCalendarHelper.currentMonth()),
                        startYear = o.optInt("startYear", TeluguCalendarHelper.currentYear()),
                        dueDay = o.optInt("dueDay", 5),
                        reminderEnabled = o.optBoolean("reminderEnabled", true),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveAll(items: List<EmiItem>) {
        val arr = JSONArray()
        for (item in items) {
            val o = JSONObject()
            o.put("id", item.id)
            o.put("name", item.name)
            o.put("colorKey", item.colorKey)
            o.put("loanAmount", item.loanAmount)
            o.put("annualInterestRate", item.annualInterestRate)
            o.put("tenureMonths", item.tenureMonths)
            o.put("startMonth", item.startMonth)
            o.put("startYear", item.startYear)
            o.put("dueDay", item.dueDay)
            o.put("reminderEnabled", item.reminderEnabled)
            o.put("notes", item.notes)
            o.put("createdAt", item.createdAt)
            arr.put(o)
        }
        prefs.edit().putString(keyEmis, arr.toString()).apply()
    }

    fun upsert(item: EmiItem): List<EmiItem> {
        val current = loadAll().toMutableList()
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx >= 0) current[idx] = item else current.add(0, item)
        saveAll(current)
        return current
    }

    fun delete(id: String): List<EmiItem> {
        val updated = loadAll().filterNot { it.id == id }
        saveAll(updated)
        return updated
    }

    private fun defaultSampleEmis(): List<EmiItem> {
        val (sm, sy) = TeluguCalendarHelper.addMonths(
            TeluguCalendarHelper.currentMonth(),
            TeluguCalendarHelper.currentYear(),
            -6
        )
        return listOf(
            EmiItem(
                name = "పర్సనల్ లోన్ (నమూనా)",
                colorKey = ChittiColor.ROYAL_BLUE.key,
                loanAmount = 300000.0,
                annualInterestRate = 12.0,
                tenureMonths = 36,
                startMonth = sm,
                startYear = sy,
                dueDay = 5,
                reminderEnabled = true,
                notes = "ప్రతి నెల 5వ తేదీ EMI"
            )
        )
    }
}
