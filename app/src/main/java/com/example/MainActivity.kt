package com.example

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.i18n.LanguagePreferences
import com.example.core.i18n.stringsFor
import com.example.core.i18n.AppStrings
import com.example.data.CompetitionRegistration
import com.example.data.RabitaRepository
import com.example.data.StorageUploadHelper
import com.example.data.StudentSubmissionStore
import com.example.data.UiState
import com.example.ui.RabitaViewModel
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.screens.AccountPortalScreen
import com.example.ui.screens.CompetitionsScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PortalEntryMode
import com.example.ui.screens.RegistrationReceiptDialog
import com.example.ui.screens.StudentRegistrationDialog
import com.example.ui.screens.SubmissionConfirmationDialog
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.GoldRich
import com.example.ui.theme.RabitatulMadarisTheme
import com.example.utils.MediaCacheHelper
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_DIRECTORY = "directory"
private const val ROUTE_COMPETITIONS = "competitions"
private const val ROUTE_UPDATES = "updates"
private const val ROUTE_PORTAL = "portal"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: RabitaViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        RabitaViewModel(
                            repository = RabitaRepository(
                                db = db,
                                storageHelper = StorageUploadHelper(app)
                            ),
                            languagePreferences = LanguagePreferences(app),
                            submissionStore = StudentSubmissionStore(app)
                        )
                    }
                }
            )
            RabitatulMadarisApp(vm = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RabitatulMadarisApp(vm: RabitaViewModel) {
    val language by vm.language.collectAsStateWithLifecycle()
    val strings: com.example.core.i18n.AppStrings = stringsFor(language)
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val madrasasState by vm.approvedMadrasas.collectAsStateWithLifecycle()
    val announcementsState by vm.announcements.collectAsStateWithLifecycle()
    val competitionsState by vm.competitions.collectAsStateWithLifecycle()
    val resultsState by vm.results.collectAsStateWithLifecycle()
    val eventsState by vm.eventsNews.collectAsStateWithLifecycle()
    val paymentConfigState by vm.paymentConfig.collectAsStateWithLifecycle()

    val verifiedMadrasa by vm.verifiedMadrasa.collectAsStateWithLifecycle()
    val myMadrasasState by vm.myMadrasas.collectAsStateWithLifecycle()
    val myRegistrationsState by vm.myRegistrations.collectAsStateWithLifecycle()
    val adminMadrasasState by vm.adminAllMadrasas.collectAsStateWithLifecycle()
    val adminApplicationsState by vm.adminAllApplications.collectAsStateWithLifecycle()
    val adminRegistrationsState by vm.adminAllRegistrations.collectAsStateWithLifecycle()
    val localSubmissions by vm.localSubmissions.collectAsStateWithLifecycle()
    val lastSubmittedReg by vm.lastSubmittedRegistration.collectAsStateWithLifecycle()

    val approvedMadrasa = verifiedMadrasa?.takeIf { it.status == "approved" }
        ?: (myMadrasasState as? UiState.Success)?.data?.firstOrNull { it.status == "approved" }

    val context = LocalContext.current
    val mediaScope = rememberCoroutineScope()

    var showStudentRegDialog by rememberSaveable { mutableStateOf(false) }
    var initialRegCompetitionId by rememberSaveable { mutableStateOf<String?>(null) }
    var studentPhotoUriStr by rememberSaveable { mutableStateOf("") }
    var paymentReceiptUriStr by rememberSaveable { mutableStateOf("") }
    var documentUriStr by rememberSaveable { mutableStateOf("") }
    var documentName by rememberSaveable { mutableStateOf("") }
    var isCopyingPhoto by remember { mutableStateOf(false) }
    var isCopyingReceipt by remember { mutableStateOf(false) }
    var isCopyingDocument by remember { mutableStateOf(false) }
    var activeSlipReg by remember { mutableStateOf<CompetitionRegistration?>(null) }

    val handlePickedImage: (Uri?, Boolean) -> Unit = { uri: Uri?, isStudentPhoto: Boolean ->
        if (uri == null) {
            vm.showMessage(strings.noImageSelectedMsg)
        } else {
            if (isStudentPhoto) isCopyingPhoto = true else isCopyingReceipt = true
            mediaScope.launch {
                val res = MediaCacheHelper.copyImageToCache(
                    context = context,
                    sourceUri = uri,
                    prefix = if (isStudentPhoto) "student_photo" else "payment_receipt"
                )
                res.onSuccess { cached ->
                    if (isStudentPhoto) {
                        if (studentPhotoUriStr.isNotBlank()) MediaCacheHelper.deleteIfCached(studentPhotoUriStr)
                        studentPhotoUriStr = cached.uri.toString()
                    } else {
                        if (paymentReceiptUriStr.isNotBlank()) MediaCacheHelper.deleteIfCached(paymentReceiptUriStr)
                        paymentReceiptUriStr = cached.uri.toString()
                    }
                }.onFailure { err ->
                    vm.showMessage(err.localizedMessage ?: strings.imageCacheErrorMsg)
                }
                if (isStudentPhoto) isCopyingPhoto = false else isCopyingReceipt = false
            }
        }
    }

    val handlePickedDocument: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            isCopyingDocument = true
            mediaScope.launch {
                val res = MediaCacheHelper.copyDocumentToCache(context = context, sourceUri = uri)
                res.onSuccess { cached ->
                    if (documentUriStr.isNotBlank()) MediaCacheHelper.deleteIfCached(documentUriStr)
                    documentUriStr = cached.uri.toString()
                    documentName = cached.displayName
                }.onFailure { err ->
                    vm.showMessage(err.localizedMessage ?: strings.imageCacheErrorMsg)
                }
                isCopyingDocument = false
            }
        }
    }

    // Registered unconditionally at the stable root level so Activity recreation while
    // the external gallery/document picker is open never drops the result callback.
    val studentPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedImage(uri, true) }

    val studentPhotoFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedImage(uri, true) }

    val receiptPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedImage(uri, false) }

    val receiptPhotoFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedImage(uri, false) }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedDocument(uri) }

    val documentFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedDocument(uri) }

    val launchImagePicker: (
        primary: androidx.activity.result.ActivityResultLauncher<PickVisualMediaRequest>,
        fallback: androidx.activity.result.ActivityResultLauncher<String>
    ) -> Unit = { primary, fallback ->
        try {
            primary.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            try {
                fallback.launch("image/*")
            } catch (_: Exception) {
                vm.showMessage(strings.galleryOpenErrorMsg)
            }
        } catch (_: Exception) {
            try {
                fallback.launch("image/*")
            } catch (_: Exception) {
                vm.showMessage(strings.galleryOpenErrorMsg)
            }
        }
    }

    val clearRegistrationDraftMedia: (deleteFiles: Boolean) -> Unit = { deleteFiles ->
        if (deleteFiles) {
            MediaCacheHelper.deleteIfCached(studentPhotoUriStr)
            MediaCacheHelper.deleteIfCached(paymentReceiptUriStr)
            MediaCacheHelper.deleteIfCached(documentUriStr)
        }
        studentPhotoUriStr = ""
        paymentReceiptUriStr = ""
        documentUriStr = ""
        documentName = ""
        initialRegCompetitionId = null
    }

    var currentRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var portalModeName by rememberSaveable { mutableStateOf(PortalEntryMode.GENERAL.name) }
    val portalMode = remember(portalModeName) {
        runCatching { PortalEntryMode.valueOf(portalModeName) }.getOrDefault(PortalEntryMode.GENERAL)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = currentRoute != ROUTE_HOME) {
        currentRoute = ROUTE_HOME
    }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val destinations = remember(strings) {
        listOf(
            NavDestination(ROUTE_HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavDestination(ROUTE_DIRECTORY, strings.navDirectory, Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
            NavDestination(ROUTE_COMPETITIONS, strings.navCompetitions, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
            NavDestination(ROUTE_UPDATES, strings.navUpdates, Icons.Filled.Campaign, Icons.Outlined.Campaign),
            NavDestination(ROUTE_PORTAL, strings.navPortal, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        RabitatulMadarisTheme(isRtlScript = language.isRtl) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_rabita_emblem),
                                        contentDescription = strings.appTitle,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, GoldRich, CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                LanguageSwitcherRow(
                                    selected = language,
                                    onSelect = vm::setLanguage,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        )
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentRoute = dest.route },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_item_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentRoute = dest.route },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag("rail_item_${dest.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentRoute) {
                                ROUTE_HOME -> HomeScreen(
                                    strings = strings,
                                    lang = language,
                                    madrasasState = madrasasState,
                                    announcementsState = announcementsState,
                                    competitionsState = competitionsState,
                                    eventsState = eventsState,
                                    onNavigateDirectory = { currentRoute = ROUTE_DIRECTORY },
                                    onNavigateCompetitions = { currentRoute = ROUTE_COMPETITIONS },
                                    onNavigateUpdates = { currentRoute = ROUTE_UPDATES },
                                    onNavigatePortal = {
                                        portalModeName = PortalEntryMode.GENERAL.name
                                        currentRoute = ROUTE_PORTAL
                                    },
                                    onOpenMadrasaRegistration = {
                                        portalModeName = PortalEntryMode.REGISTER_MADRASA.name
                                        currentRoute = ROUTE_PORTAL
                                    },
                                    onOpenMadrasaLogin = {
                                        portalModeName = PortalEntryMode.MADRASA_LOGIN.name
                                        currentRoute = ROUTE_PORTAL
                                    },
                                    onOpenAdminLogin = {
                                        portalModeName = PortalEntryMode.ADMIN_LOGIN.name
                                        currentRoute = ROUTE_PORTAL
                                    },
                                    onOpenStudentRegistration = {
                                        val currentList = (competitionsState as? UiState.Success)?.data.orEmpty()
                                        if (currentList.none { it.isOpenForRegistration() }) {
                                            vm.refreshCompetitions(forceServer = true)
                                        }
                                        initialRegCompetitionId = null
                                        showStudentRegDialog = true
                                    }
                                )

                                ROUTE_DIRECTORY -> DirectoryScreen(
                                    strings = strings,
                                    lang = language,
                                    madrasasState = madrasasState
                                )

                                ROUTE_COMPETITIONS -> CompetitionsScreen(
                                    strings = strings,
                                    lang = language,
                                    competitionsState = competitionsState,
                                    resultsState = resultsState,
                                    paymentConfigState = paymentConfigState,
                                    approvedMadrasa = approvedMadrasa,
                                    localSubmissions = localSubmissions,
                                    isBusy = isBusy,
                                    onOpenStudentRegistration = { comp ->
                                        initialRegCompetitionId = comp?.id
                                        showStudentRegDialog = true
                                    },
                                    onLookupStatus = { regNo, onResult ->
                                        vm.lookupRegistrationStatus(
                                            regNumber = regNo,
                                            notFoundMessage = strings.regStatusNotFoundMsg,
                                            onResult = onResult
                                        )
                                    },
                                    onRefreshCompetitions = { vm.refreshCompetitions(forceServer = true) },
                                    onMessage = vm::showMessage
                                )

                                ROUTE_UPDATES -> UpdatesScreen(
                                    strings = strings,
                                    lang = language,
                                    announcementsState = announcementsState,
                                    eventsState = eventsState,
                                    isAdmin = isAdmin,
                                    approvedMadrasa = approvedMadrasa,
                                    isBusy = isBusy,
                                    onPublishEventNews = vm::publishEventNews
                                )

                                ROUTE_PORTAL -> AccountPortalScreen(
                                    strings = strings,
                                    lang = language,
                                    portalMode = portalMode,
                                    onPortalModeChange = { portalModeName = it.name },
                                    currentUser = currentUser,
                                    isAdmin = isAdmin,
                                    verifiedMadrasa = verifiedMadrasa,
                                    myMadrasasState = myMadrasasState,
                                    myRegistrationsState = myRegistrationsState,
                                    adminMadrasasState = adminMadrasasState,
                                    adminApplicationsState = adminApplicationsState,
                                    adminRegistrationsState = adminRegistrationsState,
                                    announcementsState = announcementsState,
                                    competitionsState = competitionsState,
                                    resultsState = resultsState,
                                    eventsState = eventsState,
                                    paymentConfigState = paymentConfigState,
                                    isBusy = isBusy,
                                    onVerifyWifaqLogin = { rawId, onNotFound ->
                                        vm.verifyWifaqLogin(
                                            rawWifaqNumber = rawId,
                                            notFoundMessage = strings.wifaqNotFoundMsg,
                                            wrongOwnerMessage = strings.wifaqWrongOwnerMsg,
                                            successMessage = strings.wifaqLoginSuccessMsg,
                                            pendingMessage = strings.pendingApprovalNotice,
                                            rejectedMessage = strings.statusRejected,
                                            onNotFound = onNotFound
                                        )
                                    },
                                    onRegisterMadrasa = vm::registerMadrasa,
                                    onPublishEventNews = vm::publishEventNews,
                                    onDeleteEventNews = vm::deleteEventNews,
                                    onUpdateMadrasaStatus = vm::updateMadrasaStatus,
                                    onVerifyPayment = vm::verifyPayment,
                                    onUpdateRegistrationApproval = vm::updateRegistrationApproval,
                                    onCreateAnnouncement = vm::createAnnouncement,
                                    onDeleteAnnouncement = vm::deleteAnnouncement,
                                    onCreateCompetition = vm::createCompetition,
                                    onUpdateCompetition = vm::updateCompetition,
                                    onUpdateCompetitionStatus = vm::updateCompetitionStatus,
                                    onDeleteCompetition = vm::deleteCompetition,
                                    onPublishResult = vm::publishResult,
                                    onDeleteResult = vm::deleteResult,
                                    onSavePaymentConfig = vm::savePaymentConfig,
                                    onResolveStorageUrl = vm::resolveStorageUrl,
                                    onMessage = vm::showMessage
                                )
                            }
                        }
                    }
                }

                if (showStudentRegDialog) {
                    val allCompetitions = (competitionsState as? UiState.Success)?.data.orEmpty()
                    val openCompetitions = remember(allCompetitions) { allCompetitions.filter { it.isOpenForRegistration() } }
                    val initialComp = remember(initialRegCompetitionId, allCompetitions) {
                        initialRegCompetitionId?.let { targetId ->
                            allCompetitions.firstOrNull { it.id == targetId }
                        }
                    }
                    val paymentConfig = (paymentConfigState as? UiState.Success)?.data
                    val studentPhotoUri = remember(studentPhotoUriStr) {
                        studentPhotoUriStr.takeIf { it.isNotBlank() }?.let(Uri::parse)
                    }
                    val paymentReceiptUri = remember(paymentReceiptUriStr) {
                        paymentReceiptUriStr.takeIf { it.isNotBlank() }?.let(Uri::parse)
                    }
                    val documentUri = remember(documentUriStr) {
                        documentUriStr.takeIf { it.isNotBlank() }?.let(Uri::parse)
                    }

                    StudentRegistrationDialog(
                        strings = strings,
                        lang = language,
                        madrasa = approvedMadrasa,
                        competitionsState = competitionsState,
                        openCompetitions = openCompetitions,
                        initialCompetition = initialComp,
                        paymentConfig = paymentConfig,
                        isBusy = isBusy,
                        studentPhotoUri = studentPhotoUri,
                        paymentReceiptUri = paymentReceiptUri,
                        documentUri = documentUri,
                        documentName = documentName,
                        isCopyingPhoto = isCopyingPhoto,
                        isCopyingReceipt = isCopyingReceipt,
                        isCopyingDocument = isCopyingDocument,
                        onPickStudentPhoto = {
                            launchImagePicker(studentPhotoPicker, studentPhotoFallbackPicker)
                        },
                        onPickPaymentReceipt = {
                            launchImagePicker(receiptPhotoPicker, receiptPhotoFallbackPicker)
                        },
                        onPickDocument = {
                            try {
                                documentPicker.launch(arrayOf("image/*", "application/pdf"))
                            } catch (_: Exception) {
                                try {
                                    documentFallbackPicker.launch("*/*")
                                } catch (_: Exception) {
                                    vm.showMessage(strings.documentOpenErrorMsg)
                                }
                            }
                        },
                        onClearDocument = {
                            if (documentUriStr.isNotBlank()) MediaCacheHelper.deleteIfCached(documentUriStr)
                            documentUriStr = ""
                            documentName = ""
                        },
                        onRefreshCompetitions = { vm.refreshCompetitions(forceServer = true) },
                        onDismiss = {
                            showStudentRegDialog = false
                            clearRegistrationDraftMedia(true)
                        },
                        onCopied = vm::showMessage,
                        onSubmit = { comp, studentName, fatherName, madrasaName, wifaqNo, district, tehsil, dob, mobile,
                                     age, category, darja, method, senderName, senderPhone, tid, note,
                                     photoUri, receiptUri, docUri ->
                            vm.submitStudentRegistration(
                                madrasa = approvedMadrasa,
                                competition = comp,
                                studentName = studentName,
                                fatherName = fatherName,
                                madrasaName = madrasaName,
                                wifaqNumber = wifaqNo,
                                district = district,
                                tehsil = tehsil,
                                dateOfBirth = dob,
                                mobileNumber = mobile,
                                age = age,
                                category = category,
                                darja = darja,
                                paymentMethod = method,
                                senderAccountName = senderName,
                                senderPhone = senderPhone,
                                transactionId = tid,
                                receiptNote = note,
                                studentPhotoUri = photoUri,
                                paymentReceiptUri = receiptUri,
                                documentUri = docUri
                            ) { created ->
                                showStudentRegDialog = false
                                // Keep cached files alive briefly for local DEMO receipt preview.
                                clearRegistrationDraftMedia(!created.isDemoSubmission())
                            }
                        }
                    )
                }

                lastSubmittedReg?.let { created ->
                    SubmissionConfirmationDialog(
                        registration = created,
                        strings = strings,
                        onViewSlip = {
                            vm.dismissLastSubmission()
                            activeSlipReg = created
                        },
                        onDismiss = vm::dismissLastSubmission,
                        onCopied = vm::showMessage
                    )
                }

                activeSlipReg?.let { reg ->
                    RegistrationReceiptDialog(
                        registration = reg,
                        strings = strings,
                        onDismiss = { activeSlipReg = null },
                        onMessage = vm::showMessage
                    )
                }
            }
        }
    }
}
