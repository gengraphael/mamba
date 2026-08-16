package com.geng.mamba.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageHelperTest {
    @Test
    fun languageNamesMapToStableLocaleTags() {
        assertEquals("de", languageToLocale("Deutsch"))
        assertEquals("en", languageToLocale("English"))
        assertEquals("fr", languageToLocale("Fran\u00E7ais"))
        assertEquals("es", languageToLocale("Espa\u00F1ol"))
        assertEquals("it", languageToLocale("Italiano"))
    }

    @Test
    fun legacyMojibakeNamesRemainReadable() {
        assertEquals("fr", languageToLocale("Fran\u00C3\u00A7ais"))
        assertEquals("es", languageToLocale("Espa\u00C3\u00B1ol"))
        assertEquals("Fran\u00E7ais", normalizedLanguageName("Fran\u00C3\u00A7ais"))
        assertEquals("Espa\u00F1ol", normalizedLanguageName("Espa\u00C3\u00B1ol"))
    }
}
