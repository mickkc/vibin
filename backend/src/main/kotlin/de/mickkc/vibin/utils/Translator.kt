package de.mickkc.vibin.utils

import java.util.Locale
import java.util.MissingResourceException
import java.util.ResourceBundle

class Translator(
    private val bundleName: String,
    private val fallbackLang: String = "en"
) {
    private val bundles = mutableMapOf<String, ResourceBundle>()

    fun getTranslation(lang: String, key: String, vararg args: Any?): String {
        val template = try {
            bundleFor(lang).getString(key)
        } catch (_: MissingResourceException) {
            bundleFor(fallbackLang).getString(key)
        }
        return String.format(template, *args)
    }

    private fun bundleFor(lang: String): ResourceBundle =
        bundles.getOrPut(lang) {
            ResourceBundle.getBundle(bundleName, Locale.forLanguageTag(lang))
        }
}