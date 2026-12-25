package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.Announcement
import com.example.data.EventNews
import com.example.data.Madrasa
import com.example.data.UiState
import com.example.ui.components.BannerHeaderCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingBanner

@Composable
fun UpdatesScreen(
    strings: AppStrings,
    lang: AppLanguage,
    announcementsState: UiState<List<Announcement>>,
    eventsState: UiState<List<EventNews>>,
    isAdmin: Boolean,
    approvedMadrasa: Madrasa?,
    isBusy: Boolean,
    onPublishEventNews: (
        type: String,
        title: String,
        titleUrdu: String,
        titlePashto: String,
        body: String,
        bodyUrdu: String,
        bodyPashto: String,
        eventDate: String,
        venue: String,
        authorName: String,
        madrasaId: String?,
        onSuccess: () -> Unit
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Announcements, 1 = Events/News
    var showPublishDialog by remember { mutableStateOf(false) }

    val canPublishEvent = isAdmin || approvedMadrasa != null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("updates_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                BannerHeaderCard(
                    drawableRes = R.drawable.img_events_banner,
                    title = if (selectedTab == 0) strings.announcementsTab else strings.eventsNewsTab,
                    subtitle = strings.liveSyncNote,
                    badge = strings.wifaqBadge
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("tab_announcements")
                ) {
                    Text(strings.announcementsTab)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("tab_events_news")
                ) {
                    Text(strings.eventsNewsTab)
                }
            }
        }

        if (selectedTab == 1 && canPublishEvent) {
            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    Button(
                        onClick = { showPublishDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_event_news_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.publishEventNews)
                    }
                }
            }
        }

        if (selectedTab == 0) {
            when (announcementsState) {
                is UiState.Loading -> item { LoadingBanner(strings.loadingText) }
                is UiState.Error -> item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        ErrorBanner(announcementsState.message)
                    }
                }
                is UiState.Success -> {
                    if (announcementsState.data.isEmpty()) {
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
                        items(announcementsState.data, key = { it.id }) { ann ->
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                AnnouncementCard(ann = ann, strings = strings, lang = lang)
                            }
                        }
                    }
                }
            }
        } else {
            when (eventsState) {
                is UiState.Loading -> item { LoadingBanner(strings.loadingText) }
                is UiState.Error -> item {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        ErrorBanner(eventsState.message)
                    }
                }
                is UiState.Success -> {
                    if (eventsState.data.isEmpty()) {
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
                        items(eventsState.data, key = { it.id }) { evt ->
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                EventNewsPreviewCard(item = evt, strings = strings, lang = lang)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showPublishDialog) {
        PublishEventNewsDialog(
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showPublishDialog = false },
            onSubmit = { type, title, titleUrdu, titlePashto, body, bodyUrdu, bodyPashto, date, venue ->
                val authorName = if (isAdmin) "Rabitatul Madaris KPK" else approvedMadrasa?.name ?: "Madrasa"
                onPublishEventNews(
                    type, title, titleUrdu, titlePashto, body, bodyUrdu, bodyPashto,
                    date, venue, authorName, approvedMadrasa?.id
                ) {
                    showPublishDialog = false
                }
            }
        )
    }
}
