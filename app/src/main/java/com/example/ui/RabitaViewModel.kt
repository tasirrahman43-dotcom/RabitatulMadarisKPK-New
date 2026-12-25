package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LanguagePreferences
import com.example.data.Announcement
import com.example.data.Competition
import com.example.data.CompetitionRegistration
import com.example.data.CompetitionResult
import com.example.data.DEMO_COMPETITION_ID
import com.example.data.EventNews
import com.example.data.Madrasa
import com.example.data.MadrasaApplication
import com.example.data.PaymentConfig
import com.example.data.RabitaRepository
import com.example.data.RegistrationStatusRecord
import com.example.data.StudentSubmissionStore
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.isBootstrappedAdmin
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RabitaViewModel(
    private val repository: RabitaRepository,
    private val languagePreferences: LanguagePreferences,
    private val submissionStore: StudentSubmissionStore? = null
) : ViewModel() {

    private val auth = Firebase.auth

    val language: StateFlow<AppLanguage> = languagePreferences.languageFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AppLanguage.URDU
        )

    val currentUser: StateFlow<FirebaseUser?> = auth.authStateFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = auth.currentUser
        )

    private val _isAdmin = MutableStateFlow(isBootstrappedAdmin(auth.currentUser))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _verifiedMadrasa = MutableStateFlow<Madrasa?>(null)
    val verifiedMadrasa: StateFlow<Madrasa?> = _verifiedMadrasa.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _busy.asStateFlow()

    val localSubmissions: StateFlow<List<CompetitionRegistration>> =
        submissionStore?.submissions ?: MutableStateFlow(emptyList())

    private val _lastSubmittedRegistration = MutableStateFlow<CompetitionRegistration?>(null)
    val lastSubmittedRegistration: StateFlow<CompetitionRegistration?> = _lastSubmittedRegistration.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // Public streams (readable without login)
    val approvedMadrasas: StateFlow<UiState<List<Madrasa>>> =
        repository.observeApprovedMadrasas().toUiStateFlow("approvedMadrasas")

    val announcements: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements().toUiStateFlow("announcements")

    private val _competitionsRefreshTrigger = MutableStateFlow(0)
    private val _competitionsForceLoading = MutableStateFlow(false)
    private val _competitionsRefreshedData = MutableStateFlow<List<Competition>?>(null)

    val competitions: StateFlow<UiState<List<Competition>>> =
        _competitionsRefreshTrigger
            .flatMapLatest {
                repository.observeCompetitions().mapToUiState("competitions")
            }
            .flatMapLatest { liveState ->
                _competitionsForceLoading.flatMapLatest { loadingNow ->
                    _competitionsRefreshedData.map { serverList ->
                        when {
                            liveState is UiState.Success && liveState.data.isNotEmpty() -> liveState
                            serverList != null && serverList.isNotEmpty() -> UiState.Success(serverList)
                            loadingNow -> UiState.Loading
                            else -> liveState
                        }
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    fun refreshCompetitions(forceServer: Boolean = true) {
        viewModelScope.launch {
            if (forceServer) {
                _competitionsForceLoading.value = true
                _competitionsRefreshTrigger.value += 1
                try {
                    val res = repository.fetchCompetitionsFromServer()
                    res.onSuccess { list ->
                        _competitionsRefreshedData.value = list
                    }.onFailure { err ->
                        Log.w(TAG, "Server competition refresh failed", err)
                        if (competitions.value !is UiState.Success) {
                            _messages.emit(err.localizedMessage ?: "Failed to load competitions.")
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } finally {
                    _competitionsForceLoading.value = false
                }
            } else {
                _competitionsRefreshTrigger.value += 1
            }
        }
    }

    val results: StateFlow<UiState<List<CompetitionResult>>> =
        repository.observeResults().toUiStateFlow("results")

    val eventsNews: StateFlow<UiState<List<EventNews>>> =
        repository.observeEventsNews().toUiStateFlow("eventsNews")

    val paymentConfig: StateFlow<UiState<PaymentConfig?>> =
        repository.observeOfficialPaymentConfig().toUiStateFlow("paymentConfig")

    // User-scoped streams (gated by auth UID)
    val myMadrasas: StateFlow<UiState<List<Madrasa>>> = currentUser
        .flatMapLatest { user ->
            val uid = user?.uid
            if (uid.isNullOrBlank()) {
                flowOf<UiState<List<Madrasa>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMyMadrasas(uid).mapToUiState("myMadrasas")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myRegistrations: StateFlow<UiState<List<CompetitionRegistration>>> = currentUser
        .flatMapLatest { user ->
            val uid = user?.uid
            if (uid.isNullOrBlank()) {
                flowOf<UiState<List<CompetitionRegistration>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMyRegistrations(uid).mapToUiState("myRegistrations")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Admin-scoped streams (gated strictly by verified admin state)
    val adminAllMadrasas: StateFlow<UiState<List<Madrasa>>> = currentUser
        .flatMapLatest { user ->
            isAdmin.flatMapLatest { admin ->
                val uid = user?.uid
                if (uid.isNullOrBlank() || !admin) {
                    flowOf<UiState<List<Madrasa>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeAllMadrasasForAdmin(uid).mapToUiState("adminMadrasas")
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val adminAllApplications: StateFlow<UiState<List<MadrasaApplication>>> = currentUser
        .flatMapLatest { user ->
            isAdmin.flatMapLatest { admin ->
                val uid = user?.uid
                if (uid.isNullOrBlank() || !admin) {
                    flowOf<UiState<List<MadrasaApplication>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeAllMadrasaApplicationsForAdmin(uid).mapToUiState("adminApplications")
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val adminAllRegistrations: StateFlow<UiState<List<CompetitionRegistration>>> = currentUser
        .flatMapLatest { user ->
            isAdmin.flatMapLatest { admin ->
                val uid = user?.uid
                if (uid.isNullOrBlank() || !admin) {
                    flowOf<UiState<List<CompetitionRegistration>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeAllRegistrationsForAdmin(uid).mapToUiState("adminRegistrations")
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            currentUser.collect { user ->
                if (user == null) {
                    _isAdmin.value = false
                    _verifiedMadrasa.value = null
                } else {
                    _isAdmin.value = repository.checkIsAdmin(user.uid)
                    repository.upsertUserProfile(
                        displayName = user.displayName.orEmpty().ifBlank { "Member" },
                        email = user.email.orEmpty()
                    )
                }
            }
        }
        viewModelScope.launch {
            myMadrasas.collect { state ->
                val currentVerified = _verifiedMadrasa.value ?: return@collect
                if (state is UiState.Success) {
                    val refreshed = state.data.firstOrNull { it.id == currentVerified.id }
                    if (refreshed != null) {
                        _verifiedMadrasa.value = refreshed
                    }
                }
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            languagePreferences.setLanguage(lang)
        }
    }

    fun showMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun verifyWifaqLogin(
        rawWifaqNumber: String,
        notFoundMessage: String,
        wrongOwnerMessage: String,
        successMessage: String,
        pendingMessage: String,
        rejectedMessage: String,
        onNotFound: (String) -> Unit,
        onApproved: (Madrasa) -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = repository.verifyWifaqLogin(rawWifaqNumber)
                res.onSuccess { madrasa ->
                    _verifiedMadrasa.value = madrasa
                    when (madrasa.status) {
                        "approved" -> {
                            _messages.emit(successMessage)
                            onApproved(madrasa)
                        }
                        "pending" -> _messages.emit(pendingMessage)
                        else -> _messages.emit(rejectedMessage)
                    }
                }.onFailure { err ->
                    when {
                        err is NoSuchElementException && err.message == "NOT_FOUND" -> {
                            _messages.emit(notFoundMessage)
                            onNotFound(rawWifaqNumber.trim())
                        }
                        err is SecurityException && err.message == "WRONG_OWNER" -> {
                            _messages.emit(wrongOwnerMessage)
                        }
                        else -> {
                            _messages.emit(err.localizedMessage ?: "Verification failed.")
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _busy.value = false
            }
        }
    }

    fun registerMadrasa(
        rawWifaqNumber: String,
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
        establishedYear: Int,
        onSuccess: () -> Unit
    ) = runAction(
        successMessage = "Madrasa registration submitted. Awaiting Admin approval.",
        onSuccess = onSuccess
    ) {
        repository.registerMadrasa(
            rawWifaqNumber = rawWifaqNumber,
            name = name,
            nameUrdu = nameUrdu,
            namePashto = namePashto,
            district = district,
            tehsil = tehsil,
            nazimName = nazimName,
            mobileNumber = mobileNumber,
            gmailAddress = gmailAddress,
            address = address,
            category = category,
            studentCount = studentCount,
            establishedYear = establishedYear
        ).map { }
    }

    fun dismissLastSubmission() {
        _lastSubmittedRegistration.value = null
    }

    fun submitStudentRegistration(
        madrasa: Madrasa?,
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
        documentUri: Uri?,
        onSuccess: (CompetitionRegistration) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                if (competition.isDemoCompetition()) {
                    delay(450)
                    val year = Calendar.getInstance().get(Calendar.YEAR)
                    val suffix = UUID.randomUUID().toString()
                        .replace("-", "")
                        .take(6)
                        .uppercase(Locale.ENGLISH)
                    val demoReg = CompetitionRegistration(
                        id = "demo_${suffix.lowercase(Locale.ENGLISH)}",
                        ownerUid = "demo",
                        submissionMode = "DEMO_TEST",
                        madrasaId = "demo",
                        madrasaName = madrasaName.trim(),
                        wifaqNumber = wifaqNumber.trim().uppercase(Locale.ENGLISH),
                        district = district.trim(),
                        tehsil = tehsil.trim(),
                        competitionId = DEMO_COMPETITION_ID,
                        competitionTitle = competition.title,
                        category = category.uppercase(Locale.ENGLISH),
                        studentName = studentName.trim(),
                        fatherName = fatherName.trim(),
                        age = age.toLong(),
                        dateOfBirth = dateOfBirth.trim(),
                        mobileNumber = mobileNumber.trim(),
                        darja = darja.trim(),
                        feeAmountPkr = competition.feeAmountPkr,
                        paymentMethod = paymentMethod.uppercase(Locale.ENGLISH),
                        senderAccountName = senderAccountName.trim(),
                        senderPhone = senderPhone.trim(),
                        transactionId = transactionId.trim(),
                        receiptNote = receiptNote.trim(),
                        studentPhotoUrl = studentPhotoUri.toString(),
                        documentUrl = documentUri?.toString().orEmpty(),
                        documentName = documentUri?.lastPathSegment.orEmpty(),
                        paymentReceiptUrl = paymentReceiptUri.toString(),
                        paymentStatus = "PENDING_VERIFICATION",
                        registrationStatus = "PENDING",
                        registrationNumber = "DEMO-RMKPK-$year-$suffix",
                        adminNotes = "DEMO / TEST DATA ONLY — Not saved to live database."
                    )
                    _lastSubmittedRegistration.value = demoReg
                    _messages.emit("DEMO test registration completed (not saved to live database). Reg No: ${demoReg.registrationNumber}")
                    onSuccess(demoReg)
                    return@launch
                }

                val res = repository.submitStudentRegistration(
                    madrasa = madrasa,
                    competition = competition,
                    studentName = studentName,
                    fatherName = fatherName,
                    madrasaName = madrasaName,
                    wifaqNumber = wifaqNumber,
                    district = district,
                    tehsil = tehsil,
                    dateOfBirth = dateOfBirth,
                    mobileNumber = mobileNumber,
                    age = age,
                    category = category,
                    darja = darja,
                    paymentMethod = paymentMethod,
                    senderAccountName = senderAccountName,
                    senderPhone = senderPhone,
                    transactionId = transactionId,
                    receiptNote = receiptNote,
                    studentPhotoUri = studentPhotoUri,
                    paymentReceiptUri = paymentReceiptUri,
                    documentUri = documentUri
                )
                res.onSuccess { created ->
                    submissionStore?.save(created)
                    _lastSubmittedRegistration.value = created
                    _messages.emit("Registration submitted! Reg No: ${created.registrationNumber}")
                    onSuccess(created)
                }.onFailure { err ->
                    _messages.emit(err.localizedMessage ?: "Submission failed.")
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _busy.value = false
            }
        }
    }

    private val storageUrlCache = mutableMapOf<String, String>()

    fun resolveStorageUrl(
        storagePath: String,
        onResult: (Result<String>) -> Unit
    ) {
        val clean = storagePath.trim()
        if (clean.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Missing storage path.")))
            return
        }
        storageUrlCache[clean]?.let { cached ->
            onResult(Result.success(cached))
            return
        }
        viewModelScope.launch {
            val res = repository.resolveStorageDownloadUrl(clean)
            res.onSuccess { url ->
                storageUrlCache[clean] = url
            }
            onResult(res)
        }
    }

    fun lookupRegistrationStatus(
        regNumber: String,
        notFoundMessage: String,
        onResult: (RegistrationStatusRecord?) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = repository.lookupRegistrationStatus(regNumber)
                res.onSuccess { record ->
                    if (record != null) {
                        submissionStore?.updateStatus(record)
                    } else {
                        _messages.emit(notFoundMessage)
                    }
                    onResult(record)
                }.onFailure { err ->
                    _messages.emit(err.localizedMessage ?: "Status lookup failed.")
                    onResult(null)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _busy.value = false
            }
        }
    }

    fun publishEventNews(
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
    ) = runAction(
        successMessage = "Published successfully.",
        onSuccess = onSuccess
    ) {
        repository.publishEventNews(
            type, title, titleUrdu, titlePashto, body, bodyUrdu, bodyPashto,
            eventDate, venue, authorName, madrasaId
        )
    }

    fun updateMadrasaStatus(madrasaId: String, status: String, notes: String) = runAction(
        successMessage = "Madrasa status updated to $status."
    ) {
        repository.updateMadrasaStatus(madrasaId, status, notes)
    }

    fun verifyPayment(regId: String, status: String, notes: String) = runAction(
        successMessage = "Payment status updated to $status."
    ) {
        repository.verifyRegistrationPayment(regId, status, notes)
    }

    fun updateRegistrationApproval(
        regId: String,
        status: String,
        existingRegNumber: String,
        reasonOrNotes: String
    ) = runAction(
        successMessage = if (status == "APPROVED") {
            "Student registration approved and receipt generated!"
        } else {
            "Student registration updated to $status."
        }
    ) {
        repository.updateRegistrationApproval(regId, status, existingRegNumber, reasonOrNotes).map { }
    }

    fun createAnnouncement(
        title: String,
        titleUrdu: String,
        titlePashto: String,
        body: String,
        bodyUrdu: String,
        bodyPashto: String,
        priority: String,
        pinned: Boolean,
        onSuccess: () -> Unit
    ) = runAction(
        successMessage = "Announcement published.",
        onSuccess = onSuccess
    ) {
        repository.createAnnouncement(title, titleUrdu, titlePashto, body, bodyUrdu, bodyPashto, priority, pinned)
    }

    fun deleteAnnouncement(id: String) = runAction("Announcement deleted.") {
        repository.deleteAnnouncement(id)
    }

    fun createCompetition(
        title: String,
        titleUrdu: String,
        titlePashto: String,
        category: String,
        description: String,
        venue: String,
        eventDate: String,
        deadline: String,
        feeAmountPkr: Long,
        easypaisaNumber: String,
        easypaisaTitle: String,
        jazzcashNumber: String,
        jazzcashTitle: String,
        status: String,
        onSuccess: () -> Unit
    ) = runAction(
        successMessage = if (status == "DRAFT") {
            "Competition saved as draft (not yet visible to students)."
        } else {
            "Competition published successfully!"
        },
        onSuccess = {
            _competitionsRefreshedData.value = null
            _competitionsRefreshTrigger.value += 1
            onSuccess()
        }
    ) {
        repository.createCompetition(
            title, titleUrdu, titlePashto, category, description, venue, eventDate, deadline,
            feeAmountPkr, easypaisaNumber, easypaisaTitle, jazzcashNumber, jazzcashTitle, status
        )
    }

    fun updateCompetition(
        id: String,
        title: String,
        titleUrdu: String,
        titlePashto: String,
        category: String,
        description: String,
        venue: String,
        eventDate: String,
        deadline: String,
        feeAmountPkr: Long,
        easypaisaNumber: String,
        easypaisaTitle: String,
        jazzcashNumber: String,
        jazzcashTitle: String,
        status: String,
        onSuccess: () -> Unit
    ) = runAction(
        successMessage = "Competition updated.",
        onSuccess = {
            _competitionsRefreshedData.value = null
            _competitionsRefreshTrigger.value += 1
            onSuccess()
        }
    ) {
        repository.updateCompetition(
            id, title, titleUrdu, titlePashto, category, description, venue, eventDate, deadline,
            feeAmountPkr, easypaisaNumber, easypaisaTitle, jazzcashNumber, jazzcashTitle, status
        )
    }

    fun updateCompetitionStatus(id: String, status: String) = runAction(
        successMessage = when (status) {
            "DRAFT" -> "Competition moved to Draft (hidden from students)."
            "OPEN" -> "Competition published & OPEN for student registration!"
            "CLOSED" -> "Student registration is now CLOSED."
            "COMPLETED" -> "Competition marked as COMPLETED."
            else -> "Competition status updated."
        },
        onSuccess = {
            _competitionsRefreshedData.value = null
            _competitionsRefreshTrigger.value += 1
        }
    ) {
        repository.updateCompetitionStatus(id, status)
    }

    fun deleteCompetition(id: String) = runAction(
        successMessage = "Competition deleted.",
        onSuccess = {
            _competitionsRefreshedData.value = null
            _competitionsRefreshTrigger.value += 1
        }
    ) {
        repository.deleteCompetition(id)
    }

    fun savePaymentConfig(
        easypaisaNumber: String,
        easypaisaTitle: String,
        jazzcashNumber: String,
        jazzcashTitle: String,
        instructions: String,
        instructionsUrdu: String,
        instructionsPashto: String,
        onSuccess: () -> Unit
    ) = runAction(
        successMessage = "Official Easypaisa & JazzCash details saved.",
        onSuccess = onSuccess
    ) {
        repository.saveOfficialPaymentConfig(
            easypaisaNumber, easypaisaTitle, jazzcashNumber, jazzcashTitle,
            instructions, instructionsUrdu, instructionsPashto
        )
    }

    fun publishResult(
        competition: Competition,
        position: Long,
        studentName: String,
        fatherName: String,
        madrasaName: String,
        district: String,
        score: Double?,
        remarks: String,
        onSuccess: () -> Unit
    ) = runAction(
        successMessage = "Competition result published.",
        onSuccess = onSuccess
    ) {
        repository.publishResult(competition, position, studentName, fatherName, madrasaName, district, score, remarks)
    }

    fun deleteResult(id: String) = runAction("Result deleted.") {
        repository.deleteResult(id)
    }

    fun deleteEventNews(id: String) = runAction("Entry deleted.") {
        repository.deleteEventNews(id)
    }

    private fun runAction(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = block()
                res.onSuccess {
                    _messages.emit(successMessage)
                    onSuccess()
                }.onFailure { err ->
                    _messages.emit(err.localizedMessage ?: "Operation failed.")
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _busy.value = false
            }
        }
    }

    private fun <T> Flow<T>.mapToUiState(tag: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tag", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        mapToUiState(tag).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private companion object {
        const val TAG = "RabitaVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
