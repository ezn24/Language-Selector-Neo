package vegabobo.languageselector

import vegabobo.languageselector.ui.screen.appinfo.LocaleRegion
import vegabobo.languageselector.ui.screen.appinfo.SingleLocale
import vegabobo.languageselector.ui.screen.appinfo.capDisplayName
import java.util.Locale

class LocaleManager {

    val localeList = ArrayList<LocaleRegion>()

    init {
        val locales = Locale.getAvailableLocales()
        val localeListMap = mutableMapOf<String, LocaleRegion>()
        for (locale in locales) {
            if (locale.language.isBlank()) continue
            val languageName = locale.capDisplayName()
            val languageTag = locale.toLanguageTag()
            val language = locale.getDisplayLanguage(locale).replaceFirstChar { it.uppercaseChar() }

            localeListMap.getOrPut(language) { LocaleRegion(language, arrayListOf()) }
                .locales.add(SingleLocale(languageName, languageTag))
        }
        localeList.addAll(localeListMap.values)
        localeList.sortBy { it.language }
    }

}
