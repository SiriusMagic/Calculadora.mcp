package com.zirakusa.calculadora.data

import android.content.Context
import androidx.core.content.edit
import com.zirakusa.calculadora.engine.Angle

/**
 * What the calculator remembers between visits, only on this phone: degrees or radians, and the expression on screen
 * (the draft), so turning the phone or coming back later finds it where it was. [draftDone]: the draft is a result of «=».
 */
interface CalcMemory {
    var angle: Angle
    var draft: String
    var draftDone: Boolean

    /** For tests and the floating window (which keeps nothing). */
    class InMemory(override var angle: Angle = Angle.DEG, override var draft: String = "", override var draftDone: Boolean = false) : CalcMemory
}

class PrefsCalcMemory(context: Context) : CalcMemory {
    private val prefs = context.getSharedPreferences("calculadora", Context.MODE_PRIVATE)
    override var angle: Angle
        get() = Angle.of(prefs.getString("angle", null)) ?: Angle.DEG
        set(value) = prefs.edit { putString("angle", value.name) }
    override var draft: String
        get() = prefs.getString("draft", null).orEmpty()
        set(value) = prefs.edit { putString("draft", value) }
    override var draftDone: Boolean
        get() = prefs.getBoolean("draft_done", false)
        set(value) = prefs.edit { putBoolean("draft_done", value) }
}

/** The units chosen for each row of the unit converter, by category, and the category last open. */
interface UnitChoices {
    fun units(category: String): List<String>?
    fun save(category: String, units: List<String>)
    var category: String?

    class InMemory : UnitChoices {
        private val map = mutableMapOf<String, List<String>>()
        override fun units(category: String) = map[category]
        override fun save(category: String, units: List<String>) { map[category] = units }
        override var category: String? = null
    }
}

class PrefsUnitChoices(context: Context) : UnitChoices {
    private val prefs = context.getSharedPreferences("units", Context.MODE_PRIVATE)
    override fun units(category: String) = prefs.getString("rows_$category", null)?.split('|')?.filter { it.isNotEmpty() }
    override fun save(category: String, units: List<String>) = prefs.edit { putString("rows_$category", units.joinToString("|")) }
    override var category: String?
        get() = prefs.getString("category", null)
        set(value) = prefs.edit { putString("category", value) }
}

/** Codes used last, newest first, at most [max] (the currency picker shows them on top). */
fun recentFirst(recent: List<String>, used: String, max: Int = 6) = (listOf(used) + recent.filter { it != used }).take(max)
