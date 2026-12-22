package com.zirakusa.calculadora

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The licenses page the app ships is its own copy (app/src/main/assets overrides the familia module's file with the same
 * path in the APK): no OkHttp/Okio, which the app does not include. Read from the source, because Robolectric also sees
 * the module's own assets.
 */
class LegalTest {
    @Test fun licensesNameOnlyWhatTheAppUses() {
        listOf("es", "en").forEach { language ->
            val text = java.io.File("src/main/assets/familia/licenses_$language.md").readText()
            assertFalse(text.contains("OkHttp")); assertFalse(text.contains("[mcp]"))
            assertTrue(text.contains("Apache"))
        }
    }
}
