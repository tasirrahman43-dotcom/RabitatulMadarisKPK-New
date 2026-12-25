package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.Competition
import com.example.data.DEMO_TEST_COMPETITION
import com.example.data.KPK_DISTRICTS
import com.example.data.Madrasa
import com.example.data.PaymentConfig
import com.example.data.UiState
import com.example.ui.components.PaymentAccountsCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldRich
import com.example.ui.theme.StatusApprovedText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentRegistrationDialog(
    strings: AppStrings,
    lang: AppLanguage,
    madrasa: Madrasa?,
    openCompetitions: List<Competition>,
    initialCompetition: Competition?,
    paymentConfig: PaymentConfig?,
    isBusy: Boolean,
    studentPhotoUri: Uri?,
    paymentReceiptUri: Uri?,
    documentUri: Uri?,
    documentName: String,
    isCopyingPhoto: Boolean = false,
    isCopyingReceipt: Boolean = false,
    isCopyingDocument: Boolean = false,
    onPickStudentPhoto: () -> Unit,
    onPickPaymentReceipt: () -> Unit,
    onPickDocument: () -> Unit,
    onClearDocument: () -> Unit,
    competitionsState: UiState<List<Competition>> = UiState.Success(openCompetitions),
    onRefreshCompetitions: () -> Unit = {},
    onDismiss: () -> Unit,
    onCopied: (String) -> Unit,
    onSubmit: (
        competition: Competition,
        studentName: String,
        fatherName: String,
        madrasaName: String,
        wifaqNumber: String,
        district: String,
        tehsil: String,
        dateOfBirth: String,
        mobileNumber: String,
        age: Int,
        category: String,
        darja: String,
        paymentMethod: String,
        senderAccountName: String,
        senderPhone: String,
        transactionId: String,
        receiptNote: String,
        studentPhotoUri: Uri,
        paymentReceiptUri: Uri,
        documentUri: Uri?
    ) -> Unit
) {
    val availableCompetitions = remember(openCompetitions, initialCompetition) {
        val base = if (initialCompetition != null) {
            if (openCompetitions.none { it.id == initialCompetition.id }) {
                listOf(initialCompetition) + openCompetitions
            } else {
                openCompetitions
            }
        } else {
            openCompetitions + DEMO_TEST_COMPETITION
        }
        base.distinctBy { it.id }
    }

    var selectedCompetitionId by rememberSaveable(initialCompetition?.id) {
        mutableStateOf(initialCompetition?.id)
    }
    val selectedCompetition = remember(selectedCompetitionId, availableCompetitions, initialCompetition) {
        when (val id = selectedCompetitionId) {
            null -> null
            else -> availableCompetitions.firstOrNull { it.id == id }
                ?: initialCompetition?.takeIf { it.id == id }
        }
    }

    var wifaqNumber by rememberSaveable(madrasa?.id) { mutableStateOf(madrasa?.wifaqNumber.orEmpty()) }
    var madrasaName by rememberSaveable(madrasa?.id) { mutableStateOf(madrasa?.name.orEmpty()) }
    var studentName by rememberSaveable { mutableStateOf("") }
    var fatherName by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var dateOfBirth by rememberSaveable { mutableStateOf("") }
    var showDobPicker by rememberSaveable { mutableStateOf(false) }

    var district by rememberSaveable(madrasa?.id) {
        mutableStateOf(madrasa?.district?.ifBlank { KPK_DISTRICTS.first() } ?: KPK_DISTRICTS.first())
    }
    var districtExpanded by remember { mutableStateOf(false) }
    var tehsil by rememberSaveable(madrasa?.id) { mutableStateOf(madrasa?.displayTehsil().orEmpty()) }
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var darja by rememberSaveable { mutableStateOf("") }

    var category by rememberSaveable(selectedCompetition?.id) {
        mutableStateOf(
            selectedCompetition?.category?.uppercase()
                ?.takeIf { it in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH") }
                ?: "HIFZ"
        )
    }

    var method by rememberSaveable { mutableStateOf("EASYPAISA") }
    var senderName by rememberSaveable { mutableStateOf("") }
    var senderPhone by rememberSaveable { mutableStateOf("") }
    var transactionId by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (selectedCompetition == null) {
                        strings.activeCompetitionsStepTitle
                    } else {
                        strings.homeStudentRegTitle
                    },
                    fontWeight = FontWeight.Bold
                )
                if (madrasa == null) {
                    StatusPill(label = strings.noGmailRequiredBadge, tone = StatusTone.APPROVED)
                }
            }
        },
        text = {
            val picked = selectedCompetition
            when {
                picked == null && competitionsState is UiState.Loading && availableCompetitions.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = strings.loadingCompetitionsMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                picked == null && competitionsState is UiState.Error && availableCompetitions.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = competitionsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(
                            onClick = onRefreshCompetitions,
                            modifier = Modifier.fillMaxWidth().testTag("reg_retry_competitions_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.retryAction)
                        }
                    }
                }
                picked == null && availableCompetitions.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.noOpenCompetitionsMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onRefreshCompetitions,
                            modifier = Modifier.fillMaxWidth().testTag("reg_refresh_competitions_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.refreshAction)
                        }
                    }
                }
                picked == null -> {
                    // STEP 1: Display ALL active competitions for student to select
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.activeCompetitionsStepHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onRefreshCompetitions,
                                modifier = Modifier.testTag("reg_refresh_competitions_icon")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = strings.refreshAction)
                            }
                        }
                        if (competitionsState is UiState.Loading) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = strings.loadingCompetitionsMsg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (competitionsState is UiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = competitionsState.message,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onRefreshCompetitions) {
                                        Text(strings.retryAction)
                                    }
                                }
                            }
                        }
                        availableCompetitions.forEach { comp ->
                            ActiveCompetitionSelectCard(
                                comp = comp,
                                strings = strings,
                                lang = lang,
                                onSelect = {
                                    selectedCompetitionId = comp.id
                                    category = comp.category.uppercase()
                                        .takeIf { it in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH") }
                                        ?: category
                                }
                            )
                        }
                    }
                }
                else -> {
                    // STEP 2: Full Student Registration Form for selected competition
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isDemo = picked.isDemoCompetition()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDemo) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(
                                width = if (isDemo) 1.5.dp else 1.dp,
                                color = if (isDemo) GoldRich else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isDemo) {
                                        StatusPill(label = strings.demoBadgeLabel, tone = StatusTone.GOLD)
                                    }
                                    StatusPill(label = localizedCategory(picked.category, strings), tone = StatusTone.INFO)
                                    Text(
                                        text = "${strings.feePkr}: Rs. ${picked.feeAmountPkr}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDemo) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                                Text(
                                    text = picked.localizedTitle(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDemo) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (isDemo) {
                                    Text(
                                        text = strings.demoNotPublishedNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                } else if (picked.venue.isNotBlank() || picked.eventDate.isNotBlank()) {
                                    Text(
                                        text = listOfNotNull(
                                            picked.venue.takeIf { it.isNotBlank() },
                                            picked.eventDate.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                if (availableCompetitions.size > 1 || initialCompetition == null) {
                                    TextButton(
                                        onClick = { selectedCompetitionId = null },
                                        modifier = Modifier.testTag("reg_change_competition_btn")
                                    ) {
                                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.changeCompetitionAction)
                                    }
                                }
                            }
                        }

                    // SECTION 1: STUDENT & MADRASA DETAILS (ALL 12 FIELDS)
                    Text(
                        text = strings.sectionStudentDetails,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    // 1. Wifaq Affiliation Number
                    OutlinedTextField(
                        value = wifaqNumber,
                        onValueChange = { wifaqNumber = it },
                        label = { Text("${strings.wifaqNoLabel} *") },
                        placeholder = { Text("WIFAQ-KPK-12345") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_wifaq_no")
                    )
                    // 2. Madrasa Full Name
                    OutlinedTextField(
                        value = madrasaName,
                        onValueChange = { madrasaName = it },
                        label = { Text("${strings.madrasaNameLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_madrasa_name")
                    )
                    // 3. Student Full Name
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("${strings.studentNameLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_student_name")
                    )
                    // 4. Father's Name
                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text("${strings.fatherNameLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_father_name")
                    )
                    // 5. Age & Optional Darja
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = age,
                            onValueChange = { age = it.filter(Char::isDigit).take(2) },
                            label = { Text("${strings.ageLabel} *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("reg_student_age")
                        )
                        OutlinedTextField(
                            value = darja,
                            onValueChange = { darja = it },
                            label = { Text(strings.darjaLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    // 6. Date of Birth (Material 3 DatePickerDialog)
                    OutlinedButton(
                        onClick = { showDobPicker = true },
                        modifier = Modifier.fillMaxWidth().testTag("reg_dob_picker_btn")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (dateOfBirth.isBlank()) {
                                "${strings.dobLabel} * (${strings.selectDobAction})"
                            } else {
                                "${strings.dobLabel}: $dateOfBirth"
                            }
                        )
                    }
                    // 7. District Dropdown
                    ExposedDropdownMenuBox(
                        expanded = districtExpanded,
                        onExpandedChange = { districtExpanded = !districtExpanded }
                    ) {
                        OutlinedTextField(
                            value = district,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("${strings.districtLabel} *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = districtExpanded,
                            onDismissRequest = { districtExpanded = false }
                        ) {
                            KPK_DISTRICTS.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d) },
                                    onClick = {
                                        district = d
                                        districtExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    // 8. Tehsil
                    OutlinedTextField(
                        value = tehsil,
                        onValueChange = { tehsil = it },
                        label = { Text("${strings.tehsilLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_tehsil_input")
                    )
                    // 9. Mobile Number
                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { mobileNumber = it },
                        label = { Text("${strings.mobileNumberLabel} *") },
                        placeholder = { Text("03XX-XXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_mobile_input")
                    )
                    // 10. Competition Category
                    Text(
                        text = "${strings.competitionCategoryLabel} *",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "HIFZ" to strings.catHifz,
                            "QIRAAT" to strings.catQiraat,
                            "NAAT" to strings.catNaat,
                            "SPEECH" to strings.catSpeech
                        ).forEach { (code, lbl) ->
                            FilterChip(
                                selected = category == code,
                                onClick = { category = code },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("reg_cat_$code")
                            )
                        }
                    }

                    // 11. Student Photograph Upload
                    ImageUploadBox(
                        label = "${strings.uploadStudentPhoto} *",
                        changeLabel = strings.changeStudentPhoto,
                        selectedLabel = strings.photoSelectedLabel,
                        errorLabel = strings.imageLoadErrorMsg,
                        uri = studentPhotoUri,
                        isPhoto = true,
                        isCopying = isCopyingPhoto,
                        testTag = "upload_student_photo_btn",
                        onPick = onPickStudentPhoto
                    )

                    // 12. Optional Required Documents Upload (Image or PDF)
                    DocumentUploadBox(
                        label = strings.uploadDocumentAction,
                        changeLabel = strings.changeDocumentAction,
                        selectedLabel = strings.documentSelectedLabel,
                        hintLabel = strings.documentHintLabel,
                        fileName = documentName,
                        uri = documentUri,
                        isCopying = isCopyingDocument,
                        clearDesc = strings.cancelAction,
                        onClear = onClearDocument,
                        onPick = onPickDocument
                    )

                    HorizontalDivider()

                    // SECTION 2: PAYMENT SECTION
                    Text(
                        text = strings.sectionPaymentDetails,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    val activeComp = selectedCompetition
                    if (activeComp != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${strings.feePkr}: Rs. ${activeComp.feeAmountPkr}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        PaymentAccountsCard(
                            strings = strings,
                            lang = lang,
                            paymentConfig = paymentConfig,
                            easypaisaFallbackNumber = activeComp.easypaisaNumber,
                            easypaisaFallbackTitle = activeComp.easypaisaTitle,
                            jazzcashFallbackNumber = activeComp.jazzcashNumber,
                            jazzcashFallbackTitle = activeComp.jazzcashTitle,
                            onCopied = onCopied
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = method == "EASYPAISA",
                            onClick = { method = "EASYPAISA" },
                            label = { Text(strings.easypaisaLabel) }
                        )
                        FilterChip(
                            selected = method == "JAZZCASH",
                            onClick = { method = "JAZZCASH" },
                            label = { Text(strings.jazzcashLabel) }
                        )
                    }
                    OutlinedTextField(
                        value = transactionId,
                        onValueChange = { transactionId = it },
                        label = { Text("${strings.transactionIdLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_transaction_id")
                    )
                    OutlinedTextField(
                        value = senderName,
                        onValueChange = { senderName = it },
                        label = { Text(strings.senderNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = senderPhone,
                        onValueChange = { senderPhone = it },
                        label = { Text(strings.senderPhoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Payment Receipt / Screenshot Upload
                    ImageUploadBox(
                        label = "${strings.uploadPaymentReceipt} *",
                        changeLabel = strings.changePaymentReceipt,
                        selectedLabel = strings.receiptSelectedLabel,
                        errorLabel = strings.imageLoadErrorMsg,
                        uri = paymentReceiptUri,
                        isPhoto = false,
                        isCopying = isCopyingReceipt,
                        testTag = "upload_payment_receipt_btn",
                        onPick = onPickPaymentReceipt
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.receiptNoteLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = strings.uploadingSubmissionMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedCompetition != null) {
                Button(
                    enabled = !isBusy && !isCopyingPhoto && !isCopyingReceipt && !isCopyingDocument,
                    onClick = {
                        val comp = selectedCompetition
                        val ageInt = age.toIntOrNull() ?: 0
                        val photo = studentPhotoUri
                        val receipt = paymentReceiptUri
                        when {
                            comp == null ||
                                wifaqNumber.trim().length < 3 ||
                                madrasaName.trim().length < 2 ||
                                studentName.trim().length < 2 ||
                                fatherName.trim().length < 2 ||
                                ageInt !in 5..35 ||
                                tehsil.trim().length < 2 ||
                                district.trim().length < 2 ||
                                transactionId.trim().length < 4 -> {
                                errorText = strings.requiredFieldsError
                            }
                            dateOfBirth.trim().length < 6 -> {
                                errorText = strings.missingDobError
                            }
                            mobileNumber.trim().length < 7 -> {
                                errorText = strings.missingMobileError
                            }
                            photo == null -> {
                                errorText = strings.missingPhotoError
                            }
                            receipt == null -> {
                                errorText = strings.missingReceiptError
                            }
                            else -> {
                                errorText = null
                                onSubmit(
                                    comp,
                                    studentName,
                                    fatherName,
                                    madrasaName,
                                    wifaqNumber,
                                    district,
                                    tehsil,
                                    dateOfBirth,
                                    mobileNumber,
                                    ageInt,
                                    category,
                                    darja,
                                    method,
                                    senderName,
                                    senderPhone,
                                    transactionId,
                                    note,
                                    photo,
                                    receipt,
                                    documentUri
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("submit_student_reg_btn")
                ) {
                    Text(strings.submitAction)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )

    if (showDobPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dateOfBirth = fmt.format(Date(millis))
                            val dobCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            val nowCal = Calendar.getInstance()
                            var computedAge = nowCal.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR)
                            if (nowCal.get(Calendar.DAY_OF_YEAR) < dobCal.get(Calendar.DAY_OF_YEAR)) {
                                computedAge -= 1
                            }
                            if (computedAge in 5..35) {
                                age = computedAge.toString()
                            }
                        }
                        showDobPicker = false
                    }
                ) {
                    Text(strings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) { Text(strings.cancelAction) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveCompetitionSelectCard(
    comp: Competition,
    strings: AppStrings,
    lang: AppLanguage,
    onSelect: () -> Unit
) {
    val isDemo = comp.isDemoCompetition()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("select_active_comp_${comp.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isDemo) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isDemo) 1.5.dp else 1.dp,
            color = if (isDemo) GoldRich else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isDemo) {
                    StatusPill(label = strings.demoBadgeLabel, tone = StatusTone.GOLD)
                }
                StatusPill(label = localizedCategory(comp.category, strings), tone = StatusTone.INFO)
                StatusPill(label = strings.statusOpen, tone = StatusTone.APPROVED)
            }
            Text(
                text = comp.localizedTitle(lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (isDemo) {
                Text(
                    text = strings.demoNotPublishedNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Medium
                )
            }
            if (comp.venue.isNotBlank() || comp.eventDate.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = listOfNotNull(
                            comp.venue.takeIf { it.isNotBlank() },
                            comp.eventDate.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (comp.deadline.isNotBlank()) {
                Text(
                    text = "${strings.deadlineLabel}: ${comp.deadline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.feePkr}: Rs. ${comp.feeAmountPkr}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Button(
                    onClick = onSelect,
                    modifier = Modifier.testTag("select_active_comp_btn_${comp.id}")
                ) {
                    Text(strings.selectThisCompetitionAction)
                }
            }
        }
    }
}

@Composable
private fun ImageUploadBox(
    label: String,
    changeLabel: String,
    selectedLabel: String,
    errorLabel: String,
    uri: Uri?,
    isPhoto: Boolean,
    isCopying: Boolean,
    testTag: String,
    onPick: () -> Unit
) {
    var loadFailed by remember(uri) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                loadFailed -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                uri != null -> StatusApprovedText.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isCopying) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (uri != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (loadFailed) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = errorLabel,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        )
                    } else {
                        AsyncImage(
                            model = uri,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            onSuccess = { loadFailed = false },
                            onError = { loadFailed = true },
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, GoldRich, RoundedCornerShape(8.dp))
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (loadFailed) Icons.Default.BrokenImage else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (loadFailed) MaterialTheme.colorScheme.error else StatusApprovedText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (loadFailed) errorLabel else selectedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (loadFailed) MaterialTheme.colorScheme.error else StatusApprovedText
                        )
                    }
                }
            }
            OutlinedButton(
                enabled = !isCopying,
                onClick = onPick,
                modifier = Modifier.fillMaxWidth().testTag(testTag)
            ) {
                Icon(
                    imageVector = if (isPhoto) Icons.Default.AddAPhoto else Icons.Default.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (uri == null) label else changeLabel)
            }
        }
    }
}

@Composable
private fun DocumentUploadBox(
    label: String,
    changeLabel: String,
    selectedLabel: String,
    hintLabel: String,
    fileName: String,
    uri: Uri?,
    isCopying: Boolean,
    clearDesc: String,
    onClear: () -> Unit,
    onPick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (uri != null) StatusApprovedText.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = hintLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isCopying) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (uri != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = StatusApprovedText,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = StatusApprovedText
                        )
                        if (fileName.isNotBlank()) {
                            Text(
                                text = fileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Close, contentDescription = clearDesc)
                    }
                }
            }
            OutlinedButton(
                enabled = !isCopying,
                onClick = onPick,
                modifier = Modifier.fillMaxWidth().testTag("upload_document_btn")
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (uri == null) label else changeLabel)
            }
        }
    }
}
