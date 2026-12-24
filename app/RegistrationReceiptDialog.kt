package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.data.CompetitionRegistration
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldRich
import com.example.utils.ReceiptPdfGenerator
import kotlinx.coroutines.launch

@Composable
fun RegistrationReceiptDialog(
    registration: CompetitionRegistration,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }

    val regNo = registration.registrationNumber.ifBlank { registration.id.take(10).uppercase() }
    val suggestedFileName = "RabitatulMadaris_Receipt_${regNo.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf"

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            downloading = true
            scope.launch {
                val res = ReceiptPdfGenerator.writeReceiptPdf(context, uri, registration)
                downloading = false
                res.onSuccess {
                    onMessage(strings.receiptSavedMsg)
                    Toast.makeText(context, strings.receiptSavedMsg, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: strings.receiptErrorMsg
                    onMessage(msg)
                }
            }
        }
    }

    val (payTone, payLabel) = when (registration.paymentStatus) {
        "VERIFIED" -> StatusTone.APPROVED to strings.paymentVerified
        "REJECTED" -> StatusTone.REJECTED to strings.paymentRejected
        else -> StatusTone.PENDING to strings.paymentPending
    }

    val regStatus = registration.effectiveRegistrationStatus()
    val (regTone, regLabel) = when (regStatus) {
        "APPROVED" -> StatusTone.APPROVED to strings.regStatusApproved
        "REJECTED" -> StatusTone.REJECTED to strings.regStatusRejected
        else -> StatusTone.PENDING to strings.regStatusPending
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(strings.receiptTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (registration.isDemoSubmission()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.5.dp, GoldRich),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(label = strings.demoBadgeLabel, tone = StatusTone.GOLD)
                            Text(
                                text = strings.demoSubmissionNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Header card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_rabita_emblem),
                            contentDescription = strings.appTitle,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, GoldRich, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.wifaqBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Registration Number Highlight
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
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
                }

                // Optional Student Photo Preview
                if (registration.studentPhotoUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AsyncImage(
                            model = registration.studentPhotoUrl,
                            contentDescription = registration.studentName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, GoldRich, RoundedCornerShape(12.dp))
                        )
                    }
                }

                // Dual Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.paymentStatusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        StatusPill(label = payLabel, tone = payTone)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.regApprovalStatusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        StatusPill(label = regLabel, tone = regTone)
                    }
                }

                HorizontalDivider()

                ReceiptRow(strings.studentNameLabel, registration.studentName)
                ReceiptRow(strings.fatherNameLabel, registration.fatherName)
                ReceiptRow(strings.ageLabel, registration.age.toString())
                if (registration.dateOfBirth.isNotBlank()) {
                    ReceiptRow(strings.dobLabel, registration.dateOfBirth)
                }
                if (registration.mobileNumber.isNotBlank()) {
                    ReceiptRow(strings.mobileNumberLabel, registration.mobileNumber)
                }
                ReceiptRow(strings.madrasaNameLabel, registration.madrasaName)
                ReceiptRow(strings.wifaqNoLabel, registration.wifaqNumber)
                if (registration.district.isNotBlank()) {
                    ReceiptRow(strings.districtLabel, registration.district)
                }
                if (registration.tehsil.isNotBlank()) {
                    ReceiptRow(strings.tehsilLabel, registration.tehsil)
                }
                ReceiptRow(strings.competitionsTab, registration.competitionTitle)
                ReceiptRow(strings.competitionCategoryLabel, localizedCategory(registration.category, strings))
                ReceiptRow(strings.feePkr, "Rs. ${registration.feeAmountPkr}")
                ReceiptRow(strings.transactionIdLabel, "${registration.paymentMethod} • ${registration.transactionId}")
                if (registration.documentName.isNotBlank()) {
                    ReceiptRow(strings.documentSelectedLabel, registration.documentName)
                }

                if (registration.adminNotes.isNotBlank()) {
                    Text(
                        text = "${strings.adminNotesLabel}: ${registration.adminNotes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !downloading,
                onClick = { createPdfLauncher.launch(suggestedFileName) },
                modifier = Modifier.testTag("download_receipt_pdf_btn")
            ) {
                if (downloading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (registration.isReceiptAvailable()) strings.downloadPdfReceipt else strings.downloadSlipPdfAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeAction) }
        }
    )
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.44f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.56f)
        )
    }
}

@Composable
fun ImageZoomDialog(
    title: String,
    imageUrl: String,
    closeLabel: String,
    errorMessage: String = "Failed to load image.",
    onDismiss: () -> Unit
) {
    var loadFailed by remember(imageUrl) { mutableStateOf(false) }
    var isLoading by remember(imageUrl) { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1412))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = closeLabel, tint = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 540.dp)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (loadFailed) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrokenImage,
                                contentDescription = errorMessage,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            onLoading = { isLoading = true },
                            onSuccess = {
                                isLoading = false
                                loadFailed = false
                            },
                            onError = {
                                isLoading = false
                                loadFailed = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 540.dp)
                        )
                        if (isLoading) {
                            CircularProgressIndicator(color = GoldRich)
                        }
                    }
                }
            }
        }
    }
}
