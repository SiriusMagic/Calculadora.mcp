package com.zirakusa.calculadora.data

import android.content.Context
import androidx.core.content.edit

/** Small texts kept by key: what waits for the person's answer to Arka. */
interface KeyValues { fun get(key: String): String?; fun put(key: String, value: String?) }

/** In memory, for tests and previews. */
class MapValues : KeyValues {
    private val map = HashMap<String, String>()
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String?) { if (value == null) map -= key else map[key] = value }
}

/** In the app's private storage, out of backups. */
class SharedValues(context: Context) : KeyValues {
    private val prefs = context.applicationContext.getSharedPreferences("arka", Context.MODE_PRIVATE)
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String?) = prefs.edit(commit = true) { if (value == null) remove(key) else putString(key, value) }
}
