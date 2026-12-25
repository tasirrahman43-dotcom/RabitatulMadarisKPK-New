package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AppRegistration
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.GoldRich
import com.example.ui.theme.StatusRejectedText
import androidx.credentials.CredentialManager
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.Announcement
import com.example.data.Competition
import com.example.data.CompetitionRegistration
import com.example.data.CompetitionResult
import com.example.data.EventNews
import com.example.data.Madrasa
import com.example.data.MadrasaApplication
import com.example.data.PaymentConfig
import com.example.data.UiState
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoogleSignInCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.VerifiedEmblemBadge
import com.google.firebase.auth.FirebaseUser

enum class PortalEntryMode {
    GENERAL,
    REGISTER_MADRASA,
    MADRASA_LOGIN,
    ADMIN_LOGIN
}

@Composable
fun AccountPortalScreen(
    strings: AppStrings,
    lang: AppLanguage,
    portalMode: PortalEntryMode,
    onPortalModeChange: (PortalEntryMode) -> Unit,
    currentUser: FirebaseUser?,
    isAdmin: Boolean,
    verifiedMadrasa: Madrasa?,
    myMadrasasState: UiState<List<Madrasa>>,
    myRegistrationsState: UiState<List<CompetitionRegistration>>,
    adminMadrasasState: UiState<List<Madrasa>>,
    adminApplicationsState: UiState<List<MadrasaApplication>>,
    adminRegistrationsState: UiState<List<CompetitionRegistration>>,
    announcementsState: UiState<List<Announcement>>,
    competitionsState: UiState<List<Competition>>,
    resultsState: UiState<List<CompetitionResult>>,
    eventsState: UiState<List<EventNews>>,
    paymentConfigState: UiState<PaymentConfig?>,
    isBusy: Boolean,
    onVerifyWifaqLogin: (rawWifaqNumber: String, onNotFound: (String) -> Unit) -> Unit,
    onRegisterMadrasa: (
        wifaqNo: String,
        name: String,
        nameUrdu: String,
        namePashto: String,
        district: String,
        tehsil: String,
        nazimName: String,
        mobileNumber: String,
        gmailAddress: String,
        address: String,
        category: String,
        studentCount: Int,
        establishedYear: Int,
        onSuccess: () -> Unit
    ) -> Unit,
    onPublishEventNews: (String, String, String, String, String, String, String, String, String, String, String?, () -> Unit) -> Unit,
    onDeleteEventNews: (String) -> Unit,
    onUpdateMadrasaStatus: (String, String, String) -> Unit,
    onVerifyPayment: (String, String, String) -> Unit,
    onUpdateRegistrationApproval: (String, String, String, String) -> Unit,
    onCreateAnnouncement: (String, String, String, String, String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onCreateCompetition: (String, String, String, String, String, String, String, String, Long, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateCompetition: (String, String, String, String, String, String, String, String, String, Long, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateCompetitionStatus: (String, String) -> Unit,
    onDeleteCompetition: (String) -> Unit,
    onPublishResult: (Competition, Long, String, String, String, String, Double?, String, () -> Unit) -> Unit,
    onDeleteResult: (String) -> Unit,
    onSavePaymentConfig: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onResolveStorageUrl: (storagePath: String, onResult: (Result<String>) -> Unit) -> Unit = { _, cb ->
        cb(Result.failure(IllegalStateException("Storage resolver unavailable.")))
    },
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var signInLoading by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    var wifaqInput by remember { mutableStateOf("") }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var activeReceiptReg by remember { mutableStateOf<CompetitionRegistration?>(null) }

    val myMadrasas = (myMadrasasState as? UiState.Success)?.data.orEmpty()
    val myRegistrations = (myRegistrationsState as? UiState.Success)?.data.orEmpty()
    val approvedMadrasa = verifiedMadrasa?.takeIf { it.status == "approved" }
        ?: myMadrasas.firstOrNull { it.status == "approved" }

    val adminMadrasas = (adminMadrasasState as? UiState.Success)?.data.orEmpty()
    val adminApplications = (adminApplicationsState as? UiState.Success)?.data.orEmpty()
    val adminRegistrations = (adminRegistrationsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val competitions = (competitionsState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val eventsNews = (eventsState as? UiState.Success)?.data.orEmpty()
    val paymentConfig = (paymentConfigState as? UiState.Success)?.data

    val handleLogout: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    val handleGoogleSignIn: () -> Unit = {
        signInLoading = true
        signInError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { signInLoading = false },
            onAuthError = { msg ->
                signInLoading = false
                signInError = msg
            },
            scope = scope,
            onAuthCancelled = { signInLoading = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("portal_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(
                    text = when (portalMode) {
                        PortalEntryMode.REGISTER_MADRASA -> strings.homeMadrasaRegTitle
                        PortalEntryMode.MADRASA_LOGIN -> strings.madrasaLoginHeader
                        PortalEntryMode.ADMIN_LOGIN -> strings.adminLoginHeader
                        PortalEntryMode.GENERAL -> strings.portalTitle
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Mode Switcher Chips
        item {
            LazyRow(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = portalMode == PortalEntryMode.REGISTER_MADRASA,
                        onClick = { onPortalModeChange(PortalEntryMode.REGISTER_MADRASA) },
                        label = { Text(strings.homeMadrasaRegTitle) },
                        modifier = Modifier.testTag("portal_mode_reg")
                    )
                }
                item {
                    FilterChip(
                        selected = portalMode == PortalEntryMode.MADRASA_LOGIN,
                        onClick = { onPortalModeChange(PortalEntryMode.MADRASA_LOGIN) },
                        label = { Text(strings.homeMadrasaLoginTitle) },
                        modifier = Modifier.testTag("portal_mode_login")
                    )
                }
                item {
                    FilterChip(
                        selected = portalMode == PortalEntryMode.ADMIN_LOGIN,
                        onClick = { onPortalModeChange(PortalEntryMode.ADMIN_LOGIN) },
                        label = { Text(strings.homeAdminLoginTitle) },
                        modifier = Modifier.testTag("portal_mode_admin")
                    )
                }
            }
        }

        // Contextual Mode Header Banner
        if (portalMode != PortalEntryMode.GENERAL) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (portalMode) {
                                PortalEntryMode.REGISTER_MADRASA -> Icons.Default.AppRegistration
                                PortalEntryMode.MADRASA_LOGIN -> Icons.Default.VerifiedUser
                                PortalEntryMode.ADMIN_LOGIN -> Icons.Default.AdminPanelSettings
                                PortalEntryMode.GENERAL -> Icons.Default.AccountBalance
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = when (portalMode) {
                                PortalEntryMode.REGISTER_MADRASA -> strings.homeMadrasaRegSub
                                PortalEntryMode.MADRASA_LOGIN -> strings.madrasaLoginSubtitle
                                PortalEntryMode.ADMIN_LOGIN -> strings.adminLoginSubtitle
                                PortalEntryMode.GENERAL -> strings.signInSubtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (currentUser == null) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    GoogleSignInCard(
                        strings = strings,
                        isLoading = signInLoading,
                        errorMessage = signInError,
                        onClick = handleGoogleSignIn
                    )
                }
            }
        } else {
            // Signed-in Profile Card with Logout
            item {
                Card(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser.displayName?.ifBlank { strings.madrasaAccount } ?: strings.madrasaAccount,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentUser.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            VerifiedEmblemBadge(label = if (isAdmin) strings.adminBadge else strings.madrasaAccount)
                        }
                        OutlinedButton(
                            onClick = handleLogout,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logoutAction, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.logoutAction)
                        }
                    }
                }
            }

            // ADMIN LOGIN / ADMIN DASHBOARD SECTION
            if (portalMode == PortalEntryMode.ADMIN_LOGIN || (portalMode == PortalEntryMode.GENERAL && isAdmin)) {
                if (!isAdmin) {
                    item {
                        Card(
                            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = strings.adminAccessDeniedTitle,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = strings.adminAccessDeniedTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = strings.adminAccessDeniedBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                OutlinedButton(
                                    onClick = handleLogout,
                                    modifier = Modifier.testTag("admin_denied_logout_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.logoutAction)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            SectionHeader(title = strings.adminDashboard)
                        }
                    }
                    item {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            AdminDashboardSection(
                                strings = strings,
                                lang = lang,
                                madrasas = adminMadrasas,
                                applications = adminApplications,
                                registrations = adminRegistrations,
                                announcements = announcements,
                                competitions = competitions,
                                results = results,
                                eventsNews = eventsNews,
                                paymentConfig = paymentConfig,
                                isBusy = isBusy,
                                onUpdateMadrasaStatus = onUpdateMadrasaStatus,
                                onVerifyPayment = onVerifyPayment,
                                onUpdateRegistrationApproval = onUpdateRegistrationApproval,
                                onCreateAnnouncement = onCreateAnnouncement,
                                onDeleteAnnouncement = onDeleteAnnouncement,
                                onCreateCompetition = onCreateCompetition,
                                onUpdateCompetition = onUpdateCompetition,
                                onUpdateCompetitionStatus = onUpdateCompetitionStatus,
                                onDeleteCompetition = onDeleteCompetition,
                                onPublishResult = onPublishResult,
                                onDeleteResult = onDeleteResult,
                                onPublishEventNews = onPublishEventNews,
                                onDeleteEventNews = onDeleteEventNews,
                                onSavePaymentConfig = onSavePaymentConfig,
                                onResolveStorageUrl = onResolveStorageUrl,
                                onLogout = handleLogout,
                                onMessage = onMessage
                            )
                        }
                    }
                }
            }

            // MADRASA REGISTRATION & MADRASA LOGIN SECTIONS
            val showMadrasaSection = portalMode != PortalEntryMode.ADMIN_LOGIN
            if (showMadrasaSection) {
                if (portalMode == PortalEntryMode.REGISTER_MADRASA) {
                    item {
                        Card(
                            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.homeMadrasaRegTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.pendingApprovalNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showRegisterDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_madrasa_reg_btn")
                                ) {
                                    Icon(Icons.Default.AppRegistration, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.homeMadrasaRegTitle)
                                }
                            }
                        }
                    }
                } else {
                    // MADRASA_LOGIN or GENERAL mode: Verify Wifaq affiliation number login card
                    item {
                        Card(
                            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = wifaqInput,
                                    onValueChange = { wifaqInput = it },
                                    label = { Text(strings.wifaqNoLabel) },
                                    placeholder = { Text("WIFAQ-KPK-12345") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wifaq_login_input")
                                )
                                Text(
                                    text = strings.lookupWifaqHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    enabled = !isBusy && wifaqInput.trim().length >= 3,
                                    onClick = {
                                        onVerifyWifaqLogin(wifaqInput) { missingId ->
                                            wifaqInput = missingId
                                            showRegisterDialog = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("verify_wifaq_login_btn")
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.verifyWifaqLoginBtn)
                                }
                                OutlinedButton(
                                    onClick = { showRegisterDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_madrasa_reg_btn")
                                ) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.homeMadrasaRegTitle)
                                }
                            }
                        }
                    }
                }

                // My Madrasas Status Cards
                if (myMadrasas.isNotEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            SectionHeader(title = strings.madrasaAccount)
                        }
                    }

                    items(myMadrasas, key = { it.id }) { m ->
                        val (tone, statusLabel) = when (m.status) {
                            "approved" -> StatusTone.APPROVED to strings.statusApproved
                            "rejected" -> StatusTone.REJECTED to strings.statusRejected
                            "suspended" -> StatusTone.REJECTED to strings.statusSuspended
                            else -> StatusTone.PENDING to strings.statusPending
                        }
                        val isHighlighted = verifiedMadrasa?.id == m.id
                        Card(
                            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (isHighlighted) 2.dp else 1.dp,
                                color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(m.wifaqNumber, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    StatusPill(label = statusLabel, tone = tone)
                                }
                                Text(m.localizedName(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${strings.nazimNameLabel}: ${m.displayNazim()}  •  ${m.displayTehsil()}, ${m.district}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (m.status == "approved") strings.approvedCanPublishHint else strings.pendingApprovalNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                if (m.adminNotes.isNotBlank()) {
                                    Text("${strings.adminNotesLabel}: ${m.adminNotes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (m.status == "approved") {
                                    Spacer(Modifier.height(4.dp))
                                    Button(onClick = { showPublishDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Newspaper, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.publishEventNews)
                                    }
                                }
                            }
                        }
                    }
                }

                // My Student Competition Registrations
                item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        SectionHeader(title = strings.myRegistrations)
                    }
                }

                if (myRegistrations.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            EmptyStateCard(
                                icon = Icons.Default.AccountBalance,
                                title = strings.myRegistrations,
                                hint = strings.noRegistrationsYet
                            )
                        }
                    }
                } else {
                    items(myRegistrations, key = { it.id }) { reg ->
                        val (payTone, pLabel) = when (reg.paymentStatus) {
                            "VERIFIED" -> StatusTone.APPROVED to strings.paymentVerified
                            "REJECTED" -> StatusTone.REJECTED to strings.paymentRejected
                            else -> StatusTone.PENDING to strings.paymentPending
                        }
                        val regStatus = reg.effectiveRegistrationStatus()
                        val (regTone, regLabel) = when (regStatus) {
                            "APPROVED" -> StatusTone.APPROVED to strings.regStatusApproved
                            "REJECTED" -> StatusTone.REJECTED to strings.regStatusRejected
                            else -> StatusTone.PENDING to strings.regStatusPending
                        }
                        Card(
                            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (reg.isReceiptAvailable()) 1.5.dp else 1.dp,
                                color = if (reg.isReceiptAvailable()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(label = pLabel, tone = payTone)
                                    StatusPill(label = regLabel, tone = regTone)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (reg.studentPhotoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = reg.studentPhotoUrl,
                                            contentDescription = reg.studentName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, GoldRich, RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(reg.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${reg.competitionTitle} • Rs. ${reg.feeAmountPkr} (${reg.paymentMethod})", style = MaterialTheme.typography.bodySmall)
                                        Text("TID: ${reg.transactionId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (reg.registrationNumber.isNotBlank()) {
                                    Text(
                                        text = "${strings.regNumberLabel}: ${reg.registrationNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (reg.rejectionReason.isNotBlank()) {
                                    Text(
                                        text = "${strings.rejectionReasonLabel}: ${reg.rejectionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusRejectedText
                                    )
                                } else if (reg.adminNotes.isNotBlank()) {
                                    Text(
                                        text = "${strings.adminNotesLabel}: ${reg.adminNotes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (reg.isReceiptAvailable()) {
                                    Button(
                                        onClick = { activeReceiptReg = reg },
                                        modifier = Modifier.fillMaxWidth().testTag("view_receipt_btn_${reg.id}")
                                    ) {
                                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.viewDownloadReceipt)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showRegisterDialog) {
        RegisterMadrasaDialog(
            strings = strings,
            isBusy = isBusy,
            initialWifaq = wifaqInput,
            initialGmail = currentUser?.email.orEmpty(),
            onDismiss = { showRegisterDialog = false },
            onSubmit = { wNo, name, nU, nP, dist, tehsil, nazim, mobile, gmail, addr, cat, sCnt, eYr ->
                onRegisterMadrasa(wNo, name, nU, nP, dist, tehsil, nazim, mobile, gmail, addr, cat, sCnt, eYr) {
                    showRegisterDialog = false
                }
            }
        )
    }

    if (showPublishDialog && (isAdmin || approvedMadrasa != null)) {
        PublishEventNewsDialog(
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showPublishDialog = false },
            onSubmit = { type, t, tU, tP, b, bU, bP, date, venue ->
                val author = if (isAdmin) "Rabitatul Madaris KPK" else approvedMadrasa?.name ?: "Madrasa"
                onPublishEventNews(type, t, tU, tP, b, bU, bP, date, venue, author, approvedMadrasa?.id) {
                    showPublishDialog = false
                }
            }
        )
    }

    activeReceiptReg?.let { reg ->
        RegistrationReceiptDialog(
            registration = reg,
            strings = strings,
            onDismiss = { activeReceiptReg = null },
            onMessage = onMessage
        )
    }
}
