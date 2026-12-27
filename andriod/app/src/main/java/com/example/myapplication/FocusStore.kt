package com.example.myapplication// Keep your "package ..." line here
import android.content.Context
import java.time.LocalDate

class FocusStore(context: Context) {
    private val prefs = context.getSharedPreferences("focus", Context.MODE_PRIVATE)

    var code: String
        get() = prefs.getString("code", "").orEmpty()
        set(v) = prefs.edit().putString("code", v).apply()

    var delaySeconds: Int
        get() = prefs.getInt("delay", 45)
        set(v) = prefs.edit().putInt("delay", v).apply()

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(v) = prefs.edit().putBoolean("enabled", v).apply()

    var dndOn: Boolean
        get() = prefs.getBoolean("dndOn", false)
        set(v) = prefs.edit().putBoolean("dndOn", v).apply()

    var pausedUntil: Long
        get() = prefs.getLong("pausedUntil", 0)
        set(v) = prefs.edit().putLong("pausedUntil", v).apply()

    val isPaused get() = System.currentTimeMillis() < pausedUntil

    fun addFocusTime(millis: Long) {
        val key = "day_${LocalDate.now()}"
        prefs.edit().putLong(key, prefs.getLong(key, 0) + millis).apply()
    }

    // Minutes of focus for the last 7 days, newest first
    fun history(): List<Pair<String, Long>> = (0L..6L).map {
        val day = LocalDate.now().minusDays(it)
        day.toString() to prefs.getLong("day_$day", 0) / 60_000
    }
}