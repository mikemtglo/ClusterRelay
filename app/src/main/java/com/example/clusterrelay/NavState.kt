package com.example.clusterrelay

import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArrayList

/** Shared state between the notification listener and the car app (same process). */
object NavState {
    @Volatile var active = false
    @Volatile var title = ""
    @Volatile var text = ""
    @Volatile var sub = ""
    @Volatile var lastRaw = "(no Google Maps notification seen yet)"
    @Volatile var carStatus = "Car app not started yet"

    private val main = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    fun addListener(l: () -> Unit) { listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }

    fun update(active: Boolean, title: String, text: String, sub: String, raw: String) {
        this.active = active
        this.title = title
        this.text = text
        this.sub = sub
        if (raw.isNotEmpty()) lastRaw = raw
        main.post { listeners.forEach { it() } }
    }
}
