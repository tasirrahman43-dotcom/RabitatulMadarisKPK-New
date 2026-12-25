package com.example.core.i18n

import androidx.compose.runtime.Immutable

@Immutable
data class AppStrings(

    val appTitle: String,
    val appSubtitle: String,
    val wifaqBadge: String,
    val bismillah: String,

    // Navigation
    val navHome: String,
    val navDirectory: String,
    val navCompetitions: String,
    val navUpdates: String,
    val navPortal: String,

    // Home
    val heroTitle: String,
    val heroSubtitle: String,
    val searchHint: String,

    // General
    val loading: String,
    val error: String,
    val retry: String,
    val settings: String,
    val language: String,

    // Image and Documents
    val noImageSelectedMsg: String,
    val imageCacheErrorMsg: String,
    val galleryOpenErrorMsg: String,
    val regStatusNotFoundMsg: String,
    val wifaqNotFoundMsg: String,
    val wifaqWrongOwnerMsg: String,
    val wifaqLoginSuccessMsg: String,
    val pendingApprovalNotice: String,
    val statusRejected: String,
    val documentOpenErrorMsg: String,

    // Payment
    val officialPaymentDetails: String,
    val manualVerificationNote: String,
    val easypaisaLabel: String,
    val jazzcashLabel: String,
    val copyAction: String,
    val copiedMsg: String,

    // Google Sign In
    val signInTitle: String,
    val signInSubtitle: String,
    val signInWithGoogle: String
)
