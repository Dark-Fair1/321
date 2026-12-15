package com.astra.assistant

import android.content.Context

// Память Астры: помнит Амира, его брата Загира и недавний разговор.
class Memory(context: Context) {
    private val prefs = context.getSharedPreferences("astra_memory", Context.MODE_PRIVATE)

    fun rememberFact(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun recall(key: String, def: String = ""): String =
        prefs.getString(key, def) ?: def

    fun addToHistory(role: String, text: String) {
        val line = "$role: ${text.trim()}\n"
        val old = recall("history")
        prefs.edit().putString("history", (old + line).takeLast(4000)).apply()
    }

    fun history(): String = recall("history")

    fun lastTopic(topic: String) = rememberFact("last_topic", topic)

    fun firstLaunchDone() {
        if (recall("greeted").isBlank()) rememberFact("greeted", "yes")
    }
}
