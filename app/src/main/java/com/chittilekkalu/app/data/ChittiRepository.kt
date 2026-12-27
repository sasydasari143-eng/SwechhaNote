package com.chittilekkalu.app.data

import android.content.Context
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.TeluguCalendarHelper
import org.json.JSONArray
import org.json.JSONObject

class ChittiRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chitti_lekkalu_prefs", Context.MODE_PRIVATE)
    private val keyChittis = "saved_chittis_v1"
    private val keyInitialized = "initialized_sample_v1"

    fun loadAll(): List<ChittiItem> {
        val raw = prefs.getString(keyChittis, null)
        if (raw == null) {
            if (!prefs.getBoolean(keyInitialized, false)) {
                val sample = defaultSampleChittis()
                saveAll(sample)
                prefs.edit().putBoolean(keyInitialized, true).apply()
                return sample
            }
            return emptyList()
        }
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChittiItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val varArr = o.optJSONArray("variableMonthlyAmounts")
                val varList = mutableListOf<Double>()
                if (varArr != null) {
                    for (j in 0 until varArr.length()) {
                        varList.add(varArr.optDouble(j, 4000.0))
                    }
                }
                list.add(
                    ChittiItem(
                        id = o.optString("id"),
                        name = o.optString("name", "నా చిట్టి"),
                        colorKey = o.optString("colorKey", ChittiColor.EMERALD.key),
                        totalAmount = o.optDouble("totalAmount", 100000.0),
                        totalMonths = o.optInt("totalMonths", 20),
                        isLifted = o.optBoolean("isLifted", true),
                        liftedMonth = o.optInt("liftedMonth", 5),
                        payoutAmount = o.optDouble("payoutAmount", 82000.0),
                        isFixedPreLift = o.optBoolean("isFixedPreLift", true),
                        preLiftAmount = o.optDouble("preLiftAmount", 4000.0),
                        postLiftFixedAmount = o.optDouble("postLiftFixedAmount", 5500.0),
                        fixedStartsFromLiftedMonth = o.optBoolean("fixedStartsFromLiftedMonth", true),
                        variableMonthlyAmounts = varList,
                        startMonth = o.optInt("startMonth", TeluguCalendarHelper.currentMonth()),
                        startYear = o.optInt("startYear", TeluguCalendarHelper.currentYear()),
                        dueDay = o.optInt("dueDay", 10),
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

    fun saveAll(items: List<ChittiItem>) {
        val arr = JSONArray()
        for (item in items) {
            val o = JSONObject()
            o.put("id", item.id)
            o.put("name", item.name)
            o.put("colorKey", item.colorKey)
            o.put("totalAmount", item.totalAmount)
            o.put("totalMonths", item.totalMonths)
            o.put("isLifted", item.isLifted)
            o.put("liftedMonth", item.liftedMonth)
            o.put("payoutAmount", item.payoutAmount)
            o.put("isFixedPreLift", item.isFixedPreLift)
            o.put("preLiftAmount", item.preLiftAmount)
            o.put("postLiftFixedAmount", item.postLiftFixedAmount)
            o.put("fixedStartsFromLiftedMonth", item.fixedStartsFromLiftedMonth)
            val varArr = JSONArray()
            item.variableMonthlyAmounts.forEach { varArr.put(it) }
            o.put("variableMonthlyAmounts", varArr)
            o.put("startMonth", item.startMonth)
            o.put("startYear", item.startYear)
            o.put("dueDay", item.dueDay)
            o.put("reminderEnabled", item.reminderEnabled)
            o.put("notes", item.notes)
            o.put("createdAt", item.createdAt)
            arr.put(o)
        }
        prefs.edit().putString(keyChittis, arr.toString()).apply()
    }

    fun upsert(item: ChittiItem): List<ChittiItem> {
        val current = loadAll().toMutableList()
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx >= 0) current[idx] = item else current.add(0, item)
        saveAll(current)
        return current
    }

    fun delete(id: String): List<ChittiItem> {
        val updated = loadAll().filterNot { it.id == id }
        saveAll(updated)
        return updated
    }

    private fun defaultSampleChittis(): List<ChittiItem> {
        val (sm, sy) = TeluguCalendarHelper.addMonths(
            TeluguCalendarHelper.currentMonth(),
            TeluguCalendarHelper.currentYear(),
            -5
        )
        return listOf(
            ChittiItem(
                name = "ఇంటి చిట్టి (నమూనా)",
                colorKey = ChittiColor.EMERALD.key,
                totalAmount = 100000.0,
                totalMonths = 20,
                isLifted = true,
                liftedMonth = 5,
                payoutAmount = 82000.0,
                isFixedPreLift = true,
                preLiftAmount = 4000.0,
                postLiftFixedAmount = 5500.0,
                fixedStartsFromLiftedMonth = true,
                startMonth = sm,
                startYear = sy,
                dueDay = 10,
                reminderEnabled = true,
                notes = "20 నెలల చిట్టి — ప్రతి నెల 10వ తేదీ కట్టాలి"
            )
        )
    }
}
