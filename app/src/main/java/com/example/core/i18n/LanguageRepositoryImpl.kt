package com.example.core.i18n

class LanguageRepositoryImpl : LanguageRepository {
    private var currentLanguage = "ur"

    override suspend fun getLanguage(): String {
        return currentLanguage
    }

    override suspend fun setLanguage(language: String) {
        currentLanguage = language
    }
}
