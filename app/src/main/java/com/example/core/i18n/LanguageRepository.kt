package com.example.core.i18n

interface LanguageRepository {
    suspend fun getLanguage(): String
    suspend fun setLanguage(language: String)
}
