package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.data.Competition
import com.example.data.KPK_DISTRICTS
import com.example.data.PaymentConfig

@Composable
fun CreateAnnouncementDialog(
    strings: AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        titleUrdu: String,
        titlePashto: String,
        body: String,
        bodyUrdu: String,
        bodyPashto: String,
        priority: String,
        pinned: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var titleUrdu by remember { mutableStateOf("") }
    var titlePashto by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var bodyUrdu by remember { mutableStateOf("") }
    var bodyPashto by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("IMPORTANT") }
    var pinned by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createAnnouncement, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("${strings.titleLabel} (English) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleUrdu, onValueChange = { titleUrdu = it }, label = { Text("${strings.titleLabel} (اردو)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titlePashto, onValueChange = { titlePashto = it }, label = { Text("${strings.titleLabel} (پښتو)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("${strings.bodyLabel} (English) *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bodyUrdu, onValueChange = { bodyUrdu = it }, label = { Text("${strings.bodyLabel} (اردو)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bodyPashto, onValueChange = { bodyPashto = it }, label = { Text("${strings.bodyLabel} (پښتو)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NORMAL" to strings.priorityNormal, "IMPORTANT" to strings.priorityImportant, "URGENT" to strings.priorityUrgent).forEach { (code, lbl) ->
                        FilterChip(selected = priority == code, onClick = { priority = code }, label = { Text(lbl) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                    Text(strings.pinnedLabel)
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    if (title.trim().length < 2 || body.trim().length < 2) {
                        errorText = strings.requiredFieldsError
                    } else {
                        errorText = null
                        onSubmit(title, titleUrdu, titlePashto, body, bodyUrdu, bodyPashto, priority, pinned)
                    }
                }
            ) { Text(strings.submitAction) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishResultDialog(
    strings: AppStrings,
    competitions: List<Competition>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        competition: Competition,
        position: Long,
        studentName: String,
        fatherName: String,
        madrasaName: String,
        district: String,
        score: Double?,
        remarks: String
    ) -> Unit
) {
    var compExpanded by remember { mutableStateOf(false) }
    var selectedComp by remember { mutableStateOf(competitions.firstOrNull()) }
    var districtExpanded by remember { mutableStateOf(false) }
    var district by remember { mutableStateOf(KPK_DISTRICTS.first()) }
    var position by remember { mutableStateOf("1") }
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var madrasaName by remember { mutableStateOf("") }
    var score by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.publishResult, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (competitions.isEmpty()) {
                    Text(strings.noCompetitionsYet, color = MaterialTheme.colorScheme.error)
                } else {
                    ExposedDropdownMenuBox(expanded = compExpanded, onExpandedChange = { compExpanded = !compExpanded }) {
                        OutlinedTextField(
                            value = selectedComp?.title.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.competitionsTab) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(compExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = compExpanded, onDismissRequest = { compExpanded = false }) {
                            competitions.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.title} (${c.category})") },
                                    onClick = { selectedComp = c; compExpanded = false }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = position,
                            onValueChange = { position = it.filter(Char::isDigit).take(2) },
                            label = { Text("${strings.positionLabel} (1-20) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = score,
                            onValueChange = { score = it },
                            label = { Text(strings.scoreLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("${strings.studentNameLabel} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text(strings.fatherNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = madrasaName, onValueChange = { madrasaName = it }, label = { Text("${strings.madrasaNameLabel} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(expanded = districtExpanded, onExpandedChange = { districtExpanded = !districtExpanded }) {
                        OutlinedTextField(
                            value = district,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.districtLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(districtExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = districtExpanded, onDismissRequest = { districtExpanded = false }) {
                            KPK_DISTRICTS.forEach { d ->
                                DropdownMenuItem(text = { Text(d) }, onClick = { district = d; districtExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text(strings.adminNotesLabel) }, modifier = Modifier.fillMaxWidth())
                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && selectedComp != null,
                onClick = {
                    val comp = selectedComp ?: return@Button
                    val pos = position.toLongOrNull() ?: 0L
                    if (pos !in 1..20 || studentName.trim().length < 2 || madrasaName.trim().length < 2) {
                        errorText = strings.requiredFieldsError
                    } else {
                        errorText = null
                        onSubmit(comp, pos, studentName, fatherName, madrasaName, district, score.toDoubleOrNull(), remarks)
                    }
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } }
    )
}

@Composable
fun PaymentConfigDialog(
    strings: AppStrings,
    current: PaymentConfig?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        epNum: String,
        epTitle: String,
        jcNum: String,
        jcTitle: String,
        instructions: String,
        instructionsUrdu: String,
        instructionsPashto: String
    ) -> Unit
) {
    var epNum by remember { mutableStateOf(current?.easypaisaNumber.orEmpty()) }
    var epTitle by remember { mutableStateOf(current?.easypaisaTitle.orEmpty()) }
    var jcNum by remember { mutableStateOf(current?.jazzcashNumber.orEmpty()) }
    var jcTitle by remember { mutableStateOf(current?.jazzcashTitle.orEmpty()) }
    var instructions by remember { mutableStateOf(current?.instructions.orEmpty()) }
    var instructionsUrdu by remember { mutableStateOf(current?.instructionsUrdu.orEmpty()) }
    var instructionsPashto by remember { mutableStateOf(current?.instructionsPashto.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.configurePayments, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = epNum, onValueChange = { epNum = it }, label = { Text("${strings.easypaisaLabel} ${strings.accountNumberLabel} *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = epTitle, onValueChange = { epTitle = it }, label = { Text("${strings.easypaisaLabel} ${strings.accountTitleLabel} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = jcNum, onValueChange = { jcNum = it }, label = { Text("${strings.jazzcashLabel} ${strings.accountNumberLabel} *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = jcTitle, onValueChange = { jcTitle = it }, label = { Text("${strings.jazzcashLabel} ${strings.accountTitleLabel} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("${strings.bodyLabel} (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructionsUrdu, onValueChange = { instructionsUrdu = it }, label = { Text("${strings.bodyLabel} (اردو)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructionsPashto, onValueChange = { instructionsPashto = it }, label = { Text("${strings.bodyLabel} (پښتو)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    if (epNum.trim().length < 4 || epTitle.trim().length < 2 || jcNum.trim().length < 4 || jcTitle.trim().length < 2) {
                        errorText = strings.requiredFieldsError
                    } else {
                        errorText = null
                        onSubmit(epNum, epTitle, jcNum, jcTitle, instructions, instructionsUrdu, instructionsPashto)
                    }
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } }
    )
}
