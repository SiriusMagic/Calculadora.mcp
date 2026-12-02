package com.zirakusa.calculadora.data

import android.content.Context
import androidx.core.content.edit
import com.zirakusa.familia.Languages

/**
 * «Ajustes › Idioma» comes from the family module (Stone's list); the calculator ships all six languages. Used by the
 * Activity and the floating window in attachBaseContext.
 */
object AppLanguages {
    val codes = Languages.all.map { it.first }

    fun wrap(base: Context): Context { migrate(base); return Languages.wrap(base, codes) }

    /** Up to 0.8.0 the choice lived in the calculator's own preferences: it moves once to the family's. */
    private fun migrate(base: Context) {
        val old = base.getSharedPreferences("calculadora", Context.MODE_PRIVATE)
        val code = runCatching { old.getString("language", null) }.getOrNull() ?: return
        Languages.choose(base, code)
        old.edit(commit = true) { remove("language") }
    }
}
