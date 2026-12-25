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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.data.KPK_DISTRICTS

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterMadrasaDialog(
    strings: AppStrings,
    isBusy: Boolean,
    initialWifaq: String = "",
    initialGmail: String = "",
    onDismiss: () -> Unit,
    onSubmit: (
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
        establishedYear: Int
    ) -> Unit
) {
    var wifaqNo by remember(initialWifaq) { mutableStateOf(initialWifaq) }
    var name by remember { mutableStateOf("") }
    var nameUrdu by remember { mutableStateOf("") }
    var namePashto by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(KPK_DISTRICTS.first()) }
    var districtExpanded by remember { mutableStateOf(false) }
    var tehsil by remember { mutableStateOf("") }
    var nazimName by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var gmailAddress by remember(initialGmail) {
        mutableStateOf(
            if (initialGmail.trim().lowercase().endsWith("@gmail.com")) initialGmail.trim().lowercase() else ""
        )
    }
    var address by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("BOYS") }
    var studentCount by remember { mutableStateOf("") }
    var estYear by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val gmailRegex = remember { Regex("^[a-zA-Z0-9._%+\\-]+@gmail\\.com$") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.homeMadrasaRegTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("${strings.madrasaNameLabel} (English) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameUrdu,
                    onValueChange = { nameUrdu = it },
                    label = { Text("${strings.madrasaNameLabel} (اردو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = namePashto,
                    onValueChange = { namePashto = it },
                    label = { Text("${strings.madrasaNameLabel} (پښتو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wifaqNo,
                    onValueChange = { wifaqNo = it },
                    label = { Text("${strings.wifaqNoLabel} *") },
                    placeholder = { Text("WIFAQ-KPK-12345") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                OutlinedTextField(
                    value = tehsil,
                    onValueChange = { tehsil = it },
                    label = { Text("${strings.tehsilLabel} *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nazimName,
                    onValueChange = { nazimName = it },
                    label = { Text("${strings.nazimNameLabel} *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { mobileNumber = it },
                    label = { Text("${strings.phoneLabel} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gmailAddress,
                    onValueChange = { gmailAddress = it },
                    label = { Text("${strings.gmailAddressLabel} *") },
                    placeholder = { Text("example@gmail.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.venueLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BOYS" to strings.categoryBoys, "GIRLS" to strings.categoryGirls, "BOTH" to strings.categoryBoth).forEach { (code, lbl) ->
                        FilterChip(
                            selected = category == code,
                            onClick = { category = code },
                            label = { Text(lbl) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = studentCount,
                        onValueChange = { studentCount = it.filter(Char::isDigit) },
                        label = { Text(strings.studentsLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = estYear,
                        onValueChange = { estYear = it.filter(Char::isDigit).take(4) },
                        label = { Text(strings.establishedLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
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
                    val cleanGmail = gmailAddress.trim().lowercase()
                    when {
                        wifaqNo.trim().length < 3 ||
                            name.trim().length < 2 ||
                            tehsil.trim().length < 2 ||
                            nazimName.trim().length < 2 ||
                            mobileNumber.trim().length < 7 -> {
                            errorText = strings.requiredFieldsError
                        }
                        !gmailRegex.matches(cleanGmail) -> {
                            errorText = strings.invalidGmailError
                        }
                        else -> {
                            errorText = null
                            onSubmit(
                                wifaqNo,
                                name,
                                nameUrdu,
                                namePashto,
                                district,
                                tehsil,
                                nazimName,
                                mobileNumber,
                                cleanGmail,
                                address,
                                category,
                                studentCount.toIntOrNull() ?: 0,
                                estYear.toIntOrNull() ?: 0
                            )
                        }
                    }
                }
            ) {
                Text(strings.submitAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@Composable
fun PublishEventNewsDialog(
    strings: AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        type: String,
        title: String,
        titleUrdu: String,
        titlePashto: String,
        body: String,
        bodyUrdu: String,
        bodyPashto: String,
        eventDate: String,
        venue: String
    ) -> Unit
) {
    var type by remember { mutableStateOf("EVENT") }
    var title by remember { mutableStateOf("") }
    var titleUrdu by remember { mutableStateOf("") }
    var titlePashto by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var bodyUrdu by remember { mutableStateOf("") }
    var bodyPashto by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.publishEventNews, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "EVENT", onClick = { type = "EVENT" }, label = { Text(strings.typeEvent) })
                    FilterChip(selected = type == "NEWS", onClick = { type = "NEWS" }, label = { Text(strings.typeNews) })
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("${strings.titleLabel} (English) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleUrdu, onValueChange = { titleUrdu = it }, label = { Text("${strings.titleLabel} (اردو)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titlePashto, onValueChange = { titlePashto = it }, label = { Text("${strings.titleLabel} (پښتو)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("${strings.bodyLabel} (English) *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bodyUrdu, onValueChange = { bodyUrdu = it }, label = { Text("${strings.bodyLabel} (اردو)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bodyPashto, onValueChange = { bodyPashto = it }, label = { Text("${strings.bodyLabel} (پښتو)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text(strings.dateLabel) }, placeholder = { Text("2027-03-15") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text(strings.venueLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                        onSubmit(type, title, titleUrdu, titlePashto, body, bodyUrdu, bodyPashto, eventDate, venue)
                    }
                }
            ) {
                Text(strings.submitAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}
