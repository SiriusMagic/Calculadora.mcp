package com.zirakusa.calculadora.ui

import com.zirakusa.calculadora.ui.pro.ProTool

/** Where the app is. A plain string, so it survives rotation and a new profession's tool needs no new screen enum. */
object Route {
    const val CALCULATOR = "calc"
    const val CURRENCY = "currency"
    const val UNITS = "units"
    const val SETTINGS = "settings"
    /** Profesiones: the cards by trade. */
    const val PROFESSIONS = "professions"
    private const val PRO = "pro/"
    fun pro(tool: ProTool) = PRO + tool.id
    fun proTool(route: String) = if (route.startsWith(PRO)) ProTool.of(route.removePrefix(PRO)) else null
}
