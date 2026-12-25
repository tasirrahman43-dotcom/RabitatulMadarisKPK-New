package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Locale

class RabitaRepository(
    private val db: FirebaseFirestore,
    private val storageHelper: StorageUploadHelper? = null,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        storageHelper = StorageUploadHelper(context.applicationContext)
    )

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- PUBLIC REALTIME STREAMS (No login required) ---

    fun observeApprovedMadrasas(): Flow<List<Madrasa>> =
        db.collection("madrasas")
            .whereEqualTo("status", "approved")
            .snapshots()
            .map { snap ->
                snap.toObjects(Madrasa::class.java, estimate)
                    .sortedBy { it.name.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "madrasas")

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, estimate)
                    .sortedWith(
                        compareByDescending<Announcement> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .logAndRethrow(OperationType.LIST, "announcements")

    fun observeCompetitions(): Flow<List<Competition>> =
        db.collection("competitions")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc -> doc.toCompetitionOrNull(estimate) }
                    .sortedWith(
                        compareBy<Competition> { if (it.isOpenForRegistration()) 0 else 1 }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .logAndRethrow(OperationType.LIST, "competitions")

    suspend fun fetchCompetitionsFromServer(): Result<List<Competition>> {
        val path = "competitions"
        return try {
            val snap = try {
                db.collection("competitions").get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                db.collection("competitions").get().await()
            }
            val list = snap.documents.mapNotNull { doc -> doc.toCompetitionOrNull(estimate) }
                .sortedWith(
                    compareBy<Competition> { if (it.isOpenForRegistration()) 0 else 1 }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toCompetitionOrNull(
        behavior: DocumentSnapshot.ServerTimestampBehavior
    ): Competition? {
        runCatching { toObject(Competition::class.java, behavior) }
            .getOrNull()
            ?.let { parsed ->
                val normalized = parsed.normalizedStatus()
                return parsed.copy(
                    id = parsed.id.ifBlank { id },
                    status = normalized
                )
            }

        val rawTitle = getString("title")?.trim().orEmpty()
        if (rawTitle.isBlank()) return null

        val rawFee = get("feeAmountPkr")
        val feeLong = when (rawFee) {
            is Long -> rawFee
            is Int -> rawFee.toLong()
            is Double -> rawFee.toLong()
            is Float -> rawFee.toLong()
            is String -> rawFee.trim().toLongOrNull() ?: 0L
            else -> 0L
        }.coerceIn(0L, 100000L)

        val rawStatus = getString("status")?.trim().orEmpty().uppercase(Locale.ENGLISH)
        val normalizedStatus = when (rawStatus) {
            "DRAFT", "UNPUBLISHED" -> "DRAFT"
            "OPEN", "ACTIVE" -> "OPEN"
            "COMPLETED", "FINISHED", "DONE" -> "COMPLETED"
            else -> "CLOSED"
        }

        val createdTs = getTimestamp("createdAt", behavior)
        val updatedTs = getTimestamp("updatedAt", behavior)

        return Competition(
            id = id,
            title = rawTitle,
            titleUrdu = getString("titleUrdu").orEmpty(),
            titlePashto = getString("titlePashto").orEmpty(),
            category = getString("category")?.trim().orEmpty().uppercase(Locale.ENGLISH)
                .takeIf { it in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH") } ?: "HIFZ",
            description = getString("description").orEmpty(),
            venue = getString("venue").orEmpty(),
            eventDate = getString("eventDate").orEmpty(),
            deadline = getString("deadline").orEmpty(),
            feeAmountPkr = feeLong,
            easypaisaNumber = getString("easypaisaNumber").orEmpty(),
            easypaisaTitle = getString("easypaisaTitle").orEmpty(),
            jazzcashNumber = getString("jazzcashNumber").orEmpty(),
            jazzcashTitle = getString("jazzcashTitle").orEmpty(),
            status = normalizedStatus,
            createdByUid = getString("createdByUid").orEmpty(),
            createdAt = createdTs,
            updatedAt = updatedTs
        )
    }

    fun observeResults(): Flow<List<CompetitionResult>> =
        db.collection("results")
            .snapshots()
            .map { snap ->
                snap.toObjects(CompetitionResult::class.java, estimate)
                    .sortedWith(
                        compareBy<CompetitionResult> { it.competitionTitle }
                            .thenBy { it.position }
                    )
            }
            .logAndRethrow(OperationType.LIST, "results")

    fun observeEventsNews(): Flow<List<EventNews>> =
        db.collection("events_news")
            .snapshots()
            .map { snap ->
                snap.toObjects(EventNews::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "events_news")

    fun observeOfficialPaymentConfig(): Flow<PaymentConfig?> =
        db.collection("payment_config")
            .document("official")
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(PaymentConfig::class.java, estimate) else null
            }
            .logAndRethrow(OperationType.GET, "payment_config/official")

    // --- AUTHENTICATED USER / MADRASA STREAMS ---

    suspend fun checkIsAdmin(uid: String): Boolean {
        val current = auth.currentUser
        if (current == null || uid.isBlank()) return false
        return isBootstrappedAdmin(current)
    }

    fun observeMyMadrasas(uid: String): Flow<List<Madrasa>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            db.collection("madrasas")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Madrasa::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "madrasas", expectedUid = uid)
        )
    }

    fun observeMyRegistrations(uid: String): Flow<List<CompetitionRegistration>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            db.collection("registrations")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompetitionRegistration::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "registrations", expectedUid = uid)
        )
    }

    // --- ADMIN STREAMS ---

    fun observeAllMadrasasForAdmin(uid: String): Flow<List<Madrasa>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("madrasas")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Madrasa::class.java, estimate)
                        .sortedWith(
                            compareBy<Madrasa> { if (it.status == "pending") 0 else 1 }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logAndRethrow(OperationType.LIST, "madrasas", expectedUid = uid)
        )
    }

    fun observeAllMadrasaApplicationsForAdmin(uid: String): Flow<List<MadrasaApplication>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("madrasa_applications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MadrasaApplication::class.java, estimate)
                        .sortedWith(
                            compareBy<MadrasaApplication> { if (it.status == "pending") 0 else 1 }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logAndRethrow(OperationType.LIST, "madrasa_applications", expectedUid = uid)
        )
    }

    fun observeAllRegistrationsForAdmin(uid: String): Flow<List<CompetitionRegistration>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("registrations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompetitionRegistration::class.java, estimate)
                        .sortedWith(
                            compareBy<CompetitionRegistration> {
                                if (it.paymentStatus == "PENDING_VERIFICATION") 0 else 1
                            }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logAndRethrow(OperationType.LIST, "registrations", expectedUid = uid)
        )
    }

    // --- MADRASA MUTATIONS ---

    suspend fun upsertUserProfile(displayName: String, email: String, madrasaId: String? = null, wifaqNumber: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Madrasa Member" }.take(120)
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (email.isNotBlank()) updates["email"] = email.trim().take(160)
                if (!madrasaId.isNullOrBlank()) updates["madrasaId"] = madrasaId.take(128)
                if (!wifaqNumber.isNullOrBlank()) updates["wifaqNumber"] = wifaqNumber.take(64)
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(160).ifBlank { null },
                    "madrasaId" to madrasaId?.take(128)?.ifBlank { null },
                    "wifaqNumber" to wifaqNumber?.take(64)?.ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyWifaqLogin(rawWifaqNumber: String): Result<Madrasa> {
        val wifaqId = normalizeWifaqId(rawWifaqNumber)
        val path = "madrasas/$wifaqId"
        return try {
            val uid = requireUserId()
            require(wifaqId.length in 3..40) { "Enter a valid Wifaq affiliation number." }
            val snap = db.collection("madrasas").document(wifaqId).get().await()
            if (!snap.exists()) {
                return Result.failure(NoSuchElementException("NOT_FOUND"))
            }
            val madrasa = snap.toObject(Madrasa::class.java, estimate)
                ?: return Result.failure(IllegalStateException("Unable to load madrasa record."))
            if (madrasa.ownerUid != uid) {
                return Result.failure(SecurityException("WRONG_OWNER"))
            }
            Result.success(madrasa)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun registerMadrasa(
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
        establishedYear: Int
    ): Result<String> {
        val wifaqId = normalizeWifaqId(rawWifaqNumber)
        val cleanGmail = gmailAddress.trim().lowercase()
        var path = "madrasas/$wifaqId"
        return try {
            val uid = requireUserId()
            require(wifaqId.length in 3..40) { "Wifaq affiliation number must be 3–40 characters." }
            require(name.trim().length in 2..140) { "Madrasa name is required." }
            require(district.trim().length in 2..60) { "District is required." }
            require(tehsil.trim().length in 2..80) { "Tehsil is required." }
            require(nazimName.trim().length in 2..100) { "Nazim name is required." }
            require(mobileNumber.trim().length in 7..25) { "Valid mobile number is required." }
            require(Regex("^[a-zA-Z0-9._%+\\-]+@gmail\\.com$").matches(cleanGmail)) {
                "Please enter a valid @gmail.com address."
            }

            val madrasaRef = db.collection("madrasas").document(wifaqId)
            val appRef = db.collection("madrasa_applications").document(wifaqId)
            path = madrasaRef.path

            val existing = madrasaRef.get().await()
            if (existing.exists()) {
                val existingOwner = existing.getString("ownerUid")
                if (existingOwner != uid) {
                    return Result.failure(IllegalStateException("This Wifaq affiliation number is already registered by another account."))
                }
                val existingStatus = existing.getString("status") ?: "pending"
                return Result.failure(
                    IllegalStateException("This Wifaq affiliation number is already submitted (status: $existingStatus).")
                )
            }

            val publicPayload = mapOf(
                "ownerUid" to uid,
                "wifaqNumber" to wifaqId,
                "name" to name.trim().take(140),
                "nameUrdu" to nameUrdu.trim().take(140).ifBlank { null },
                "namePashto" to namePashto.trim().take(140).ifBlank { null },
                "district" to district.trim().take(60),
                "tehsil" to tehsil.trim().take(80),
                "city" to tehsil.trim().take(80),
                "nazimName" to nazimName.trim().take(100),
                "mohtamimName" to nazimName.trim().take(100),
                "publicPhone" to mobileNumber.trim().take(25),
                "address" to address.trim().take(240).ifBlank { null },
                "category" to category.takeIf { it in listOf("BOYS", "GIRLS", "BOTH") },
                "studentCount" to studentCount.takeIf { it in 0..50000 }?.toLong(),
                "establishedYear" to establishedYear.takeIf { it in 1800..2030 }?.toLong(),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val privateAppPayload = mapOf(
                "ownerUid" to uid,
                "wifaqNumber" to wifaqId,
                "madrasaName" to name.trim().take(140),
                "madrasaNameUrdu" to nameUrdu.trim().take(140).ifBlank { null },
                "madrasaNamePashto" to namePashto.trim().take(140).ifBlank { null },
                "district" to district.trim().take(60),
                "tehsil" to tehsil.trim().take(80),
                "nazimName" to nazimName.trim().take(100),
                "mobileNumber" to mobileNumber.trim().take(25),
                "gmailAddress" to cleanGmail,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(madrasaRef, publicPayload)
            batch.set(appRef, privateAppPayload)
            batch.commit().await()

            upsertUserProfile(
                displayName = auth.currentUser?.displayName ?: nazimName,
                email = auth.currentUser?.email.orEmpty().ifBlank { cleanGmail },
                madrasaId = wifaqId,
                wifaqNumber = wifaqId
            )
            Result.success(wifaqId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitStudentRegistration(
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
        documentUri: Uri?
    ): Result<CompetitionRegistration> {
        var path = "registrations"
        return try {
            val uploader = storageHelper
                ?: return Result.failure(IllegalStateException("Storage uploader not configured."))

            val signedInUid = auth.currentUser?.uid
            val useMadrasaPortal = signedInUid != null &&
                madrasa != null &&
                madrasa.status == "approved" &&
                madrasa.ownerUid == signedInUid

            val effectiveOwnerUid = if (useMadrasaPortal) signedInUid!! else "public"
            val effectiveMadrasaId = if (useMadrasaPortal) madrasa!!.id else "public"
            val submissionMode = if (useMadrasaPortal) "MADRASA_PORTAL" else "PUBLIC_STUDENT"

            val cleanCategory = category.uppercase()
            val cleanWifaq = normalizeWifaqId(wifaqNumber).ifBlank { madrasa?.wifaqNumber.orEmpty() }
            val cleanMadrasaName = madrasaName.trim().ifBlank { madrasa?.name.orEmpty() }
            val cleanDistrict = district.trim().ifBlank { madrasa?.district.orEmpty() }
            val cleanTehsil = tehsil.trim().ifBlank { madrasa?.displayTehsil().orEmpty() }
            val cleanDob = dateOfBirth.trim()
            val cleanMobile = mobileNumber.trim()

            require(competition.isOpenForRegistration()) { "Registration for this competition is closed." }
            require(studentName.trim().length in 2..100) { "Student full name is required." }
            require(fatherName.trim().length in 2..100) { "Father's name is required." }
            require(cleanMadrasaName.length in 2..140) { "Madrasa name is required." }
            require(cleanWifaq.length in 3..40) { "Valid Wifaq affiliation number is required." }
            require(cleanDistrict.length in 2..60) { "District is required." }
            require(cleanTehsil.length in 2..80) { "Tehsil is required." }
            require(cleanDob.length in 6..20) { "Date of birth is required." }
            require(cleanMobile.length in 7..25) { "Valid mobile number is required." }
            require(age in 5..35) { "Student age must be between 5 and 35." }
            require(cleanCategory in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH")) { "Select a valid competition category." }
            require(paymentMethod in listOf("EASYPAISA", "JAZZCASH")) { "Select Easypaisa or JazzCash." }
            require(transactionId.trim().length in 4..64) { "Valid Easypaisa/JazzCash Transaction ID (TID) is required." }

            val docRef = db.collection("registrations").document()
            val regId = docRef.id
            val registrationNumber = generateRegistrationNumber(regId)
            val statusRef = db.collection("registration_status").document(registrationNumber)
            path = docRef.path

            val baseFolder = if (useMadrasaPortal) {
                "registrations/$effectiveOwnerUid/$regId"
            } else {
                "public_registrations/$regId"
            }

            // 1. Upload student photograph to Firebase Storage.
            // Public uploads (no login) must NOT call downloadUrl.await() because storage.rules
            // restricts read access on public_registrations/ strictly to verified admins.
            val uploadedPhoto = uploader.uploadRegistrationImage(
                baseFolder = baseFolder,
                fileName = "student_photo.jpg",
                imageUri = studentPhotoUri,
                fetchDownloadUrl = useMadrasaPortal
            )

            // 2. Upload optional required document (image or PDF) to Firebase Storage
            val uploadedDoc = if (documentUri != null) {
                uploader.uploadRegistrationDocument(
                    baseFolder = baseFolder,
                    docUri = documentUri,
                    fetchDownloadUrl = useMadrasaPortal
                )
            } else null

            // 3. Upload payment receipt screenshot to Firebase Storage
            val uploadedReceipt = uploader.uploadRegistrationImage(
                baseFolder = baseFolder,
                fileName = "payment_receipt.jpg",
                imageUri = paymentReceiptUri,
                fetchDownloadUrl = useMadrasaPortal
            )

            // 4. Save full registration record + zero-PII public status lookup atomically
            val payload = mapOf(
                "ownerUid" to effectiveOwnerUid,
                "submissionMode" to submissionMode,
                "madrasaId" to effectiveMadrasaId,
                "madrasaName" to cleanMadrasaName.take(140),
                "wifaqNumber" to cleanWifaq.take(40),
                "district" to cleanDistrict.take(60),
                "tehsil" to cleanTehsil.take(80),
                "competitionId" to competition.id,
                "competitionTitle" to competition.title.take(160),
                "category" to cleanCategory,
                "studentName" to studentName.trim().take(100),
                "fatherName" to fatherName.trim().take(100),
                "age" to age.toLong(),
                "dateOfBirth" to cleanDob.take(20),
                "mobileNumber" to cleanMobile.trim().take(25),
                "darja" to darja.trim().take(60).ifBlank { null },
                "feeAmountPkr" to competition.feeAmountPkr,
                "paymentMethod" to paymentMethod,
                "senderAccountName" to senderAccountName.trim().take(100).ifBlank { null },
                "senderPhone" to senderPhone.trim().take(25).ifBlank { null },
                "transactionId" to transactionId.trim().take(64),
                "receiptNote" to receiptNote.trim().take(400).ifBlank { null },
                "studentPhotoUrl" to uploadedPhoto.downloadUrl.ifBlank { null },
                "studentPhotoPath" to uploadedPhoto.storagePath,
                "documentUrl" to uploadedDoc?.downloadUrl?.ifBlank { null },
                "documentPath" to uploadedDoc?.storagePath,
                "documentName" to uploadedDoc?.fileName?.ifBlank { null },
                "documentMimeType" to uploadedDoc?.mimeType?.ifBlank { null },
                "paymentReceiptUrl" to uploadedReceipt.downloadUrl.ifBlank { null },
                "paymentReceiptPath" to uploadedReceipt.storagePath,
                "paymentStatus" to "PENDING_VERIFICATION",
                "registrationStatus" to "PENDING",
                "registrationNumber" to registrationNumber,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val statusPayload = mapOf(
                "registrationNumber" to registrationNumber,
                "competitionTitle" to competition.title.take(160),
                "category" to cleanCategory,
                "paymentStatus" to "PENDING_VERIFICATION",
                "registrationStatus" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(docRef, payload)
            batch.set(statusRef, statusPayload)
            batch.commit().await()

            Result.success(
                CompetitionRegistration(
                    id = regId,
                    ownerUid = effectiveOwnerUid,
                    submissionMode = submissionMode,
                    madrasaId = effectiveMadrasaId,
                    madrasaName = cleanMadrasaName.take(140),
                    wifaqNumber = cleanWifaq.take(40),
                    district = cleanDistrict.take(60),
                    tehsil = cleanTehsil.take(80),
                    competitionId = competition.id,
                    competitionTitle = competition.title.take(160),
                    category = cleanCategory,
                    studentName = studentName.trim().take(100),
                    fatherName = fatherName.trim().take(100),
                    age = age.toLong(),
                    dateOfBirth = cleanDob.take(20),
                    mobileNumber = cleanMobile.take(25),
                    darja = darja.trim().take(60),
                    feeAmountPkr = competition.feeAmountPkr,
                    paymentMethod = paymentMethod,
                    senderAccountName = senderAccountName.trim().take(100),
                    senderPhone = senderPhone.trim().take(25),
                    transactionId = transactionId.trim().take(64),
                    receiptNote = receiptNote.trim().take(400),
                    studentPhotoUrl = uploadedPhoto.downloadUrl,
                    studentPhotoPath = uploadedPhoto.storagePath,
                    documentUrl = uploadedDoc?.downloadUrl.orEmpty(),
                    documentPath = uploadedDoc?.storagePath.orEmpty(),
                    documentName = uploadedDoc?.fileName.orEmpty(),
                    documentMimeType = uploadedDoc?.mimeType.orEmpty(),
                    paymentReceiptUrl = uploadedReceipt.downloadUrl,
                    paymentReceiptPath = uploadedReceipt.storagePath,
                    paymentStatus = "PENDING_VERIFICATION",
                    registrationStatus = "PENDING",
                    registrationNumber = registrationNumber
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveStorageDownloadUrl(storagePath: String): Result<String> {
        val uploader = storageHelper
            ?: return Result.failure(IllegalStateException("Storage uploader not configured."))
        return uploader.resolveDownloadUrl(storagePath)
    }

    suspend fun lookupRegistrationStatus(rawRegNumber: String): Result<RegistrationStatusRecord?> {
        val cleanRegNo = rawRegNumber.trim().uppercase(Locale.ENGLISH)
            .replace(Regex("[^A-Z0-9\\-]"), "")
        val path = "registration_status/$cleanRegNo"
        return try {
            require(cleanRegNo.length in 6..48) { "Enter a valid registration number." }
            val snap = db.collection("registration_status").document(cleanRegNo).get().await()
            if (!snap.exists()) return Result.success(null)
            Result.success(snap.toObject(RegistrationStatusRecord::class.java, estimate))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun publishEventNews(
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
        madrasaId: String?
    ): Result<Unit> {
        var path = "events_news"
        return try {
            val uid = requireUserId()
            require(type in listOf("EVENT", "NEWS"))
            require(title.trim().length in 2..180) { "Title is required." }
            require(body.trim().length in 2..4000) { "Description is required." }

            val docRef = db.collection("events_news").document()
            path = docRef.path
            val payload = mapOf(
                "type" to type,
                "title" to title.trim().take(180),
                "titleUrdu" to titleUrdu.trim().take(180).ifBlank { null },
                "titlePashto" to titlePashto.trim().take(180).ifBlank { null },
                "body" to body.trim().take(4000),
                "bodyUrdu" to bodyUrdu.trim().take(4000).ifBlank { null },
                "bodyPashto" to bodyPashto.trim().take(4000).ifBlank { null },
                "eventDate" to eventDate.trim().take(40).ifBlank { null },
                "venue" to venue.trim().take(200).ifBlank { null },
                "authorUid" to uid,
                "authorName" to authorName.trim().take(140).ifBlank { "Rabitatul Madaris KPK" },
                "madrasaId" to madrasaId?.takeIf { it.isNotBlank() }?.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN MUTATIONS ---

    suspend fun updateMadrasaStatus(madrasaId: String, newStatus: String, adminNotes: String): Result<Unit> {
        val path = "madrasas/$madrasaId"
        return try {
            requireUserId()
            require(newStatus in listOf("pending", "approved", "rejected", "suspended"))
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNotes.isNotBlank()) updates["adminNotes"] = adminNotes.trim().take(500)

            val madrasaRef = db.collection("madrasas").document(madrasaId)
            val appRef = db.collection("madrasa_applications").document(madrasaId)
            val appSnap = appRef.get().await()

            val batch = db.batch()
            batch.update(madrasaRef, updates)
            if (appSnap.exists()) {
                batch.update(appRef, updates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyRegistrationPayment(registrationId: String, newStatus: String, adminNotes: String): Result<Unit> {
        val path = "registrations/$registrationId"
        return try {
            val uid = requireUserId()
            require(newStatus in listOf("VERIFIED", "REJECTED", "PENDING_VERIFICATION"))
            val regRef = db.collection("registrations").document(registrationId)
            val regSnap = regRef.get().await()
            val regNo = regSnap.getString("registrationNumber").orEmpty()

            val updates = mutableMapOf<String, Any>(
                "paymentStatus" to newStatus,
                "verifiedByUid" to uid,
                "verifiedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNotes.isNotBlank()) {
                val trimmed = adminNotes.trim().take(500)
                updates["adminNotes"] = trimmed
                if (newStatus == "REJECTED") {
                    updates["rejectionReason"] = trimmed
                }
            }

            val batch = db.batch()
            batch.update(regRef, updates)
            if (regNo.isNotBlank()) {
                val statusRef = db.collection("registration_status").document(regNo)
                val statusSnap = statusRef.get().await()
                if (statusSnap.exists()) {
                    val statusUpdates = mutableMapOf<String, Any>(
                        "paymentStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (newStatus == "REJECTED" && adminNotes.isNotBlank()) {
                        statusUpdates["rejectionReason"] = adminNotes.trim().take(500)
                    }
                    batch.update(statusRef, statusUpdates)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRegistrationApproval(
        registrationId: String,
        newStatus: String,
        existingRegistrationNumber: String,
        notesOrReason: String
    ): Result<String> {
        val path = "registrations/$registrationId"
        return try {
            val uid = requireUserId()
            require(newStatus in listOf("PENDING", "APPROVED", "REJECTED"))
            val generatedNumber = if (newStatus == "APPROVED") {
                existingRegistrationNumber.ifBlank { generateRegistrationNumber(registrationId) }
            } else {
                existingRegistrationNumber
            }
            val regRef = db.collection("registrations").document(registrationId)
            val updates = mutableMapOf<String, Any>(
                "registrationStatus" to newStatus,
                "verifiedByUid" to uid,
                "verifiedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (generatedNumber.isNotBlank()) {
                updates["registrationNumber"] = generatedNumber
            }
            if (notesOrReason.isNotBlank()) {
                val trimmed = notesOrReason.trim().take(500)
                updates["adminNotes"] = trimmed
                if (newStatus == "REJECTED") {
                    updates["rejectionReason"] = trimmed
                } else if (newStatus == "APPROVED") {
                    updates["rejectionReason"] = ""
                }
            } else if (newStatus == "APPROVED") {
                updates["rejectionReason"] = ""
            }

            val batch = db.batch()
            batch.update(regRef, updates)
            if (generatedNumber.isNotBlank()) {
                val statusRef = db.collection("registration_status").document(generatedNumber)
                val statusSnap = statusRef.get().await()
                if (statusSnap.exists()) {
                    val statusUpdates = mutableMapOf<String, Any>(
                        "registrationStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (newStatus == "REJECTED" && notesOrReason.isNotBlank()) {
                        statusUpdates["rejectionReason"] = notesOrReason.trim().take(500)
                    } else if (newStatus == "APPROVED") {
                        statusUpdates["rejectionReason"] = ""
                    }
                    batch.update(statusRef, statusUpdates)
                }
            }
            batch.commit().await()
            Result.success(generatedNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateRegistrationNumber(regId: String): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val suffix = regId.uppercase(Locale.ENGLISH).filter { it.isLetterOrDigit() }.take(6)
            .padEnd(6, '0')
        return "RMKPK-$year-$suffix"
    }

    suspend fun createAnnouncement(
        title: String,
        titleUrdu: String,
        titlePashto: String,
        body: String,
        bodyUrdu: String,
        bodyPashto: String,
        priority: String,
        pinned: Boolean
    ): Result<Unit> {
        var path = "announcements"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..180) { "Title is required." }
            require(body.trim().length in 2..4000) { "Body is required." }
            require(priority in listOf("NORMAL", "IMPORTANT", "URGENT"))

            val docRef = db.collection("announcements").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.trim().take(180),
                "titleUrdu" to titleUrdu.trim().take(180).ifBlank { null },
                "titlePashto" to titlePashto.trim().take(180).ifBlank { null },
                "body" to body.trim().take(4000),
                "bodyUrdu" to bodyUrdu.trim().take(4000).ifBlank { null },
                "bodyPashto" to bodyPashto.trim().take(4000).ifBlank { null },
                "priority" to priority,
                "pinned" to pinned,
                "authorUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = safeDelete("announcements", id)

    suspend fun createCompetition(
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
        status: String
    ): Result<Unit> {
        var path = "competitions"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..160) { "Competition title is required." }
            require(category in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH"))
            require(venue.trim().length in 2..200) { "Venue is required." }
            require(eventDate.trim().length in 4..40) { "Event date is required." }
            require(feeAmountPkr in 0..100000) { "Enter valid PKR fee." }
            require(status in listOf("DRAFT", "OPEN", "CLOSED", "COMPLETED"))

            val docRef = db.collection("competitions").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.trim().take(160),
                "titleUrdu" to titleUrdu.trim().take(160).ifBlank { null },
                "titlePashto" to titlePashto.trim().take(160).ifBlank { null },
                "category" to category,
                "description" to description.trim().take(2000).ifBlank { null },
                "venue" to venue.trim().take(200),
                "eventDate" to eventDate.trim().take(40),
                "deadline" to deadline.trim().take(40).ifBlank { null },
                "feeAmountPkr" to feeAmountPkr,
                "easypaisaNumber" to easypaisaNumber.trim().take(25).ifBlank { null },
                "easypaisaTitle" to easypaisaTitle.trim().take(100).ifBlank { null },
                "jazzcashNumber" to jazzcashNumber.trim().take(25).ifBlank { null },
                "jazzcashTitle" to jazzcashTitle.trim().take(100).ifBlank { null },
                "status" to status,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCompetition(
        competitionId: String,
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
        status: String
    ): Result<Unit> {
        val path = "competitions/$competitionId"
        return try {
            requireUserId()
            require(competitionId.isNotBlank()) { "Competition ID is required." }
            require(title.trim().length in 2..160) { "Competition title is required." }
            require(category in listOf("HIFZ", "QIRAAT", "NAAT", "SPEECH"))
            require(venue.trim().length in 2..200) { "Venue is required." }
            require(eventDate.trim().length in 4..40) { "Event date is required." }
            require(feeAmountPkr in 0..100000) { "Enter valid PKR fee." }
            require(status in listOf("DRAFT", "OPEN", "CLOSED", "COMPLETED"))

            val updates = mapOf<String, Any>(
                "title" to title.trim().take(160),
                "titleUrdu" to titleUrdu.trim().take(160),
                "titlePashto" to titlePashto.trim().take(160),
                "category" to category,
                "description" to description.trim().take(2000),
                "venue" to venue.trim().take(200),
                "eventDate" to eventDate.trim().take(40),
                "deadline" to deadline.trim().take(40),
                "feeAmountPkr" to feeAmountPkr,
                "easypaisaNumber" to easypaisaNumber.trim().take(25),
                "easypaisaTitle" to easypaisaTitle.trim().take(100),
                "jazzcashNumber" to jazzcashNumber.trim().take(25),
                "jazzcashTitle" to jazzcashTitle.trim().take(100),
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("competitions").document(competitionId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCompetitionStatus(competitionId: String, newStatus: String): Result<Unit> {
        val path = "competitions/$competitionId"
        return try {
            requireUserId()
            require(newStatus in listOf("DRAFT", "OPEN", "CLOSED", "COMPLETED"))
            db.collection("competitions").document(competitionId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompetition(id: String): Result<Unit> = safeDelete("competitions", id)

    suspend fun saveOfficialPaymentConfig(
        easypaisaNumber: String,
        easypaisaTitle: String,
        jazzcashNumber: String,
        jazzcashTitle: String,
        instructions: String,
        instructionsUrdu: String,
        instructionsPashto: String
    ): Result<Unit> {
        val path = "payment_config/official"
        return try {
            val uid = requireUserId()
            require(easypaisaNumber.trim().length in 4..25) { "Valid Easypaisa number required." }
            require(easypaisaTitle.trim().length in 2..100) { "Easypaisa title required." }
            require(jazzcashNumber.trim().length in 4..25) { "Valid JazzCash number required." }
            require(jazzcashTitle.trim().length in 2..100) { "JazzCash title required." }

            val payload = mapOf(
                "easypaisaNumber" to easypaisaNumber.trim().take(25),
                "easypaisaTitle" to easypaisaTitle.trim().take(100),
                "jazzcashNumber" to jazzcashNumber.trim().take(25),
                "jazzcashTitle" to jazzcashTitle.trim().take(100),
                "instructions" to instructions.trim().take(1000).ifBlank { null },
                "instructionsUrdu" to instructionsUrdu.trim().take(1000).ifBlank { null },
                "instructionsPashto" to instructionsPashto.trim().take(1000).ifBlank { null },
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("payment_config").document("official").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishResult(
        competition: Competition,
        position: Long,
        studentName: String,
        fatherName: String,
        madrasaName: String,
        district: String,
        score: Double?,
        remarks: String
    ): Result<Unit> {
        var path = "results"
        return try {
            val uid = requireUserId()
            require(position in 1..20) { "Position must be between 1 and 20." }
            require(studentName.trim().length in 2..100) { "Student name is required." }
            require(madrasaName.trim().length in 2..140) { "Madrasa name is required." }
            require(district.trim().length in 2..60) { "District is required." }

            val docRef = db.collection("results").document()
            path = docRef.path
            val payload = mapOf(
                "competitionId" to competition.id,
                "competitionTitle" to competition.title.take(160),
                "category" to competition.category,
                "position" to position,
                "studentName" to studentName.trim().take(100),
                "fatherName" to fatherName.trim().take(100).ifBlank { null },
                "madrasaName" to madrasaName.trim().take(140),
                "district" to district.trim().take(60),
                "score" to score?.takeIf { it in 0.0..1000.0 },
                "remarks" to remarks.trim().take(300).ifBlank { null },
                "publishedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteResult(id: String): Result<Unit> = safeDelete("results", id)
    suspend fun deleteEventNews(id: String): Result<Unit> = safeDelete("events_news", id)

    private suspend fun safeDelete(collection: String, id: String): Result<Unit> {
        val path = "$collection/$id"
        return try {
            requireUserId()
            require(id.isNotBlank())
            db.collection(collection).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
