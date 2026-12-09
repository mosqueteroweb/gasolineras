package com.gasolineras.app.ui

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import com.gasolineras.app.domain.util.NumberLocale
import java.util.Locale

/** The activity behind a Compose context (which may be wrapped). */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Spanish or English. Until the user picks one, Gass follows the phone: English on an English
 * phone, Spanish otherwise (Spanish is the default resource set).
 *
 * Android 13+ keeps the choice itself (it also shows in the system's per-app language setting).
 * Older versions keep it here and apply it to each context Gass creates.
 */
object AppLanguage {
    private const val PREFS = "app_language"
    private const val KEY_TAG = "tag"

    fun isEnglish(context: Context): Boolean =
        context.resources.configuration.locales[0].language == "en"

    /** Switches between Spanish and English; the activity is recreated in the new language. */
    fun toggle(activity: Activity) {
        val target = if (isEnglish(activity)) "es" else "en"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                LocaleList.forLanguageTags(target)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY_TAG, target) }
            activity.recreate()
        }
    }

    /** The context to read texts from: before Android 13 it carries the language chosen in Gass. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TAG, null)
        if (tag.isNullOrBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    /** Prices and distances use the decimal separator of the language on screen. */
    fun applyNumberLocale(context: Context) {
        NumberLocale.current = if (isEnglish(context)) Locale.UK else NumberLocale.SPANISH
    }
}
