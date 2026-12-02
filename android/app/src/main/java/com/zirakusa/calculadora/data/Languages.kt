package com.zirakusa.calculadora.data

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import java.util.Locale

/**
 * «Ajustes › Idioma», as in Stone: the languages the calculator ships complete translations for (names in their own
 * language). Until the person picks one, the phone's language when it is here, else Spanish.
 */
object Languages {
    val all = listOf("es" to "Español", "en" to "English", "pt" to "Português", "fr" to "Français", "it" to "Italiano", "de" to "Deutsch")
    val codes = all.map { it.first }.toSet()

    /** [phone] when the app has it, else Spanish. */
    fun pick(saved: String?, phone: String?): String = saved?.takeIf { it in codes } ?: phone?.takeIf { it in codes } ?: "es"

    fun label(code: String) = all.firstOrNull { it.first == code }?.second.orEmpty()

    private fun prefs(context: Context) = context.getSharedPreferences("calculadora", Context.MODE_PRIVATE)

    fun current(context: Context): String = pick(runCatching { prefs(context).getString("language", null) }.getOrNull(),
        runCatching { android.content.res.Resources.getSystem().configuration.locales[0].language }.getOrNull())

    /** Saved at once (commit), because the screen is rebuilt right after with the new language. */
    fun choose(context: Context, code: String) { if (code in codes) prefs(context).edit(commit = true) { putString("language", code) } }

    /** [base] speaking the chosen language: used by the Activity and the floating window in attachBaseContext. */
    fun wrap(base: Context): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(current(base)))
        return base.createConfigurationContext(configuration)
    }
}
