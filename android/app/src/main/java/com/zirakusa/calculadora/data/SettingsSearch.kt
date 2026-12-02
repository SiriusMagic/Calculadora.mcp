package com.zirakusa.calculadora.data

import java.text.Normalizer

/**
 * The search bar of Ajustes: a setting shows when every word typed appears in its title or its keywords, without
 * minding capitals or accents («idióma», «IDIOMA» and «idioma» are the same). Pure: no Android.
 */
object SettingsSearch {
    const val MAX_LENGTH = 60

    fun normalize(text: String): String = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").trim()

    fun matches(query: String, vararg texts: String): Boolean {
        val words = normalize(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val haystack = texts.joinToString(" ") { normalize(it) }
        return words.all { it in haystack }
    }
}
