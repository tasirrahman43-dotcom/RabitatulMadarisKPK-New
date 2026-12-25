package com.example.core.i18n

object AppTranslations {

    fun get(language: AppLanguage): AppStrings {

        return when (language) {

            AppLanguage.URDU -> AppStrings(
                appTitle = "رابطۃ المدارس خیبر پختونخوا",
                appSubtitle = "مدارس کا تعلیمی نظام",
                wifaqBadge = "وفاق المدارس",
                bismillah = "بسم اللہ الرحمن الرحیم",
                navHome = "ہوم",
                navDirectory = "مدارس کی فہرست",
                navCompetitions = "مقابلے",
                navUpdates = "تازہ ترین خبریں",
                navPortal = "پورٹل",
                heroTitle = "خوش آمدید",
                heroSubtitle = "مدارس کی معلومات ایک جگہ",
                searchHint = "تلاش کریں",
                loading = "لوڈ ہو رہا ہے",
                error = "خرابی پیش آگئی",
                retry = "دوبارہ کوشش کریں",
                settings = "ترتیبات",
                language = "زبان",
                noImageSelectedMsg = "کوئی تصویر منتخب نہیں کی گئی",
                imageCacheErrorMsg = "تصویر محفوظ کرنے میں خرابی پیش آگئی",
                galleryOpenErrorMsg = "گیلری کھولنے میں خرابی پیش آگئی"
            )

            AppLanguage.PASHTO -> AppStrings(
                appTitle = "رابطة المدارس خیبر پښتونخوا",
                appSubtitle = "د مدارسو تعلیمي نظام",
                wifaqBadge = "وفاق المدارس",
                bismillah = "بسم الله الرحمن الرحيم",
                navHome = "کور",
                navDirectory = "د مدارسو لېست",
                navCompetitions = "سیالۍ",
                navUpdates = "تازه خبرونه",
                navPortal = "پورټل",
                heroTitle = "ښه راغلاست",
                heroSubtitle = "د مدارسو معلومات په یوه ځای کې",
                searchHint = "لټون وکړئ",
                loading = "لوډ کېږي",
                error = "تېروتنه رامنځته شوه",
                retry = "بیا هڅه وکړئ",
                settings = "امستنې",
                language = "ژبه",
                noImageSelectedMsg = "هیڅ انځور نه دی ټاکل شوی",
                imageCacheErrorMsg = "د انځور په خوندي کولو کې تېروتنه",
                galleryOpenErrorMsg = "د ګالرۍ په پرانیستلو کې تېروتنه"
            )

            AppLanguage.ENGLISH -> AppStrings(
                appTitle = "Rabitatul Madaris KPK",
                appSubtitle = "Madrasa Education System",
                wifaqBadge = "Wifaq Madaris",
                bismillah = "In the name of Allah",
                navHome = "Home",
                navDirectory = "Directory",
                navCompetitions = "Competitions",
                navUpdates = "Updates",
                navPortal = "Portal",
                heroTitle = "Welcome",
                heroSubtitle = "Madrasa information in one place",
                searchHint = "Search",
                loading = "Loading",
                error = "An error occurred",
                retry = "Try Again",
                settings = "Settings",
                language = "Language",
                noImageSelectedMsg = "No image selected",
                imageCacheErrorMsg = "Error saving image",
                galleryOpenErrorMsg = "Error opening gallery"
            )
        }
    }
}

fun stringsFor(language: AppLanguage): AppStrings {
    return AppTranslations.get(language)
}
