package com.example.core.i18n

import kotlinx.coroutines.flow.first

class LanguageRepositoryImpl(
    private val preferences: LanguagePreferences
) : LanguageRepository {

    override suspend fun getLanguage(): String {
        return preferences.languageFlow.first().code
    }

    override suspend fun setLanguage(language: String) {
        preferences.setLanguage(
            AppLanguage.fromCode(language)
        )
    }
}
