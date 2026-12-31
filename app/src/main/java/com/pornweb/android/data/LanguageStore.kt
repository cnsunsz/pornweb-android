package com.pornweb.android.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ZH_CN("zh-CN"),
    ZH_TW("zh-TW"),
    EN("en"),
    JA("ja"),
    VI("vi"),
    TH("th"),
    ID("id"),
    MS("ms"),
    TL("tl"),
    RU("ru"),
    DE("de");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM

        /** Resolve effective display language from system locale when [SYSTEM] is selected. */
        fun resolveSystemLocale(locale: Locale = Locale.getDefault()): AppLanguage {
            val lang = locale.language.lowercase(Locale.ROOT)
            val country = locale.country.uppercase(Locale.ROOT)
            val script = locale.script.lowercase(Locale.ROOT)
            return when (lang) {
                "zh" -> if (script == "hant" || country in setOf("TW", "HK", "MO")) ZH_TW else ZH_CN
                "ja" -> JA
                "vi" -> VI
                "th" -> TH
                "id", "in" -> ID
                "ms" -> MS
                "tl", "fil" -> TL
                "ru" -> RU
                "de" -> DE
                else -> EN
            }
        }
    }
}

class LanguageStore(context: Context) {
    private val prefs = context.getSharedPreferences("pw_language", Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANG, AppLanguage.SYSTEM.code))
    )
    val languageFlow = _language.asStateFlow()

    var language: AppLanguage
        get() = _language.value
        set(value) {
            prefs.edit().putString(KEY_LANG, value.code).apply()
            _language.value = value
        }

    fun resolvedLanguage(locale: Locale = Locale.getDefault()): AppLanguage {
        val current = _language.value
        return if (current == AppLanguage.SYSTEM) AppLanguage.resolveSystemLocale(locale) else current
    }

    companion object {
        private const val KEY_LANG = "app_language"
    }
}
