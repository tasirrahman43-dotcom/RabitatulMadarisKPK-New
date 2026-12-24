package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Publish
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.Competition
import com.example.data.CompetitionRegistration
import com.example.data.PaymentConfig
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldRich
import com.example.ui.theme.StatusApprovedText
import com.example.ui.theme.StatusRejectedText

@Composable
fun AdminCompetitionSection(
    strings: AppStrings,
    lang: AppLanguage,
    competitions: List<Competition>,
    registrations: List<CompetitionRegistration>,
    paymentConfig: PaymentConfig?,
    isBusy: Boolean,
    onCreateClick: () -> Unit,
    onEditClick: (Competition) -> Unit,
    onUpdateStatus: (competitionId: String, newStatus: String) -> Unit,
    onDelete: (competitionId: String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var competitionToDelete by remember { mutableStateOf<Competition?>(null) }

    val regCountByComp = remember(registrations) {
        registrations.groupingBy { it.competitionId }.eachCount()
    }

    val openCount = competitions.count { it.normalizedStatus() == "OPEN" }
    val draftCount = competitions.count { it.normalizedStatus() == "DRAFT" }
    val closedCount = competitions.count { it.normalizedStatus() == "CLOSED" }

    val filtered = remember(competitions, statusFilter) {
        competitions.filter { c ->
            statusFilter == "ALL" || c.normalizedStatus() == statusFilter
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Summary Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompStatChip(
                label = strings.totalCompetitionsLabel,
                count = competitions.size,
                modifier = Modifier.weight(1f)
            )
            CompStatChip(
                label = strings.openAction,
                count = openCount,
                highlightColor = StatusApprovedText,
                modifier = Modifier.weight(1f)
            )
            CompStatChip(
                label = strings.statusDraft.substringBefore(" "),
                count = draftCount,
                highlightColor = GoldRich,
                modifier = Modifier.weight(1f)
            )
            CompStatChip(
                label = strings.closeCompetitionAction,
                count = closedCount,
                highlightColor = StatusRejectedText,
                modifier = Modifier.weight(1f)
            )
        }

        // Primary Create Competition Button
        Button(
            onClick = onCreateClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_create_competition_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.createCompetition)
        }

        // Status Filter Chips
        val filters = listOf(
            "ALL" to strings.catAll,
            "OPEN" to strings.statusOpen,
            "DRAFT" to strings.statusDraft,
            "CLOSED" to strings.statusClosed,
            "COMPLETED" to strings.statusCompleted
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filters) { (code, label) ->
                FilterChip(
                    selected = statusFilter == code,
                    onClick = { statusFilter = code },
                    label = { Text(label) },
                    modifier = Modifier.testTag("admin_comp_filter_$code")
                )
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = if (competitions.isEmpty()) strings.noCompetitionsYet else strings.noCompetitionsInFilter,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            filtered.forEach { comp ->
                AdminCompetitionCard(
                    comp = comp,
                    strings = strings,
                    lang = lang,
                    paymentConfig = paymentConfig,
                    registeredCount = regCountByComp[comp.id] ?: 0,
                    isBusy = isBusy,
                    onEdit = { onEditClick(comp) },
                    onUpdateStatus = { newStatus -> onUpdateStatus(comp.id, newStatus) },
                    onDeleteRequest = { competitionToDelete = comp }
                )
            }
        }
    }

    competitionToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { competitionToDelete = null },
            title = { Text(strings.deleteCompetitionConfirmTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(target.localizedTitle(lang), fontWeight = FontWeight.SemiBold)
                    Text(
                        text = strings.deleteCompetitionConfirmBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejectedText),
                    onClick = {
                        onDelete(target.id)
                        competitionToDelete = null
                    },
                    modifier = Modifier.testTag("admin_confirm_delete_comp_btn")
                ) {
                    Text(strings.deleteAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { competitionToDelete = null }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun CompStatChip(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    highlightColor: androidx.compose.ui.graphics.Color? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = highlightColor ?: MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCompetitionCard(
    comp: Competition,
    strings: AppStrings,
    lang: AppLanguage,
    paymentConfig: PaymentConfig?,
    registeredCount: Int,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onUpdateStatus: (String) -> Unit,
    onDeleteRequest: () -> Unit
) {
    val normStatus = comp.normalizedStatus()
    val (statusTone, statusLabel) = when (normStatus) {
        "DRAFT" -> StatusTone.GOLD to strings.statusDraft
        "OPEN" -> StatusTone.APPROVED to strings.statusOpen
        "COMPLETED" -> StatusTone.INFO to strings.statusCompleted
        else -> StatusTone.REJECTED to strings.statusClosed
    }

    val epNum = comp.easypaisaNumber.ifBlank { paymentConfig?.easypaisaNumber.orEmpty() }
    val jcNum = comp.jazzcashNumber.ifBlank { paymentConfig?.jazzcashNumber.orEmpty() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (normStatus == "OPEN") 1.5.dp else 1.dp,
            color = when (normStatus) {
                "OPEN" -> StatusApprovedText.copy(alpha = 0.5f)
                "DRAFT" -> GoldRich.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Pills & Edit/Delete icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(label = localizedCategory(comp.category, strings), tone = StatusTone.INFO)
                    StatusPill(label = statusLabel, tone = statusTone)
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("admin_edit_comp_${comp.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = strings.editAction,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("admin_delete_comp_${comp.id}")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = strings.deleteAction,
                            tint = StatusRejectedText
                        )
                    }
                }
            }

            // Title & Venue / Date / Deadline
            Text(
                text = comp.localizedTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = comp.venue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${strings.dateLabel}: ${comp.eventDate}" +
                        if (comp.deadline.isNotBlank()) "  •  ${strings.deadlineLabel}: ${comp.deadline}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Fee + Payment Details + Student Count Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.feePkr}: Rs. ${comp.feeAmountPkr}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.registeredStudentsLabel}: $registeredCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (epNum.isNotBlank() || jcNum.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = listOfNotNull(
                                    epNum.takeIf { it.isNotBlank() }?.let { "${strings.easypaisaLabel}: $it" },
                                    jcNum.takeIf { it.isNotBlank() }?.let { "${strings.jazzcashLabel}: $it" }
                                ).joinToString("  •  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Publish / Open / Close / Completed Controls
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (normStatus) {
                    "DRAFT" -> {
                        Button(
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusApprovedText),
                            onClick = { onUpdateStatus("OPEN") },
                            modifier = Modifier.testTag("admin_publish_comp_${comp.id}")
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.publishAction)
                        }
                    }
                    "OPEN" -> {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { onUpdateStatus("CLOSED") },
                            modifier = Modifier.testTag("admin_close_comp_${comp.id}")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.closeRegistrationAction)
                        }
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { onUpdateStatus("COMPLETED") },
                            modifier = Modifier.testTag("admin_complete_comp_${comp.id}")
                        ) {
                            Text(strings.statusCompleted)
                        }
                    }
                    "CLOSED" -> {
                        Button(
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusApprovedText),
                            onClick = { onUpdateStatus("OPEN") },
                            modifier = Modifier.testTag("admin_open_comp_${comp.id}")
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.openRegistrationAction)
                        }
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { onUpdateStatus("COMPLETED") },
                            modifier = Modifier.testTag("admin_complete_comp_${comp.id}")
                        ) {
                            Text(strings.statusCompleted)
                        }
                    }
                    "COMPLETED" -> {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { onUpdateStatus("OPEN") },
                            modifier = Modifier.testTag("admin_reopen_comp_${comp.id}")
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.reopenRegistrationAction)
                        }
                    }
                }
            }
        }
    }
}
