package com.ggl.girlguylove.config

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.core.content.edit
import com.ggl.girlguylove.domain.AppLanguage
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "ggl_locale_prefs"
    private const val KEY_LANG = "app_lang"

    fun getSavedLanguage(context: Context): AppLanguage {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, null)
            ?: return AppLanguage.SYSTEM
        return AppLanguage.entries.firstOrNull { it.name == raw || it.tag == raw }
            ?: AppLanguage.SYSTEM
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_LANG, language.name)
        }
    }

    fun wrapContext(base: Context): Context {
        val lang = getSavedLanguage(base)
        if (lang == AppLanguage.SYSTEM || lang.tag.isBlank()) return base
        val locale = Locale.forLanguageTag(lang.tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
