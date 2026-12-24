package com.example.data

import androidx.annotation.Keep
import com.example.core.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

val KPK_DISTRICTS: List<String> = listOf(
    "Peshawar",
    "Mardan",
    "Swat",
    "Abbottabad",
    "Nowshera",
    "Charsadda",
    "Swabi",
    "Kohat",
    "Bannu",
    "D.I. Khan",
    "Mansehra",
    "Haripur",
    "Dir Lower",
    "Dir Upper",
    "Malakand",
    "Buner",
    "Shangla",
    "Chitral",
    "Karak",
    "Lakki Marwat",
    "Hangu",
    "Tank",
    "Khyber",
    "Bajaur",
    "Mohmand",
    "Kurram",
    "Orakzai",
    "North Waziristan",
    "South Waziristan",
    "Battagram",
    "Torghar",
    "Kohistan"
)

enum class CompetitionCategory(val code: String) {
    HIFZ("HIFZ"),
    QIRAAT("QIRAAT"),
    NAAT("NAAT"),
    SPEECH("SPEECH");

    companion object {
        fun fromCode(raw: String?): CompetitionCategory =
            entries.firstOrNull { it.code == raw?.uppercase() } ?: HIFZ
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val madrasaId: String = "",
    val wifaqNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Madrasa(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val wifaqNumber: String = "",
    val name: String = "",
    val nameUrdu: String = "",
    val namePashto: String = "",
    val district: String = "",
    val tehsil: String = "",
    val city: String = "",
    val nazimName: String = "",
    val mohtamimName: String = "",
    val publicPhone: String = "",
    val address: String = "",
    val category: String = "BOYS",
    val studentCount: Long = 0L,
    val establishedYear: Long = 0L,
    val status: String = "pending",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> nameUrdu.ifBlank { name }
        AppLanguage.PASHTO -> namePashto.ifBlank { nameUrdu.ifBlank { name } }
        AppLanguage.ENGLISH -> name
    }

    fun displayTehsil(): String = tehsil.ifBlank { city }
    fun displayNazim(): String = nazimName.ifBlank { mohtamimName }
}

@Keep
@IgnoreExtraProperties
data class MadrasaApplication(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val wifaqNumber: String = "",
    val madrasaName: String = "",
    val madrasaNameUrdu: String = "",
    val madrasaNamePashto: String = "",
    val district: String = "",
    val tehsil: String = "",
    val nazimName: String = "",
    val mobileNumber: String = "",
    val gmailAddress: String = "",
    val status: String = "pending",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> madrasaNameUrdu.ifBlank { madrasaName }
        AppLanguage.PASHTO -> madrasaNamePashto.ifBlank { madrasaNameUrdu.ifBlank { madrasaName } }
        AppLanguage.ENGLISH -> madrasaName
    }
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleUrdu: String = "",
    val titlePashto: String = "",
    val body: String = "",
    val bodyUrdu: String = "",
    val bodyPashto: String = "",
    val priority: String = "NORMAL",
    val pinned: Boolean = false,
    val authorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> titleUrdu.ifBlank { title }
        AppLanguage.PASHTO -> titlePashto.ifBlank { titleUrdu.ifBlank { title } }
        AppLanguage.ENGLISH -> title
    }

    fun localizedBody(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> bodyUrdu.ifBlank { body }
        AppLanguage.PASHTO -> bodyPashto.ifBlank { bodyUrdu.ifBlank { body } }
        AppLanguage.ENGLISH -> body
    }
}

@Keep
@IgnoreExtraProperties
data class Competition(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleUrdu: String = "",
    val titlePashto: String = "",
    val category: String = "HIFZ",
    val description: String = "",
    val venue: String = "",
    val eventDate: String = "",
    val deadline: String = "",
    val feeAmountPkr: Long = 0L,
    val easypaisaNumber: String = "",
    val easypaisaTitle: String = "",
    val jazzcashNumber: String = "",
    val jazzcashTitle: String = "",
    val status: String = "OPEN",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> titleUrdu.ifBlank { title }
        AppLanguage.PASHTO -> titlePashto.ifBlank { titleUrdu.ifBlank { title } }
        AppLanguage.ENGLISH -> title
    }

    fun normalizedStatus(): String = when (status.trim().uppercase(Locale.ENGLISH)) {
        "DRAFT", "UNPUBLISHED" -> "DRAFT"
        "OPEN", "ACTIVE" -> "OPEN"
        "COMPLETED", "FINISHED", "DONE" -> "COMPLETED"
        else -> "CLOSED"
    }

    fun isDraft(): Boolean = normalizedStatus() == "DRAFT"
    fun isOpenForRegistration(): Boolean = normalizedStatus() == "OPEN"
    fun isDemoCompetition(): Boolean = id == DEMO_COMPETITION_ID
}

const val DEMO_COMPETITION_ID = "demo_hifz_test_only"

val DEMO_TEST_COMPETITION = Competition(
    id = DEMO_COMPETITION_ID,
    title = "نمونہ حفظ القرآن مقابلہ",
    titleUrdu = "نمونہ حفظ القرآن مقابلہ",
    titlePashto = "نمونہ حفظ القرآن مقابلہ",
    category = "HIFZ",
    description = "DEMO / TEST DATA ONLY — Temporary competition for testing student registration, photo upload, and receipt upload. Not published as a real competition.",
    venue = "DEMO — Test Only (Not Published)",
    eventDate = "2027-01-15",
    deadline = "2027-01-10",
    feeAmountPkr = 500L,
    status = "OPEN"
)

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "",
    val easypaisaNumber: String = "",
    val easypaisaTitle: String = "",
    val jazzcashNumber: String = "",
    val jazzcashTitle: String = "",
    val instructions: String = "",
    val instructionsUrdu: String = "",
    val instructionsPashto: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedInstructions(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> instructionsUrdu.ifBlank { instructions }
        AppLanguage.PASHTO -> instructionsPashto.ifBlank { instructionsUrdu.ifBlank { instructions } }
        AppLanguage.ENGLISH -> instructions
    }
}

@Keep
@IgnoreExtraProperties
data class CompetitionRegistration(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val submissionMode: String = "MADRASA_PORTAL",
    val madrasaId: String = "",
    val madrasaName: String = "",
    val wifaqNumber: String = "",
    val district: String = "",
    val tehsil: String = "",
    val competitionId: String = "",
    val competitionTitle: String = "",
    val category: String = "HIFZ",
    val studentName: String = "",
    val fatherName: String = "",
    val age: Long = 12L,
    val dateOfBirth: String = "",
    val mobileNumber: String = "",
    val darja: String = "",
    val feeAmountPkr: Long = 0L,
    val paymentMethod: String = "EASYPAISA",
    val senderAccountName: String = "",
    val senderPhone: String = "",
    val transactionId: String = "",
    val receiptNote: String = "",
    val studentPhotoUrl: String = "",
    val studentPhotoPath: String = "",
    val documentUrl: String = "",
    val documentPath: String = "",
    val documentName: String = "",
    val documentMimeType: String = "",
    val paymentReceiptUrl: String = "",
    val paymentReceiptPath: String = "",
    val paymentStatus: String = "PENDING_VERIFICATION",
    val registrationStatus: String = "PENDING",
    val registrationNumber: String = "",
    val rejectionReason: String = "",
    val adminNotes: String = "",
    val verifiedByUid: String = "",
    @ServerTimestamp val verifiedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveRegistrationStatus(): String = registrationStatus.ifBlank { "PENDING" }
    fun isReceiptAvailable(): Boolean =
        effectiveRegistrationStatus() == "APPROVED" && registrationNumber.isNotBlank()
    fun isPublicSubmission(): Boolean = submissionMode == "PUBLIC_STUDENT" || ownerUid == "public"
    fun isDemoSubmission(): Boolean =
        submissionMode == "DEMO_TEST" || competitionId == DEMO_COMPETITION_ID || registrationNumber.startsWith("DEMO-")
}

@Keep
@IgnoreExtraProperties
data class RegistrationStatusRecord(
    @DocumentId val id: String = "",
    val registrationNumber: String = "",
    val competitionTitle: String = "",
    val category: String = "HIFZ",
    val paymentStatus: String = "PENDING_VERIFICATION",
    val registrationStatus: String = "PENDING",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompetitionResult(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val competitionTitle: String = "",
    val category: String = "HIFZ",
    val position: Long = 1L,
    val studentName: String = "",
    val fatherName: String = "",
    val madrasaName: String = "",
    val district: String = "",
    val score: Double = 0.0,
    val remarks: String = "",
    val publishedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventNews(
    @DocumentId val id: String = "",
    val type: String = "NEWS",
    val title: String = "",
    val titleUrdu: String = "",
    val titlePashto: String = "",
    val body: String = "",
    val bodyUrdu: String = "",
    val bodyPashto: String = "",
    val eventDate: String = "",
    val venue: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val madrasaId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> titleUrdu.ifBlank { title }
        AppLanguage.PASHTO -> titlePashto.ifBlank { titleUrdu.ifBlank { title } }
        AppLanguage.ENGLISH -> title
    }

    fun localizedBody(lang: AppLanguage): String = when (lang) {
        AppLanguage.URDU -> bodyUrdu.ifBlank { body }
        AppLanguage.PASHTO -> bodyPashto.ifBlank { bodyUrdu.ifBlank { body } }
        AppLanguage.ENGLISH -> body
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
