package com.maskedsyntax.patterns.data.l10n

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The ARB files are packaged as assets and load on a device. */
@RunWith(AndroidJUnit4::class)
class StringTableOnDeviceTest {
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets

    @Test fun loadsEveryLanguageFromAssets() {
        for (locale in LocaleResolver.SUPPORTED) {
            val table = StringTable.load(locale) { assets.open("${StringTable.ASSET_DIR}/$it") }
            assertEquals(locale, 735, table.keys.size)
        }
        val ja = StringTable.load("ja") { assets.open("${StringTable.ASSET_DIR}/$it") }
        assertEquals(ja.source("calmJournalActivity")!!.isNotEmpty(), true)
        assertTrue(ja.string("calmJournalActivity", "count" to 2).contains("2"))
    }
}
