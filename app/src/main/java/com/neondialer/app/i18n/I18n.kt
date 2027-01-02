package com.neondialer.app.i18n

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Supported UI languages. [tag] is the BCP-47 tag (also used for the per-app language),
 * [nativeName] the endonym shown in the language picker, [persianScriptDigits] whether
 * counters use Extended Arabic-Indic digits (۰۱۲) and [arabicDigits] Arabic-Indic (٠١٢).
 */
enum class Lang(
    val tag: String,
    val rtl: Boolean,
    val nativeName: String,
    val arabicScript: Boolean = false,
    val persianScriptDigits: Boolean = false,
    val arabicDigits: Boolean = false,
) {
    FA("fa", true, "فارسی", arabicScript = true, persianScriptDigits = true),
    EN("en", false, "English"),
    DE("de", false, "Deutsch"),
    AR("ar", true, "العربية", arabicScript = true, arabicDigits = true),
    HI("hi", false, "हिन्दी"),
    ZH("zh-CN", false, "简体中文"),
    KO("ko", false, "한국어"),
    FR("fr", false, "Français"),
    JA("ja", false, "日本語"),
    UR("ur", true, "اردو", arabicScript = true, persianScriptDigits = true),
    PS("ps", true, "پښتو", arabicScript = true, persianScriptDigits = true),
    TR("tr", false, "Türkçe"),
    ;

    val locale: Locale get() = Locale.forLanguageTag(tag)

    /** Scripts that need a system font (Vazirmatn has no CJK / Devanagari glyphs). */
    val usesSystemFont: Boolean get() = this == HI || this == ZH || this == KO || this == JA

    companion object {
        fun fromTag(tag: String?): Lang? {
            if (tag.isNullOrBlank()) return null
            val l = Locale.forLanguageTag(tag)
            return entries.firstOrNull { it.tag.equals(tag, true) }
                ?: entries.firstOrNull { it.locale.language == l.language }
        }
    }
}

/** Localised digits for counters, durations and dates. */
object Numerals {
    private const val PERSIAN = "۰۱۲۳۴۵۶۷۸۹"
    private const val ARABIC = "٠١٢٣٤٥٦٧٨٩"

    fun localize(s: String, lang: Lang): String {
        val set = when {
            lang.persianScriptDigits -> PERSIAN
            lang.arabicDigits -> ARABIC
            else -> return s
        }
        val sb = StringBuilder(s.length)
        for (c in s) sb.append(if (c in '0'..'9') set[c - '0'] else c)
        return sb.toString()
    }
}

/**
 * Builds [Strings] from the string resources of a given locale (independent of the process
 * locale) and keeps the Android per-app language in sync with the in-app choice.
 */
@SuppressLint("StaticFieldLeak")
object I18n {
    private var app: Context? = null
    private val cache = ConcurrentHashMap<Lang, Strings>()

    fun init(context: Context) {
        app = context.applicationContext
        cache.clear()
    }

    fun strings(lang: Lang): Strings = cache.getOrPut(lang) {
        val ctx = checkNotNull(app) { "I18n.init() was not called" }
        val cfg = Configuration(ctx.resources.configuration)
        cfg.setLocale(lang.locale)
        Strings(lang, ctx.createConfigurationContext(cfg).resources)
    }

    /** Applies the language as the Android per-app language (Settings › Apps › Language on 13+). */
    fun applyAppLocale(lang: Lang) {
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.size() == 1 && Lang.fromTag(current[0]?.toLanguageTag()) == lang) return
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang.tag))
    }

    /** The language chosen in Android's per-app language settings, if any. */
    fun systemAppLang(): Lang? {
        val l = AppCompatDelegate.getApplicationLocales()
        return if (l.isEmpty) null else Lang.fromTag(l[0]?.toLanguageTag())
    }
}
