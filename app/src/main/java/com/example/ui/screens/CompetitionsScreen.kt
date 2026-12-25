package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.Competition
import com.example.data.CompetitionRegistration
import com.example.data.CompetitionResult
import com.example.data.Madrasa
import com.example.data.PaymentConfig
import com.example.data.RegistrationStatusRecord
import com.example.data.UiState
import com.example.ui.components.BannerHeaderCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingBanner
import com.example.ui.components.PaymentAccountsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldRich
import com.example.ui.theme.StatusRejectedText

@Composable
fun CompetitionsScreen(
    strings: AppStrings,
    lang: AppLanguage,
    competitionsState: UiState<List<Competition>>,
    resultsState: UiState<List<CompetitionResult>>,
    paymentConfigState: UiState<PaymentConfig?>,
    approvedMadrasa: Madrasa?,
    localSubmissions: List<CompetitionRegistration>,
    isBusy: Boolean,
    onOpenStudentRegistration: (Competition?) -> Unit,
    onLookupStatus: (regNumber: String, onResult: (RegistrationStatusRecord?) -> Unit) -> Unit,
    onRefreshCompetitions: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Competitions, 1 = Results
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showStatusLookup by remember { mutableStateOf(false) }
    var statusLookupSeed by remember { mutableStateOf("") }
    var activeReceiptReg by remember { mutableStateOf<CompetitionRegistration?>(null) }

    val paymentConfig = (paymentConfigState as? UiState.Success)?.data
    val allCompetitions = (competitionsState as? UiState.Success)?.data.orEmpty()
    val publishedCompetitions = remember(allCompetitions) { allCompetitions.filter { !it.isDraft() } }
    val openCompetitions = remember(publishedCompetitions) { publishedCompetitions.filter { it.isOpenForRegistration() } }
    val competitions = publishedCompetitions
        .filter { selectedCategory == "ALL" || it.category.equals(selectedCategory, ignoreCase = true) }
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
        .filter { selectedCategory == "ALL" || it.category.equals(selectedCategory, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("competitions_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                BannerHeaderCard(
                    drawableRes = R.drawable.img_competition_banner,
                    title = if (selectedSubTab == 0) strings.competitionsTab else strings.resultsTab,
                    subtitle = "${strings.catHifz}  •  ${strings.catQiraat}  •  ${strings.catNaat}  •  ${strings.catSpeech}",
                    badge = strings.wifaqBadge
                )
            }
        }

        // Quick Student Registration + Status Lookup Bar (No Gmail Login Required)
        item {
            Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (openCompetitions.isEmpty()) onRefreshCompetitions()
                        onOpenStudentRegistration(null)
                    },
                    modifier = Modifier.weight(1f).testTag("comp_open_student_reg_btn")
                ) {
                    Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.homeStudentRegTitle, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        statusLookupSeed = localSubmissions.firstOrNull()?.registrationNumber.orEmpty()
                        showStatusLookup = true
                    },
                    modifier = Modifier.testTag("comp_check_status_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = strings.checkRegStatusBtn, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.checkRegStatusBtn, maxLines = 1)
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("tab_competitions")
                ) {
                    Text(strings.competitionsTab)
                }
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("tab_results")
                ) {
                    Text(strings.resultsTab)
                }
            }
        }

        item {
            val categories = listOf(
                "ALL" to strings.catAll,
                "HIFZ" to strings.catHifz,
                "QIRAAT" to strings.catQiraat,
                "NAAT" to strings.catNaat,
                "SPEECH" to strings.catSpeech
            )
            LazyRow(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { (code, label) ->
                    FilterChip(
                        selected = selectedCategory == code,
                        onClick = { selectedCategory = code },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (selectedSubTab == 0) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    PaymentAccountsCard(
                        strings = strings,
                        lang = lang,
                        paymentConfig = paymentConfig,
                        onCopied = onMessage
                    )
                }
            }

            if (localSubmissions.isNotEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        SectionHeader(title = strings.myDeviceSubmissionsTitle)
                    }
                }
                items(localSubmissions.take(5), key = { "local_${it.registrationNumber}" }) { reg ->
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        LocalStudentSlipCard(
                            reg = reg,
                            strings = strings,
                            isBusy = isBusy,
                            onRefreshStatus = {
                                onLookupStatus(reg.registrationNumber) { found ->
                                    if (found != null) {
                                        onMessage("${found.registrationNumber}: ${found.registrationStatus} (${found.paymentStatus})")
                                    }
                                }
                            },
                            onViewSlip = { activeReceiptReg = reg }
                        )
                    }
                }
            }

            when (competitionsState) {
                is UiState.Loading -> item { LoadingBanner(strings.loadingText) }
                is UiState.Error -> item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        ErrorBanner(competitionsState.message)
                    }
                }
                is UiState.Success -> {
                    if (competitions.isEmpty()) {
                        item {
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                EmptyStateCard(
                                    icon = Icons.Default.MenuBook,
                                    title = strings.noCompetitionsYet,
                                    hint = strings.noCompetitionsHint
                                )
                            }
                        }
                    } else {
                        items(competitions, key = { it.id }) { comp ->
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                CompetitionCard(
                                    comp = comp,
                                    strings = strings,
                                    lang = lang,
                                    onRegisterClick = {
                                        onOpenStudentRegistration(comp)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (resultsState) {
                is UiState.Loading -> item { LoadingBanner(strings.loadingText) }
                is UiState.Error -> item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        ErrorBanner(resultsState.message)
                    }
                }
                is UiState.Success -> {
                    if (results.isEmpty()) {
                        item {
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                EmptyStateCard(
                                    icon = Icons.Default.EmojiEvents,
                                    title = strings.noResultsYet,
                                    hint = strings.noResultsHint
                                )
                            }
                        }
                    } else {
                        items(results, key = { it.id }) { res ->
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                ResultPodiumCard(res = res, strings = strings)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showStatusLookup) {
        RegistrationStatusLookupDialog(
            strings = strings,
            isBusy = isBusy,
            initialRegNo = statusLookupSeed,
            onDismiss = { showStatusLookup = false },
            onLookup = onLookupStatus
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
private fun LocalStudentSlipCard(
    reg: CompetitionRegistration,
    strings: AppStrings,
    isBusy: Boolean,
    onRefreshStatus: () -> Unit,
    onViewSlip: () -> Unit
) {
    val (payTone, payLabel) = when (reg.paymentStatus) {
        "VERIFIED" -> StatusTone.APPROVED to strings.paymentVerified
        "REJECTED" -> StatusTone.REJECTED to strings.paymentRejected
        else -> StatusTone.PENDING to strings.paymentPending
    }
    val (regTone, regLabel) = when (reg.effectiveRegistrationStatus()) {
        "APPROVED" -> StatusTone.APPROVED to strings.regStatusApproved
        "REJECTED" -> StatusTone.REJECTED to strings.regStatusRejected
        else -> StatusTone.PENDING to strings.regStatusPending
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (reg.isReceiptAvailable()) 1.5.dp else 1.dp,
            color = if (reg.isReceiptAvailable()) MaterialTheme.colorScheme.primary else GoldRich.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reg.registrationNumber,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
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
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, GoldRich, RoundedCornerShape(8.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(reg.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${reg.competitionTitle} • ${localizedCategory(reg.category, strings)}", style = MaterialTheme.typography.bodySmall)
                }
                StatusPill(label = payLabel, tone = payTone)
            }
            if (reg.rejectionReason.isNotBlank()) {
                Text(
                    text = "${strings.rejectionReasonLabel}: ${reg.rejectionReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusRejectedText
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onRefreshStatus,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.refreshStatusAction, maxLines = 1)
                }
                Button(
                    onClick = onViewSlip,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openReceiptSlipAction, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CompetitionCard(
    comp: Competition,
    strings: AppStrings,
    lang: AppLanguage,
    onRegisterClick: () -> Unit
) {
    val normStatus = comp.normalizedStatus()
    val statusTone = when (normStatus) {
        "OPEN" -> StatusTone.APPROVED
        "COMPLETED" -> StatusTone.GOLD
        else -> StatusTone.REJECTED
    }
    val statusLabel = when (normStatus) {
        "OPEN" -> strings.statusOpen
        "COMPLETED" -> strings.statusCompleted
        else -> strings.statusClosed
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = localizedCategory(comp.category, strings), tone = StatusTone.INFO)
                StatusPill(label = statusLabel, tone = statusTone)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = comp.localizedTitle(lang),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (comp.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = comp.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${strings.venueLabel}: ${comp.venue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${strings.dateLabel}: ${comp.eventDate}" +
                        if (comp.deadline.isNotBlank()) "  •  ${strings.deadlineLabel}: ${comp.deadline}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${strings.feePkr}: Rs. ${comp.feeAmountPkr}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                if (comp.isOpenForRegistration()) {
                    Button(
                        onClick = onRegisterClick,
                        modifier = Modifier.testTag("register_student_btn_${comp.id}")
                    ) {
                        Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.registerStudent)
                    }
                }
            }
            if (comp.isOpenForRegistration()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.noGmailRequiredBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ResultPodiumCard(
    res: CompetitionResult,
    strings: AppStrings
) {
    val badgeColor = when (res.position) {
        1L -> GoldRich
        2L -> Color(0xFF7B8794)
        3L -> Color(0xFFB07246)
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (res.position == 1L) 1.5.dp else 1.dp,
            color = if (res.position == 1L) GoldRich else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${res.position}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(label = localizedCategory(res.category, strings), tone = StatusTone.INFO)
                    if (res.score > 0.0) {
                        StatusPill(label = "${strings.scoreLabel}: ${res.score}", tone = StatusTone.GOLD)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = res.studentName + if (res.fatherName.isNotBlank()) " s/o ${res.fatherName}" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${res.madrasaName}  •  ${res.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = res.competitionTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
