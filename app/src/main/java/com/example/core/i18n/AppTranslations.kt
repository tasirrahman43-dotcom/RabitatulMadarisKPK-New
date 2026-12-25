package com.example.core.i18n

object AppTranslations {

    fun get(language: AppLanguage): AppStrings {

        return when (language) {

            // URDU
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
                galleryOpenErrorMsg = "گیلری کھولنے میں خرابی پیش آگئی",
                regStatusNotFoundMsg = "اس رجسٹریشن نمبر کا کوئی ریکارڈ نہیں ملا",
                wifaqNotFoundMsg = "وفاق نمبر نہیں ملا",
                wifaqWrongOwnerMsg = "یہ وفاق نمبر اس مدرسے کے نام پر نہیں ہے",
                wifaqLoginSuccessMsg = "وفاق کی تصدیق کامیاب ہوگئی",
                pendingApprovalNotice = "آپ کی درخواست منظوری کے انتظار میں ہے",
                statusRejected = "آپ کی درخواست مسترد کردی گئی ہے",
                documentOpenErrorMsg = "دستاویز کھولنے میں خرابی پیش آگئی",

                officialPaymentDetails = "سرکاری ادائیگی کی تفصیلات",
                manualVerificationNote = "ادائیگی کی تصدیق دستی طور پر کی جائے گی",
                easypaisaLabel = "ایزی پیسہ",
                copyAction = "کاپی کریں",
                copiedMsg = "کاپی ہوگیا"
            )

            // PASHTO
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
                galleryOpenErrorMsg = "د ګالرۍ په پرانیستلو کې تېروتنه",
                regStatusNotFoundMsg = "د دې ثبت شمېرې هېڅ ریکارډ ونه موندل شو",
                wifaqNotFoundMsg = "د وفاق شمېره ونه موندل شوه",
                wifaqWrongOwnerMsg = "دا د وفاق شمېره د دې مدرسې په نوم نه ده",
                wifaqLoginSuccessMsg = "د وفاق تصدیق بریالی شو",
                pendingApprovalNotice = "ستاسو غوښتنلیک د منظورۍ په تمه دی",
                statusRejected = "ستاسو غوښتنلیک رد شوی دی",
                documentOpenErrorMsg = "د سند په پرانیستلو کې تېروتنه",

                officialPaymentDetails = "د رسمي تادیاتو معلومات",
                manualVerificationNote = "د تادیې تصدیق به په لاسي ډول ترسره شي",
                easypaisaLabel = "ایزي پیسه",
                copyAction = "کاپي کړئ",
                copiedMsg = "کاپي شو"
            )

            // ENGLISH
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
                galleryOpenErrorMsg = "Error opening gallery",
                regStatusNotFoundMsg = "No record found for this registration number",
                wifaqNotFoundMsg = "Wifaq number not found",
                wifaqWrongOwnerMsg = "This Wifaq number does not belong to this madrasa",
                wifaqLoginSuccessMsg = "Wifaq verification successful",
                pendingApprovalNotice = "Your application is awaiting approval",
                statusRejected = "Your application has been rejected",
                documentOpenErrorMsg = "Error opening document",

                officialPaymentDetails = "Official Payment Details",
                manualVerificationNote = "Payment will be verified manually",
                easypaisaLabel = "Easypaisa",
                copyAction = "Copy",
                copiedMsg = "Copied successfully"
            )
        }
    }
}

fun stringsFor(language: AppLanguage): AppStrings {
    return AppTranslations.get(language)
}
