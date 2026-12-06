package com.neondialer.app.i18n

/**
 * 1.0.1: where the default UI language is decided (pure JVM, unit-tested in LangDefaultsTest).
 *
 * - First install / language never picked: English (LTR, Western digits, Gregorian dates).
 * - Persian stays in the picker with its RTL layout, Persian digits and Jalali dates.
 * - A language the user picked (stored in settings, or set in Android's per-app language settings) is kept.
 */
object LangDefaults {
    val DEFAULT_LANG: Lang = Lang.EN

    /** Calendar: the user's own choice if any, else Jalali only for Persian. */
    fun jalaliFor(lang: Lang, pref: Boolean?): Boolean = pref ?: (lang == Lang.FA)

    sealed interface Boot {
        /** Store [lang] as the user's choice (it came from Android's per-app language settings). */
        data class Adopt(val lang: Lang) : Boot
        /** Push [lang] to Android's per-app language. */
        data class Apply(val lang: Lang) : Boot
    }

    /**
     * Start-up sync between the in-app language and Android's per-app language.
     *
     * Up to 1.0.0 the app itself pushed its old default (fa) into Android's per-app language even
     * when the user never chose one. So, once (until [migrated]), a per-app "fa" without a stored
     * in-app choice is treated as that leftover, not as a choice, and is replaced by the default.
     * Any other per-app language, or any later change, is a real user choice and is adopted.
     */
    fun bootstrap(current: Lang, explicit: Boolean, migrated: Boolean, system: Lang?): Boot {
        val leftoverOldDefault = !explicit && !migrated && system == Lang.FA
        return if (system != null && system != current && !leftoverOldDefault) Boot.Adopt(system) else Boot.Apply(current)
    }
}
