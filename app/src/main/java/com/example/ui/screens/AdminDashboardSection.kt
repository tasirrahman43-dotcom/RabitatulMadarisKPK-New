package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.components.PaymentAccountsCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldRich
import com.example.ui.theme.StatusApprovedText
import com.example.ui.theme.StatusRejectedText

@Composable
fun AdminDashboardSection(
    strings: AppStrings,
    lang: AppLanguage,
    madrasas: List<Madrasa>,
    applications: List<MadrasaApplication>,
    registrations: List<CompetitionRegistration>,
    announcements: List<Announcement>,
    competitions: List<Competition>,
    results: List<CompetitionResult>,
    eventsNews: List<EventNews>,
    paymentConfig: PaymentConfig?,
    isBusy: Boolean,
    onUpdateMadrasaStatus: (id: String, status: String, notes: String) -> Unit,
    onVerifyPayment: (regId: String, status: String, notes: String) -> Unit,
    onUpdateRegistrationApproval: (regId: String, status: String, existingRegNo: String, reasonOrNotes: String) -> Unit,
    onCreateAnnouncement: (String, String, String, String, String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onCreateCompetition: (String, String, String, String, String, String, String, String, Long, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateCompetition: (String, String, String, String, String, String, String, String, String, Long, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateCompetitionStatus: (String, String) -> Unit,
    onDeleteCompetition: (String) -> Unit,
    onPublishResult: (Competition, Long, String, String, String, String, Double?, String, () -> Unit) -> Unit,
    onDeleteResult: (String) -> Unit,
    onPublishEventNews: (String, String, String, String, String, String, String, String, String, String, String?, () -> Unit) -> Unit,
    onDeleteEventNews: (String) -> Unit,
    onSavePaymentConfig: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onResolveStorageUrl: (storagePath: String, onResult: (Result<String>) -> Unit) -> Unit = { _, cb ->
        cb(Result.failure(IllegalStateException("Storage resolver unavailable.")))
    },
    onLogout: () -> Unit,
    onMessage: (String) -> Unit
) {
    var adminTab by remember { mutableIntStateOf(0) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showCompetitionDialog by remember { mutableStateOf(false) }
    var editingCompetition by remember { mutableStateOf<Competition?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var showEventNewsDialog by remember { mutableStateOf(false) }
    var showPaymentConfigDialog by remember { mutableStateOf(false) }

    var pendingVerifyAction by remember { mutableStateOf<Triple<CompetitionRegistration, String, String>?>(null) }
    var pendingRegApproval by remember { mutableStateOf<Triple<CompetitionRegistration, String, String>?>(null) }
    var adminRemarkInput by remember { mutableStateOf("") }

    var pendingMadrasaAction by remember { mutableStateOf<Triple<String, String, String>?>(null) } // id, status, title
    var madrasaNoteInput by remember { mutableStateOf("") }

    var regSearchQuery by remember { mutableStateOf("") }
    var regStatusFilter by remember { mutableStateOf("ALL") }
    var zoomedImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var activeReceiptReg by remember { mutableStateOf<CompetitionRegistration?>(null) }

    val appsById = remember(applications) { applications.associateBy { it.id } }
    val pendingMadrasasCount = madrasas.count { it.status == "pending" }
    val pendingPaymentsCount = registrations.count {
        it.paymentStatus == "PENDING_VERIFICATION" || it.effectiveRegistrationStatus() == "PENDING"
    }

    val filteredRegistrations = remember(registrations, regSearchQuery, regStatusFilter) {
        val q = regSearchQuery.trim().lowercase()
        registrations.filter { reg ->
            val statusOk = when (regStatusFilter) {
                "PENDING" -> reg.effectiveRegistrationStatus() == "PENDING" || reg.paymentStatus == "PENDING_VERIFICATION"
                "APPROVED" -> reg.effectiveRegistrationStatus() == "APPROVED"
                "REJECTED" -> reg.effectiveRegistrationStatus() == "REJECTED" || reg.paymentStatus == "REJECTED"
                else -> true
            }
            val queryOk = q.isEmpty() ||
                reg.studentName.lowercase().contains(q) ||
                reg.fatherName.lowercase().contains(q) ||
                reg.madrasaName.lowercase().contains(q) ||
                reg.wifaqNumber.lowercase().contains(q) ||
                reg.registrationNumber.lowercase().contains(q) ||
                reg.mobileNumber.lowercase().contains(q) ||
                reg.district.lowercase().contains(q) ||
                reg.tehsil.lowercase().contains(q) ||
                reg.competitionTitle.lowercase().contains(q) ||
                reg.category.lowercase().contains(q) ||
                reg.transactionId.lowercase().contains(q)
            statusOk && queryOk
        }
    }

    val tabs = listOf(
        "${strings.adminApprovals} ($pendingMadrasasCount)",
        "${strings.adminPayments} ($pendingPaymentsCount)",
        strings.adminAnnouncements,
        strings.adminCompetitions,
        strings.adminResults,
        strings.adminPaymentConfig,
        strings.adminNewsTab
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Admin Header Strip with summary & Logout
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.adminApprovals}: $pendingMadrasasCount  •  ${strings.adminPayments}: $pendingPaymentsCount",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "tasirrahman43@gmail.com",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("admin_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logoutAction, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.logoutAction)
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(tabs) { idx, label ->
                FilterChip(
                    selected = adminTab == idx,
                    onClick = { adminTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        when (adminTab) {
            0 -> {
                if (madrasas.isEmpty()) {
                    Text(strings.noMadrasasFound, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    madrasas.forEach { m ->
                        val app = appsById[m.id]
                        AdminMadrasaCard(
                            madrasa = m,
                            application = app,
                            strings = strings,
                            lang = lang,
                            isBusy = isBusy,
                            onApprove = {
                                madrasaNoteInput = m.adminNotes
                                pendingMadrasaAction = Triple(m.id, "approved", m.localizedName(lang))
                            },
                            onReject = {
                                madrasaNoteInput = m.adminNotes
                                pendingMadrasaAction = Triple(m.id, "rejected", m.localizedName(lang))
                            }
                        )
                    }
                }
            }
            1 -> {
                OutlinedTextField(
                    value = regSearchQuery,
                    onValueChange = { regSearchQuery = it },
                    placeholder = { Text(strings.searchRegistrationsHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (regSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { regSearchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = strings.cancelAction)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_reg_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val filters = listOf(
                        "ALL" to strings.catAll,
                        "PENDING" to strings.regStatusPending,
                        "APPROVED" to strings.regStatusApproved,
                        "REJECTED" to strings.regStatusRejected
                    )
                    itemsIndexed(filters) { _, (code, label) ->
                        FilterChip(
                            selected = regStatusFilter == code,
                            onClick = { regStatusFilter = code },
                            label = { Text(label) }
                        )
                    }
                }
                if (filteredRegistrations.isEmpty()) {
                    Text(
                        text = if (registrations.isEmpty()) strings.noRegistrationsYet else strings.noMatchingRegistrations,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val context = LocalContext.current
                    filteredRegistrations.forEach { reg ->
                        val openFileUrl: (directUrl: String, storagePath: String, onReady: (String) -> Unit) -> Unit =
                            { directUrl, storagePath, onReady ->
                                if (directUrl.isNotBlank()) {
                                    onReady(directUrl)
                                } else if (storagePath.isNotBlank()) {
                                    onResolveStorageUrl(storagePath) { res ->
                                        res.onSuccess { resolved -> onReady(resolved) }
                                            .onFailure { err ->
                                                onMessage(err.localizedMessage ?: strings.storageFileLoadErrorMsg)
                                            }
                                    }
                                } else {
                                    onMessage(strings.storageFileLoadErrorMsg)
                                }
                            }
                        AdminPaymentCard(
                            reg = reg,
                            strings = strings,
                            isBusy = isBusy,
                            onResolveStorageUrl = onResolveStorageUrl,
                            onViewPhoto = { directUrl, storagePath ->
                                openFileUrl(directUrl, storagePath) { url ->
                                    zoomedImage = "${strings.viewPhotoAction}: ${reg.studentName}" to url
                                }
                            },
                            onViewReceipt = { directUrl, storagePath ->
                                openFileUrl(directUrl, storagePath) { url ->
                                    zoomedImage = "${strings.viewReceiptAction}: ${reg.transactionId}" to url
                                }
                            },
                            onViewDocument = { directUrl, storagePath, mime ->
                                openFileUrl(directUrl, storagePath) { url ->
                                    val isHttps = url.startsWith("https://")
                                    if (!isHttps) {
                                        onMessage("Invalid document link.")
                                    } else if (mime.lowercase().startsWith("image/")) {
                                        zoomedImage = "${strings.viewDocumentAction}: ${reg.studentName}" to url
                                    } else {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            context.startActivity(intent)
                                        }.onFailure {
                                            onMessage("No viewer app available to open this document.")
                                        }
                                    }
                                }
                            },
                            onViewGeneratedReceipt = {
                                if (reg.studentPhotoUrl.isBlank() && reg.studentPhotoPath.isNotBlank()) {
                                    onResolveStorageUrl(reg.studentPhotoPath) { res ->
                                        val resolvedUrl = res.getOrNull().orEmpty()
                                        activeReceiptReg = if (resolvedUrl.isNotBlank()) {
                                            reg.copy(studentPhotoUrl = resolvedUrl)
                                        } else reg
                                    }
                                } else {
                                    activeReceiptReg = reg
                                }
                            },
                            onVerifyPaymentClick = {
                                adminRemarkInput = reg.adminNotes
                                pendingVerifyAction = Triple(reg, "VERIFIED", "Verified manually against payment statement")
                            },
                            onRejectPaymentClick = {
                                adminRemarkInput = reg.rejectionReason.ifBlank { reg.adminNotes }
                                pendingVerifyAction = Triple(reg, "REJECTED", "Transaction ID or receipt image did not match")
                            },
                            onApproveRegClick = {
                                adminRemarkInput = reg.adminNotes
                                pendingRegApproval = Triple(reg, "APPROVED", "Approved for competition participation")
                            },
                            onRejectRegClick = {
                                adminRemarkInput = reg.rejectionReason
                                pendingRegApproval = Triple(reg, "REJECTED", "Incomplete or invalid registration details")
                            }
                        )
                    }
                }
            }
            2 -> {
                Button(onClick = { showAnnouncementDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.createAnnouncement)
                }
                announcements.forEach { ann ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ann.localizedTitle(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(ann.priority, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteAction, tint = StatusRejectedText)
                            }
                        }
                    }
                }
            }
            3 -> {
                AdminCompetitionSection(
                    strings = strings,
                    lang = lang,
                    competitions = competitions,
                    registrations = registrations,
                    paymentConfig = paymentConfig,
                    isBusy = isBusy,
                    onCreateClick = { showCompetitionDialog = true },
                    onEditClick = { comp -> editingCompetition = comp },
                    onUpdateStatus = onUpdateCompetitionStatus,
                    onDelete = onDeleteCompetition
                )
            }
            4 -> {
                Button(
                    onClick = { showResultDialog = true },
                    enabled = competitions.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.publishResult)
                }
                results.forEach { r ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${r.position} ${r.studentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${r.madrasaName} • ${r.competitionTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteResult(r.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteAction, tint = StatusRejectedText)
                            }
                        }
                    }
                }
            }
            5 -> {
                PaymentAccountsCard(
                    strings = strings,
                    lang = lang,
                    paymentConfig = paymentConfig,
                    onCopied = onMessage
                )
                Button(onClick = { showPaymentConfigDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Payments, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.configurePayments)
                }
            }
            6 -> {
                Button(onClick = { showEventNewsDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.publishEventNews)
                }
                eventsNews.forEach { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.localizedTitle(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${item.type} • ${item.authorName}" + if (item.eventDate.isNotBlank()) " • ${item.eventDate}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteEventNews(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteAction, tint = StatusRejectedText)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        CreateAnnouncementDialog(
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showAnnouncementDialog = false },
            onSubmit = { t, tu, tp, b, bu, bp, pr, pin ->
                onCreateAnnouncement(t, tu, tp, b, bu, bp, pr, pin) { showAnnouncementDialog = false }
            }
        )
    }

    if (showCompetitionDialog) {
        CompetitionEditorDialog(
            strings = strings,
            paymentConfig = paymentConfig,
            isBusy = isBusy,
            onDismiss = { showCompetitionDialog = false },
            onSubmit = { t, tu, tp, cat, desc, venue, dt, dl, fee, epN, epT, jcN, jcT, st ->
                onCreateCompetition(t, tu, tp, cat, desc, venue, dt, dl, fee, epN, epT, jcN, jcT, st) {
                    showCompetitionDialog = false
                }
            }
        )
    }

    editingCompetition?.let { compToEdit ->
        CompetitionEditorDialog(
            strings = strings,
            paymentConfig = paymentConfig,
            isBusy = isBusy,
            existingCompetition = compToEdit,
            onDismiss = { editingCompetition = null },
            onSubmit = { t, tu, tp, cat, desc, venue, dt, dl, fee, epN, epT, jcN, jcT, st ->
                onUpdateCompetition(
                    compToEdit.id, t, tu, tp, cat, desc, venue, dt, dl, fee, epN, epT, jcN, jcT, st
                ) {
                    editingCompetition = null
                }
            }
        )
    }

    if (showResultDialog) {
        PublishResultDialog(
            strings = strings,
            competitions = competitions,
            isBusy = isBusy,
            onDismiss = { showResultDialog = false },
            onSubmit = { comp, pos, name, father, mad, dist, score, rem ->
                onPublishResult(comp, pos, name, father, mad, dist, score, rem) { showResultDialog = false }
            }
        )
    }

    if (showEventNewsDialog) {
        PublishEventNewsDialog(
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showEventNewsDialog = false },
            onSubmit = { type, t, tU, tP, b, bU, bP, date, venue ->
                onPublishEventNews(type, t, tU, tP, b, bU, bP, date, venue, "Rabitatul Madaris KPK", null) {
                    showEventNewsDialog = false
                }
            }
        )
    }

    if (showPaymentConfigDialog) {
        PaymentConfigDialog(
            strings = strings,
            current = paymentConfig,
            isBusy = isBusy,
            onDismiss = { showPaymentConfigDialog = false },
            onSubmit = { epN, epT, jcN, jcT, ins, insU, insP ->
                onSavePaymentConfig(epN, epT, jcN, jcT, ins, insU, insP) { showPaymentConfigDialog = false }
            }
        )
    }

    pendingMadrasaAction?.let { (madrasaId, targetStatus, madrasaTitle) ->
        val defaultNote = if (targetStatus == "approved") "Verified via Admin Dashboard" else "Rejected by Admin"
        AlertDialog(
            onDismissRequest = { pendingMadrasaAction = null },
            title = {
                Text(
                    if (targetStatus == "approved") strings.approveAction else strings.rejectAction,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(madrasaTitle, fontWeight = FontWeight.SemiBold)
                    Text(madrasaId, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = madrasaNoteInput,
                        onValueChange = { madrasaNoteInput = it },
                        label = { Text(strings.adminNotesLabel) },
                        placeholder = { Text(defaultNote) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (targetStatus == "approved") StatusApprovedText else StatusRejectedText
                    ),
                    onClick = {
                        onUpdateMadrasaStatus(madrasaId, targetStatus, madrasaNoteInput.ifBlank { defaultNote })
                        pendingMadrasaAction = null
                    }
                ) {
                    Text(strings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMadrasaAction = null }) { Text(strings.cancelAction) }
            }
        )
    }

    pendingVerifyAction?.let { (reg, targetStatus, defaultNote) ->
        AlertDialog(
            onDismissRequest = { pendingVerifyAction = null },
            title = {
                Text(
                    if (targetStatus == "VERIFIED") strings.approvePaymentAction else strings.rejectPaymentAction,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${reg.studentName} • ${reg.madrasaName}")
                    Text("${reg.paymentMethod} • Rs. ${reg.feeAmountPkr} • TID: ${reg.transactionId}", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = adminRemarkInput,
                        onValueChange = { adminRemarkInput = it },
                        label = {
                            Text(if (targetStatus == "REJECTED") strings.rejectionReasonLabel else strings.adminNotesLabel)
                        },
                        placeholder = { Text(defaultNote) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (targetStatus == "VERIFIED") StatusApprovedText else StatusRejectedText
                    ),
                    onClick = {
                        onVerifyPayment(reg.id, targetStatus, adminRemarkInput.ifBlank { defaultNote })
                        pendingVerifyAction = null
                    }
                ) {
                    Text(strings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVerifyAction = null }) { Text(strings.cancelAction) }
            }
        )
    }

    pendingRegApproval?.let { (reg, targetStatus, defaultNote) ->
        AlertDialog(
            onDismissRequest = { pendingRegApproval = null },
            title = {
                Text(
                    if (targetStatus == "APPROVED") strings.approveRegAction else strings.rejectRegAction,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${reg.studentName} s/o ${reg.fatherName}", fontWeight = FontWeight.SemiBold)
                    Text("${reg.madrasaName} • ${reg.competitionTitle}")
                    OutlinedTextField(
                        value = adminRemarkInput,
                        onValueChange = { adminRemarkInput = it },
                        label = {
                            Text(if (targetStatus == "REJECTED") strings.rejectionReasonLabel else strings.adminNotesLabel)
                        },
                        placeholder = { Text(defaultNote) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (targetStatus == "APPROVED") StatusApprovedText else StatusRejectedText
                    ),
                    onClick = {
                        onUpdateRegistrationApproval(
                            reg.id,
                            targetStatus,
                            reg.registrationNumber,
                            adminRemarkInput.ifBlank { defaultNote }
                        )
                        pendingRegApproval = null
                    }
                ) {
                    Text(strings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRegApproval = null }) { Text(strings.cancelAction) }
            }
        )
    }

    zoomedImage?.let { (title, url) ->
        ImageZoomDialog(
            title = title,
            imageUrl = url,
            closeLabel = strings.closeAction,
            errorMessage = strings.imageLoadErrorMsg,
            onDismiss = { zoomedImage = null }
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

@Composable
private fun AdminMadrasaCard(
    madrasa: Madrasa,
    application: MadrasaApplication?,
    strings: AppStrings,
    lang: AppLanguage,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val (tone, label) = when (madrasa.status) {
        "approved" -> StatusTone.APPROVED to strings.statusApproved
        "rejected" -> StatusTone.REJECTED to strings.statusRejected
        "suspended" -> StatusTone.REJECTED to strings.statusSuspended
        else -> StatusTone.PENDING to strings.statusPending
    }
    val nazim = application?.nazimName?.ifBlank { madrasa.displayNazim() } ?: madrasa.displayNazim()
    val tehsil = application?.tehsil?.ifBlank { madrasa.displayTehsil() } ?: madrasa.displayTehsil()
    val mobile = application?.mobileNumber?.ifBlank { madrasa.publicPhone } ?: madrasa.publicPhone
    val gmail = application?.gmailAddress.orEmpty()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(madrasa.wifaqNumber, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                StatusPill(label = label, tone = tone)
            }
            Text(madrasa.localizedName(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${strings.nazimNameLabel}: $nazim", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${strings.districtLabel}: ${madrasa.district}  •  ${strings.tehsilLabel}: $tehsil", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
                Text(mobile, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (gmail.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(4.dp))
                    Text(gmail, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.secondary)
                }
            }
            if (madrasa.adminNotes.isNotBlank()) {
                Text("${strings.adminNotesLabel}: ${madrasa.adminNotes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (madrasa.status != "approved") {
                    Button(enabled = !isBusy, onClick = onApprove) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.approveAction)
                    }
                }
                if (madrasa.status != "rejected") {
                    OutlinedButton(enabled = !isBusy, onClick = onReject) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.rejectAction)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminPaymentCard(
    reg: CompetitionRegistration,
    strings: AppStrings,
    isBusy: Boolean,
    onResolveStorageUrl: (storagePath: String, onResult: (Result<String>) -> Unit) -> Unit,
    onViewPhoto: (directUrl: String, storagePath: String) -> Unit,
    onViewReceipt: (directUrl: String, storagePath: String) -> Unit,
    onViewDocument: (directUrl: String, storagePath: String, mimeType: String) -> Unit,
    onViewGeneratedReceipt: () -> Unit,
    onVerifyPaymentClick: () -> Unit,
    onRejectPaymentClick: () -> Unit,
    onApproveRegClick: () -> Unit,
    onRejectRegClick: () -> Unit
) {
    val (payTone, payLabel) = when (reg.paymentStatus) {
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
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${reg.paymentMethod} • Rs. ${reg.feeAmountPkr}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                StatusPill(label = payLabel, tone = payTone)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (reg.registrationNumber.isNotBlank()) "${strings.regNumberLabel}: ${reg.registrationNumber}" else localizedCategory(reg.category, strings),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(label = regLabel, tone = regTone)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Student photo thumbnail (resolves private Storage path securely for verified admin)
                val hasPhoto = reg.studentPhotoUrl.isNotBlank() || reg.studentPhotoPath.isNotBlank()
                if (hasPhoto) {
                    var resolvedThumbUrl by remember(reg.id, reg.studentPhotoUrl, reg.studentPhotoPath) {
                        mutableStateOf(reg.studentPhotoUrl.ifBlank { null })
                    }
                    var thumbError by remember(reg.id, reg.studentPhotoUrl, reg.studentPhotoPath) {
                        mutableStateOf(false)
                    }
                    LaunchedEffect(reg.studentPhotoUrl, reg.studentPhotoPath) {
                        if (reg.studentPhotoUrl.isBlank() && reg.studentPhotoPath.isNotBlank()) {
                            onResolveStorageUrl(reg.studentPhotoPath) { res ->
                                res.onSuccess { url ->
                                    resolvedThumbUrl = url
                                    thumbError = false
                                }.onFailure {
                                    thumbError = true
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, GoldRich, RoundedCornerShape(10.dp))
                            .clickable { onViewPhoto(reg.studentPhotoUrl, reg.studentPhotoPath) },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            thumbError -> {
                                Icon(
                                    imageVector = Icons.Default.BrokenImage,
                                    contentDescription = strings.imageLoadErrorMsg,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            !resolvedThumbUrl.isNullOrBlank() -> {
                                AsyncImage(
                                    model = resolvedThumbUrl,
                                    contentDescription = strings.viewPhotoAction,
                                    contentScale = ContentScale.Crop,
                                    onError = { thumbError = true },
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                            else -> {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${reg.studentName} s/o ${reg.fatherName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(
                            label = if (reg.isPublicSubmission()) strings.publicSubmissionBadge else strings.madrasaPortalBadge,
                            tone = if (reg.isPublicSubmission()) StatusTone.GOLD else StatusTone.INFO
                        )
                    }
                    Text(
                        text = "${strings.ageLabel}: ${reg.age}" +
                            (if (reg.dateOfBirth.isNotBlank()) " • ${strings.dobLabel}: ${reg.dateOfBirth}" else "") +
                            (if (reg.darja.isNotBlank()) " • ${reg.darja}" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = listOfNotNull(
                            reg.district.takeIf { it.isNotBlank() },
                            reg.tehsil.takeIf { it.isNotBlank() }
                        ).joinToString(" • ").ifBlank { "KPK" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (reg.mobileNumber.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text(reg.mobileNumber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                        }
                    }
                    Text("${reg.madrasaName} (${reg.wifaqNumber})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(reg.competitionTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "TID: ${reg.transactionId}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (reg.senderAccountName.isNotBlank() || reg.senderPhone.isNotBlank()) {
                        Text(
                            text = "${reg.senderAccountName} ${reg.senderPhone}".trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (reg.receiptNote.isNotBlank()) {
                        Text(reg.receiptNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Image & Document Inspection Buttons (Photo, Receipt, Required Document)
            val hasPhotoBtn = reg.studentPhotoUrl.isNotBlank() || reg.studentPhotoPath.isNotBlank()
            val hasReceiptBtn = reg.paymentReceiptUrl.isNotBlank() || reg.paymentReceiptPath.isNotBlank()
            val hasDocBtn = reg.documentUrl.isNotBlank() || reg.documentPath.isNotBlank()
            if (hasPhotoBtn || hasReceiptBtn || hasDocBtn) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hasPhotoBtn) {
                        OutlinedButton(onClick = { onViewPhoto(reg.studentPhotoUrl, reg.studentPhotoPath) }) {
                            Icon(Icons.Default.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.viewPhotoAction)
                        }
                    }
                    if (hasReceiptBtn) {
                        OutlinedButton(onClick = { onViewReceipt(reg.paymentReceiptUrl, reg.paymentReceiptPath) }) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.viewReceiptAction)
                        }
                    }
                    if (hasDocBtn) {
                        OutlinedButton(onClick = { onViewDocument(reg.documentUrl, reg.documentPath, reg.documentMimeType) }) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.viewDocumentAction)
                        }
                    }
                }
            }

            if (reg.rejectionReason.isNotBlank()) {
                Text(
                    text = "${strings.rejectionReasonLabel}: ${reg.rejectionReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusRejectedText,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (reg.adminNotes.isNotBlank()) {
                Text(
                    text = "${strings.adminNotesLabel}: ${reg.adminNotes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            HorizontalDivider()

            // Payment verification actions
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (reg.paymentStatus != "VERIFIED") {
                    Button(enabled = !isBusy, onClick = onVerifyPaymentClick) {
                        Text(strings.approvePaymentAction)
                    }
                }
                if (reg.paymentStatus != "REJECTED") {
                    OutlinedButton(enabled = !isBusy, onClick = onRejectPaymentClick) {
                        Text(strings.rejectPaymentAction)
                    }
                }
            }

            // Registration approval actions
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (regStatus != "APPROVED") {
                    Button(
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusApprovedText),
                        onClick = onApproveRegClick
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.approveRegAction)
                    }
                }
                if (regStatus != "REJECTED") {
                    OutlinedButton(enabled = !isBusy, onClick = onRejectRegClick) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.rejectRegAction)
                    }
                }
            }

            if (reg.isReceiptAvailable()) {
                Button(
                    onClick = onViewGeneratedReceipt,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.viewDownloadReceipt)
                }
            }
        }
    }
}
