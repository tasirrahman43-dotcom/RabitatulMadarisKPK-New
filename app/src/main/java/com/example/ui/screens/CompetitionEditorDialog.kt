package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.data.Competition
import com.example.data.PaymentConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompetitionEditorDialog(
    strings: AppStrings,
    paymentConfig: PaymentConfig?,
    isBusy: Boolean,
    existingCompetition: Competition? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        titleUrdu: String,
        titlePashto: String,
        category: String,
        description: String,
        venue: String,
        eventDate: String,
        deadline: String,
        feePkr: Long,
        epNum: String,
        epTitle: String,
        jcNum: String,
        jcTitle: String,
        status: String
    ) -> Unit
) {
    var title by remember(existingCompetition) { mutableStateOf(existingCompetition?.title.orEmpty()) }
    var titleUrdu by remember(existingCompetition) { mutableStateOf(existingCompetition?.titleUrdu.orEmpty()) }
    var titlePashto by remember(existingCompetition) { mutableStateOf(existingCompetition?.titlePashto.orEmpty()) }
    var category by remember(existingCompetition) {
        mutableStateOf(
            existingCompetition?.category?.uppercase(Locale.ENGLISH)
                ?.takeIf { it in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH") }
                ?: "HIFZ"
        )
    }
    var description by remember(existingCompetition) { mutableStateOf(existingCompetition?.description.orEmpty()) }
    var venue by remember(existingCompetition) { mutableStateOf(existingCompetition?.venue.orEmpty()) }
    var eventDate by remember(existingCompetition) { mutableStateOf(existingCompetition?.eventDate.orEmpty()) }
    var deadline by remember(existingCompetition) { mutableStateOf(existingCompetition?.deadline.orEmpty()) }
    var fee by remember(existingCompetition) {
        mutableStateOf(existingCompetition?.feeAmountPkr?.toString() ?: "500")
    }
    var epNum by remember(existingCompetition, paymentConfig) {
        mutableStateOf(
            existingCompetition?.easypaisaNumber?.ifBlank { paymentConfig?.easypaisaNumber.orEmpty() }
                ?: paymentConfig?.easypaisaNumber.orEmpty()
        )
    }
    var epTitle by remember(existingCompetition, paymentConfig) {
        mutableStateOf(
            existingCompetition?.easypaisaTitle?.ifBlank { paymentConfig?.easypaisaTitle.orEmpty() }
                ?: paymentConfig?.easypaisaTitle.orEmpty()
        )
    }
    var jcNum by remember(existingCompetition, paymentConfig) {
        mutableStateOf(
            existingCompetition?.jazzcashNumber?.ifBlank { paymentConfig?.jazzcashNumber.orEmpty() }
                ?: paymentConfig?.jazzcashNumber.orEmpty()
        )
    }
    var jcTitle by remember(existingCompetition, paymentConfig) {
        mutableStateOf(
            existingCompetition?.jazzcashTitle?.ifBlank { paymentConfig?.jazzcashTitle.orEmpty() }
                ?: paymentConfig?.jazzcashTitle.orEmpty()
        )
    }
    var status by remember(existingCompetition) {
        mutableStateOf(existingCompetition?.normalizedStatus() ?: "OPEN")
    }
    var showEventDatePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (existingCompetition == null) strings.createCompetition else strings.editCompetition,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.competitionDetailsSectionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("${strings.titleLabel} (English) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("comp_title_input")
                )
                OutlinedTextField(
                    value = titleUrdu,
                    onValueChange = { titleUrdu = it },
                    label = { Text("${strings.titleLabel} (اردو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titlePashto,
                    onValueChange = { titlePashto = it },
                    label = { Text("${strings.titleLabel} (پښتو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = category == code,
                            onClick = { category = code },
                            label = { Text(label) },
                            modifier = Modifier.testTag("comp_cat_$code")
                        )
                    }
                }

                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("${strings.venueLabel} *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("comp_venue_input")
                )

                // Competition Date Picker Row
                OutlinedButton(
                    onClick = { showEventDatePicker = true },
                    modifier = Modifier.fillMaxWidth().testTag("comp_event_date_btn")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (eventDate.isBlank()) {
                            "${strings.dateLabel} * (${strings.selectDateHint})"
                        } else {
                            "${strings.dateLabel}: $eventDate"
                        }
                    )
                }

                // Registration Deadline Picker Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDeadlinePicker = true },
                        modifier = Modifier.weight(1f).testTag("comp_deadline_btn")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (deadline.isBlank()) {
                                "${strings.deadlineLabel} (${strings.selectDateHint})"
                            } else {
                                "${strings.deadlineLabel}: $deadline"
                            }
                        )
                    }
                    if (deadline.isNotBlank()) {
                        IconButton(onClick = { deadline = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings.clearDeadlineAction)
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.bodyLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text(
                    text = strings.competitionPaymentSectionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )

                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it.filter(Char::isDigit).take(6) },
                    label = { Text("${strings.feePkr} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("comp_fee_input")
                )
                OutlinedTextField(
                    value = epNum,
                    onValueChange = { epNum = it },
                    label = { Text("${strings.easypaisaLabel} ${strings.accountNumberLabel}") },
                    placeholder = { Text("03XX-XXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("comp_easypaisa_input")
                )
                OutlinedTextField(
                    value = epTitle,
                    onValueChange = { epTitle = it },
                    label = { Text("${strings.easypaisaLabel} ${strings.accountTitleLabel}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jcNum,
                    onValueChange = { jcNum = it },
                    label = { Text("${strings.jazzcashLabel} ${strings.accountNumberLabel}") },
                    placeholder = { Text("03XX-XXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("comp_jazzcash_input")
                )
                OutlinedTextField(
                    value = jcTitle,
                    onValueChange = { jcTitle = it },
                    label = { Text("${strings.jazzcashLabel} ${strings.accountTitleLabel}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text(
                    text = strings.competitionStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "DRAFT" to strings.statusDraft,
                        "OPEN" to strings.statusOpen,
                        "CLOSED" to strings.statusClosed,
                        "COMPLETED" to strings.statusCompleted
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = status == code,
                            onClick = { status = code },
                            label = { Text(label) },
                            modifier = Modifier.testTag("comp_status_$code")
                        )
                    }
                }

                if (isBusy) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(strings.loadingText, style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val feeVal = fee.toLongOrNull() ?: 0L
                    if (title.trim().length < 2 || venue.trim().length < 2 || eventDate.trim().length < 4 || feeVal !in 0..100000) {
                        errorText = strings.requiredFieldsError
                    } else {
                        errorText = null
                        onSubmit(
                            title, titleUrdu, titlePashto, category, description, venue, eventDate,
                            deadline, feeVal, epNum, epTitle, jcNum, jcTitle, status
                        )
                    }
                },
                modifier = Modifier.testTag("comp_save_btn")
            ) {
                Text(
                    when {
                        existingCompetition != null -> strings.saveAction
                        status == "DRAFT" -> strings.saveAsDraftAction
                        else -> strings.publishAction
                    }
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )

    if (showEventDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showEventDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { eventDate = formatIsoDate(it) }
                        showEventDatePicker = false
                    }
                ) { Text(strings.confirmAction) }
            },
            dismissButton = {
                TextButton(onClick = { showEventDatePicker = false }) { Text(strings.cancelAction) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDeadlinePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDeadlinePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { deadline = formatIsoDate(it) }
                        showDeadlinePicker = false
                    }
                ) { Text(strings.confirmAction) }
            },
            dismissButton = {
                TextButton(onClick = { showDeadlinePicker = false }) { Text(strings.cancelAction) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

private fun formatIsoDate(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}
