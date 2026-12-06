package com.neondialer.app.i18n

import androidx.test.core.app.ApplicationProvider
import com.neondialer.app.data.SettingsState
import com.neondialer.app.ui.main.DateText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** 1.0.1: English is the default language; Persian (RTL, Persian digits, Jalali) stays selectable. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultLanguageTest {
    private val utc = ZoneId.of("UTC")
    private val dec5 = ZonedDateTime.of(2026, 12, 5, 12, 0, 0, 0, utc).toInstant().toEpochMilli()

    @Before fun init() = I18n.init(ApplicationProvider.getApplicationContext())

    @Test fun freshInstallIsEnglishLtrGregorian() {
        val d = SettingsState()
        assertEquals(Lang.EN, d.lang)
        assertFalse(d.langExplicit)
        assertFalse(d.lang.rtl)
        assertFalse(d.jalali)
        assertEquals("Neon Dialer", d.strings.appName)
        assertEquals("5 Dec 2026", DateText.date(dec5, d.strings, d.jalali, utc))
        assertEquals("0912 345 6789", Numerals.localize("0912 345 6789", d.lang))
    }

    @Test fun persianKeepsRtlPersianDigitsAndJalali() {
        val fa = SettingsState(lang = Lang.FA, langExplicit = true)
        assertTrue(fa.lang.rtl)
        assertTrue(fa.jalali)
        assertEquals("۱۴ آذر ۱۴۰۵", DateText.date(dec5, fa.strings, fa.jalali, utc))
        assertEquals("۰۹۱۲", Numerals.localize("0912", fa.lang))
    }

    @Test fun calendarChoiceWins() {
        assertTrue(LangDefaults.jalaliFor(Lang.EN, true))
        assertFalse(LangDefaults.jalaliFor(Lang.FA, false))
        assertFalse(LangDefaults.jalaliFor(Lang.DE, null))
        assertTrue(LangDefaults.jalaliFor(Lang.FA, null))
    }

    @Test fun bootstrapFreshInstallAppliesEnglish() {
        assertEquals(LangDefaults.Boot.Apply(Lang.EN), LangDefaults.bootstrap(Lang.EN, explicit = false, migrated = false, system = null))
    }

    @Test fun bootstrapIgnoresOldForcedPersianOnce() {
        // 1.0.0 pushed its fa default into the per-app locale without a user choice.
        assertEquals(LangDefaults.Boot.Apply(Lang.EN), LangDefaults.bootstrap(Lang.EN, explicit = false, migrated = false, system = Lang.FA))
        // After the one-time clean-up, picking Persian in Android's settings is a real choice.
        assertEquals(LangDefaults.Boot.Adopt(Lang.FA), LangDefaults.bootstrap(Lang.EN, explicit = false, migrated = true, system = Lang.FA))
    }

    @Test fun bootstrapKeepsExplicitChoices() {
        assertEquals(LangDefaults.Boot.Apply(Lang.FA), LangDefaults.bootstrap(Lang.FA, explicit = true, migrated = false, system = Lang.FA))
        assertEquals(LangDefaults.Boot.Apply(Lang.FA), LangDefaults.bootstrap(Lang.FA, explicit = true, migrated = false, system = null))
        assertEquals(LangDefaults.Boot.Adopt(Lang.DE), LangDefaults.bootstrap(Lang.EN, explicit = false, migrated = false, system = Lang.DE))
        assertEquals(LangDefaults.Boot.Adopt(Lang.EN), LangDefaults.bootstrap(Lang.FA, explicit = true, migrated = true, system = Lang.EN))
    }
}
