package com.zirakusa.calculadora.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.content.edit
import androidx.core.net.toUri
import com.zirakusa.calculadora.engine.CableMeasurement
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.WeightUnit
import org.json.JSONArray
import org.json.JSONObject

/** Metros de cable por peso: the saved cables and the saved measurements (newest first), only on this phone. */
interface CableStore {
    fun profiles(): List<CableProfile>
    fun saveProfiles(list: List<CableProfile>)
    fun history(): List<CableMeasurement>
    fun saveHistory(list: List<CableMeasurement>)

    /** Stored as JSON (short keys), newest first. */
    companion object {
        fun serializeProfiles(list: List<CableProfile>): String = JSONArray(list.take(CableWeight.MAX_PROFILES).map {
            JSONObject().put("id", it.id).put("b", it.brand).put("m", it.model).put("w", it.perMeter).put("u", it.unit.key)
        }).toString()

        fun parseProfiles(text: String?): List<CableProfile> = runCatching {
            val a = JSONArray(text ?: "[]")
            (0 until a.length()).map { a.getJSONObject(it) }.map {
                CableProfile(it.getString("id"), it.getString("b"), it.optString("m"), it.getDouble("w"), WeightUnit.of(it.optString("u")) ?: WeightUnit.LB)
            }
        }.getOrDefault(emptyList())

        fun serializeHistory(list: List<CableMeasurement>): String = JSONArray(list.take(CableWeight.MAX_HISTORY).map {
            JSONObject().put("t", it.at).put("b", it.brand).put("m", it.model).put("w", it.total).put("r", it.tare)
                .put("u", it.unit.key).put("p", it.perMeter).put("x", it.meters)
        }).toString()

        fun parseHistory(text: String?): List<CableMeasurement> = runCatching {
            val a = JSONArray(text ?: "[]")
            (0 until a.length()).map { a.getJSONObject(it) }.map {
                CableMeasurement(it.getLong("t"), it.getString("b"), it.optString("m"), it.getDouble("w"), it.optDouble("r", 0.0),
                    WeightUnit.of(it.optString("u")) ?: WeightUnit.LB, it.getDouble("p"), it.getDouble("x"))
            }
        }.getOrDefault(emptyList())
    }

    /** In memory (tests and previews). */
    class Memory(var p: List<CableProfile> = emptyList(), var h: List<CableMeasurement> = emptyList()) : CableStore {
        override fun profiles() = p
        override fun saveProfiles(list: List<CableProfile>) { p = list }
        override fun history() = h
        override fun saveHistory(list: List<CableMeasurement>) { h = list }
    }
}

class PrefsCableStore(context: Context) : CableStore {
    private val prefs = context.getSharedPreferences("calculadora", Context.MODE_PRIVATE)
    override fun profiles() = CableStore.parseProfiles(prefs.getString("cable_profiles", null))
    override fun saveProfiles(list: List<CableProfile>) = prefs.edit { putString("cable_profiles", CableStore.serializeProfiles(list)) }
    override fun history() = CableStore.parseHistory(prefs.getString("cable_history", null))
    override fun saveHistory(list: List<CableMeasurement>) = prefs.edit { putString("cable_history", CableStore.serializeHistory(list)) }
}

/** «Enviar a Notas» and «Copiar»: the text goes only where the person taps. */
object NotesOut {
    private const val NOTAS = "com.zirakusa.notas"

    /** A new note through Notas' inbox (same signature only). True when Notas saved it. */
    fun toNotas(context: Context, title: String, body: String): Boolean {
        if (context.packageManager.checkSignatures(context.packageName, NOTAS) != PackageManager.SIGNATURE_MATCH) return false
        return runCatching {
            context.contentResolver.call("content://$NOTAS.inbox".toUri(), "add_note", null,
                Bundle().apply { putString("title", title); putString("body", body) })?.getLong("id", -1)?.let { it >= 0 } == true
        }.getOrDefault(false)
    }

    /** Without Notas: Android's share sheet (the person picks the app). */
    fun share(context: Context, title: String, body: String, chooser: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, body)
        context.startActivity(Intent.createChooser(send, chooser).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun copy(context: Context, label: String, body: String) =
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, body))
}
