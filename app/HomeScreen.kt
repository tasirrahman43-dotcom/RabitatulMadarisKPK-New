package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AppRegistration
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.Announcement
import com.example.data.Competition
import com.example.data.EventNews
import com.example.data.Madrasa
import com.example.data.UiState
import com.example.ui.components.BismillahDivider
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.LoadingBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich

@Composable
fun HomeScreen(
    strings: AppStrings,
    lang: AppLanguage,
    madrasasState: UiState<List<Madrasa>>,
    announcementsState: UiState<List<Announcement>>,
    competitionsState: UiState<List<Competition>>,
    eventsState: UiState<List<EventNews>>,
    onNavigateDirectory: () -> Unit,
    onNavigateCompetitions: () -> Unit,
    onNavigateUpdates: () -> Unit,
    onNavigatePortal: () -> Unit,
    onOpenMadrasaRegistration: () -> Unit = onNavigatePortal,
    onOpenMadrasaLogin: () -> Unit = onNavigatePortal,
    onOpenAdminLogin: () -> Unit = onNavigatePortal,
    onOpenStudentRegistration: () -> Unit = onNavigateCompetitions
) {
    val madrasasCount = (madrasasState as? UiState.Success)?.data?.size ?: 0
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val competitions = (competitionsState as? UiState.Success)?.data.orEmpty().filter { !it.isDraft() }
    val events = (eventsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                HomeHeroBanner(strings = strings)
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                BismillahDivider(text = strings.bismillah)
            }
        }

        // Primary Access Section: No-Login Student Registration + 3 Existing Portal Options
        item {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.portalTitle)
                PortalOptionCard(
                    title = strings.homeStudentRegTitle,
                    subtitle = strings.homeStudentRegSub,
                    icon = Icons.Default.EmojiEvents,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    iconBgColor = GoldRich.copy(alpha = 0.85f),
                    iconTint = Color.White,
                    testTag = "home_student_reg_btn",
                    onClick = onOpenStudentRegistration
                )
                PortalOptionCard(
                    title = strings.homeMadrasaRegTitle,
                    subtitle = strings.homeMadrasaRegSub,
                    icon = Icons.Default.AppRegistration,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    iconBgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    iconTint = MaterialTheme.colorScheme.primary,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    testTag = "home_madrasa_reg_btn",
                    onClick = onOpenMadrasaRegistration
                )
                PortalOptionCard(
                    title = strings.homeMadrasaLoginTitle,
                    subtitle = strings.homeMadrasaLoginSub,
                    icon = Icons.Default.VerifiedUser,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    iconBgColor = GoldRich.copy(alpha = 0.2f),
                    borderColor = GoldRich.copy(alpha = 0.45f),
                    testTag = "home_madrasa_login_btn",
                    onClick = onOpenMadrasaLogin
                )
                PortalOptionCard(
                    title = strings.homeAdminLoginTitle,
                    subtitle = strings.homeAdminLoginSub,
                    icon = Icons.Default.AdminPanelSettings,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconBgColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    testTag = "home_admin_login_btn",
                    onClick = onOpenAdminLogin
                )
            }
        }

        // Stats Strip
        item {
            Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    icon = Icons.Default.AccountBalance,
                    count = madrasasCount.toString(),
                    label = strings.statsMadrasas,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateDirectory
                )
                StatTile(
                    icon = Icons.Default.EmojiEvents,
                    count = competitions.size.toString(),
                    label = strings.statsCompetitions,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateCompetitions
                )
                StatTile(
                    icon = Icons.Default.Campaign,
                    count = announcements.size.toString(),
                    label = strings.statsAnnouncements,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateUpdates
                )
                StatTile(
                    icon = Icons.Default.Event,
                    count = events.size.toString(),
                    label = strings.statsEvents,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateUpdates
                )
            }
        }

        // Quick Actions
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                SectionHeader(title = strings.quickActions)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = strings.navDirectory,
                        icon = Icons.Default.AccountBalance,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateDirectory
                    )
                    QuickActionTile(
                        title = strings.navCompetitions,
                        icon = Icons.Default.MenuBook,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateCompetitions
                    )
                    QuickActionTile(
                        title = strings.navPortal,
                        icon = Icons.Default.EmojiEvents,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigatePortal
                    )
                }
            }
        }

        // Latest Announcements
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                SectionHeader(
                    title = strings.latestAnnouncements,
                    actionLabel = strings.viewAll,
                    onAction = onNavigateUpdates
                )
            }
        }

        when (announcementsState) {
            is UiState.Loading -> item { LoadingBanner(strings.loadingText) }
            is UiState.Error -> item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Default.Campaign,
                        title = strings.noAnnouncementsYet,
                        hint = announcementsState.message
                    )
                }
            }
            is UiState.Success -> {
                if (announcements.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            EmptyStateCard(
                                icon = Icons.Default.Campaign,
                                title = strings.noAnnouncementsYet,
                                hint = strings.noAnnouncementsHint
                            )
                        }
                    }
                } else {
                    items(announcements.take(3), key = { "home_ann_${it.id}" }) { ann ->
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            AnnouncementCard(ann = ann, strings = strings, lang = lang, onClick = onNavigateUpdates)
                        }
                    }
                }
            }
        }

        // Open Competitions
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                SectionHeader(
                    title = strings.openCompetitions,
                    actionLabel = strings.viewAll,
                    onAction = onNavigateCompetitions
                )
            }
        }

        val openContests = competitions.filter { it.isOpenForRegistration() }.ifEmpty { competitions }
        if (competitionsState is UiState.Success && openContests.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Default.EmojiEvents,
                        title = strings.noCompetitionsYet,
                        hint = strings.noCompetitionsHint
                    )
                }
            }
        } else {
            items(openContests.take(2), key = { "home_comp_${it.id}" }) { comp ->
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    HomeCompetitionPreviewCard(comp = comp, strings = strings, lang = lang, onClick = onNavigateCompetitions)
                }
            }
        }

        // Recent Events & News
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                SectionHeader(
                    title = strings.recentEvents,
                    actionLabel = strings.viewAll,
                    onAction = onNavigateUpdates
                )
            }
        }

        if (eventsState is UiState.Success && events.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Default.Event,
                        title = strings.noEventsYet,
                        hint = strings.noEventsHint
                    )
                }
            }
        } else {
            items(events.take(2), key = { "home_evt_${it.id}" }) { item ->
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    EventNewsPreviewCard(item = item, strings = strings, lang = lang, onClick = onNavigateUpdates)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HomeHeroBanner(strings: AppStrings) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_arch),
                contentDescription = strings.heroTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x6606261C),
                                Color(0xE80A3326)
                            )
                        )
                    )
            )
            IslamicGeometricOverlay(
                modifier = Modifier.fillMaxSize(),
                color = GoldLight.copy(alpha = 0.11f)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = GoldRich.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = strings.wifaqBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.ic_rabita_emblem),
                        contentDescription = strings.appTitle,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, GoldLight, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Column {
                    Text(
                        text = strings.heroTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.heroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    count: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        color = containerColor,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = contentColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AnnouncementCard(
    ann: Announcement,
    strings: AppStrings,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tone = when (ann.priority) {
        "URGENT" -> StatusTone.REJECTED
        "IMPORTANT" -> StatusTone.GOLD
        else -> StatusTone.INFO
    }
    val priorityText = when (ann.priority) {
        "URGENT" -> strings.priorityUrgent
        "IMPORTANT" -> strings.priorityImportant
        else -> strings.priorityNormal
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (ann.pinned) 1.5.dp else 1.dp,
            color = if (ann.pinned) GoldRich else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(label = priorityText, tone = tone)
                    if (ann.pinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = strings.pinnedLabel,
                            tint = GoldRich,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = ann.localizedTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = ann.localizedBody(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeCompetitionPreviewCard(
    comp: Competition,
    strings: AppStrings,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val categoryLabel = localizedCategory(comp.category, strings)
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = categoryLabel, tone = StatusTone.INFO)
                StatusPill(label = statusLabel, tone = statusTone)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = comp.localizedTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${comp.venue}  •  ${comp.eventDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${strings.feePkr}: Rs. ${comp.feeAmountPkr}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EventNewsPreviewCard(
    item: EventNews,
    strings: AppStrings,
    lang: AppLanguage,
    onClick: (() -> Unit)? = null
) {
    val isEvent = item.type == "EVENT"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = if (isEvent) strings.typeEvent else strings.typeNews,
                    tone = if (isEvent) StatusTone.GOLD else StatusTone.INFO
                )
                if (item.eventDate.isNotBlank()) {
                    Text(
                        text = item.eventDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.localizedTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.localizedBody(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.authorName + if (item.venue.isNotBlank()) "  •  ${item.venue}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PortalOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconBgColor: Color,
    iconTint: Color = contentColor,
    borderColor: Color? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBgColor,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

fun localizedCategory(raw: String, strings: AppStrings): String = when (raw.uppercase()) {
    "HIFZ" -> strings.catHifz
    "QIRAAT" -> strings.catQiraat
    "NAAT" -> strings.catNaat
    "SPEECH" -> strings.catSpeech
    else -> raw
}
