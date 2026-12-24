package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.data.CompetitionRegistration
import com.example.data.RegistrationStatusRecord
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldRich
import com.example.ui.theme.StatusApprovedText
import com.example.ui.theme.StatusRejectedText

@Suppress("DEPRECATION")
@Composable
fun SubmissionConfirmationDialog(
    registration: CompetitionRegistration,
    strings: AppStrings,
    onViewSlip: () -> Unit,
    onDismiss: () -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val regNo = registration.registrationNumber

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = strings.submissionSuccessTitle,
                tint = StatusApprovedText,
                modifier = Modifier.size(40.dp)
            )
        },
        title = {
            Text(
                text = strings.submissionSuccessTitle,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.regNumberLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = regNo,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(regNo))
                                onCopied("${strings.copiedMsg}: $regNo")
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction)
                        }
                    }
                }

                if (registration.isDemoSubmission()) {
                    StatusPill(label = strings.demoBadgeLabel, tone = StatusTone.GOLD)
                }
                StatusPill(label = strings.statusPending, tone = StatusTone.PENDING)

                Text(
                    text = if (registration.isDemoSubmission()) strings.demoSubmissionNotice else strings.submissionPendingNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                HorizontalDivider()

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${strings.studentNameLabel}: ${registration.studentName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("${strings.fatherNameLabel}: ${registration.fatherName}", style = MaterialTheme.typography.bodySmall)
                    Text("${strings.madrasaNameLabel}: ${registration.madrasaName} (${registration.wifaqNumber})", style = MaterialTheme.typography.bodySmall)
                    Text("${strings.competitionsTab}: ${registration.competitionTitle}", style = MaterialTheme.typography.bodySmall)
                    Text("${strings.feePkr}: Rs. ${registration.feeAmountPkr} (${registration.paymentMethod})", style = MaterialTheme.typography.bodySmall)
                    Text("TID: ${registration.transactionId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewSlip,
                modifier = Modifier.testTag("confirm_view_slip_btn")
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.openReceiptSlipAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeAction) }
        }
    )
}

@Composable
fun RegistrationStatusLookupDialog(
    strings: AppStrings,
    isBusy: Boolean,
    initialRegNo: String = "",
    onDismiss: () -> Unit,
    onLookup: (regNo: String, onResult: (RegistrationStatusRecord?) -> Unit) -> Unit
) {
    var regInput by remember(initialRegNo) { mutableStateOf(initialRegNo) }
    var lookupResult by remember { mutableStateOf<RegistrationStatusRecord?>(null) }
    var searchedNotFound by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.checkRegStatusTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = regInput,
                    onValueChange = {
                        regInput = it.uppercase()
                        searchedNotFound = false
                    },
                    label = { Text(strings.regNumberLabel) },
                    placeholder = { Text("RMKPK-2026-AB12CD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("status_lookup_input")
                )
                Text(
                    text = strings.regStatusLookupHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(strings.loadingText, style = MaterialTheme.typography.bodySmall)
                    }
                }

                lookupResult?.let { rec ->
                    val (payTone, payLabel) = when (rec.paymentStatus) {
                        "VERIFIED" -> StatusTone.APPROVED to strings.paymentVerified
                        "REJECTED" -> StatusTone.REJECTED to strings.paymentRejected
                        else -> StatusTone.PENDING to strings.paymentPending
                    }
                    val (regTone, regLabel) = when (rec.registrationStatus) {
                        "APPROVED" -> StatusTone.APPROVED to strings.regStatusApproved
                        "REJECTED" -> StatusTone.REJECTED to strings.regStatusRejected
                        else -> StatusTone.PENDING to strings.regStatusPending
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = rec.registrationNumber,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${rec.competitionTitle} • ${localizedCategory(rec.category, strings)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.paymentStatusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StatusPill(label = payLabel, tone = payTone)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.regApprovalStatusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StatusPill(label = regLabel, tone = regTone)
                                }
                            }
                            if (rec.rejectionReason.isNotBlank()) {
                                Text(
                                    text = "${strings.rejectionReasonLabel}: ${rec.rejectionReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusRejectedText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (searchedNotFound && lookupResult == null) {
                    Text(
                        text = strings.regStatusNotFoundMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRejectedText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && regInput.trim().length >= 6,
                onClick = {
                    lookupResult = null
                    searchedNotFound = false
                    onLookup(regInput.trim()) { rec ->
                        lookupResult = rec
                        searchedNotFound = rec == null
                    }
                },
                modifier = Modifier.testTag("status_lookup_btn")
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.checkRegStatusBtn)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.closeAction) }
        }
    )
}
