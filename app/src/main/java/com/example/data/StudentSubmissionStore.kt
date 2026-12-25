package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists only the current device's own submitted student registration slips locally
 * so students who registered WITHOUT a Gmail account can re-open their unique
 * Registration Number, refresh live Pending/Approved/Rejected status from the
 * zero-PII `/registration_status/{regNo}` lookup, and download their official PDF receipt.
 */
class StudentSubmissionStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _submissions = MutableStateFlow(loadAll())
    val submissions: StateFlow<List<CompetitionRegistration>> = _submissions.asStateFlow()

    fun save(reg: CompetitionRegistration) {
        val current = _submissions.value.toMutableList()
        current.removeAll { it.registrationNumber == reg.registrationNumber && reg.registrationNumber.isNotBlank() }
        current.add(0, reg)
        val trimmed = current.take(MAX_STORED)
        persist(trimmed)
        _submissions.value = trimmed
    }

    fun updateStatus(statusRecord: RegistrationStatusRecord) {
        if (statusRecord.registrationNumber.isBlank()) return
        val updated = _submissions.value.map { existing ->
            if (existing.registrationNumber == statusRecord.registrationNumber) {
                existing.copy(
                    paymentStatus = statusRecord.paymentStatus,
                    registrationStatus = statusRecord.registrationStatus,
                    rejectionReason = statusRecord.rejectionReason
                )
            } else {
                existing
            }
        }
        persist(updated)
        _submissions.value = updated
    }

    private fun loadAll(): List<CompetitionRegistration> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CompetitionRegistration(
                            id = o.optString("id"),
                            ownerUid = o.optString("ownerUid", "public"),
                            submissionMode = o.optString("submissionMode", "PUBLIC_STUDENT"),
                            madrasaId = o.optString("madrasaId", "public"),
                            madrasaName = o.optString("madrasaName"),
                            wifaqNumber = o.optString("wifaqNumber"),
                            district = o.optString("district"),
                            tehsil = o.optString("tehsil"),
                            competitionId = o.optString("competitionId"),
                            competitionTitle = o.optString("competitionTitle"),
                            category = o.optString("category", "HIFZ"),
                            studentName = o.optString("studentName"),
                            fatherName = o.optString("fatherName"),
                            age = o.optLong("age", 12L),
                            dateOfBirth = o.optString("dateOfBirth"),
                            mobileNumber = o.optString("mobileNumber"),
                            darja = o.optString("darja"),
                            feeAmountPkr = o.optLong("feeAmountPkr", 0L),
                            paymentMethod = o.optString("paymentMethod", "EASYPAISA"),
                            senderAccountName = o.optString("senderAccountName"),
                            senderPhone = o.optString("senderPhone"),
                            transactionId = o.optString("transactionId"),
                            receiptNote = o.optString("receiptNote"),
                            studentPhotoUrl = o.optString("studentPhotoUrl"),
                            documentUrl = o.optString("documentUrl"),
                            documentName = o.optString("documentName"),
                            documentMimeType = o.optString("documentMimeType"),
                            paymentStatus = o.optString("paymentStatus", "PENDING_VERIFICATION"),
                            registrationStatus = o.optString("registrationStatus", "PENDING"),
                            registrationNumber = o.optString("registrationNumber"),
                            rejectionReason = o.optString("rejectionReason")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<CompetitionRegistration>) {
        val arr = JSONArray()
        list.forEach { reg ->
            arr.put(
                JSONObject().apply {
                    put("id", reg.id)
                    put("ownerUid", reg.ownerUid)
                    put("submissionMode", reg.submissionMode)
                    put("madrasaId", reg.madrasaId)
                    put("madrasaName", reg.madrasaName)
                    put("wifaqNumber", reg.wifaqNumber)
                    put("district", reg.district)
                    put("tehsil", reg.tehsil)
                    put("competitionId", reg.competitionId)
                    put("competitionTitle", reg.competitionTitle)
                    put("category", reg.category)
                    put("studentName", reg.studentName)
                    put("fatherName", reg.fatherName)
                    put("age", reg.age)
                    put("dateOfBirth", reg.dateOfBirth)
                    put("mobileNumber", reg.mobileNumber)
                    put("darja", reg.darja)
                    put("feeAmountPkr", reg.feeAmountPkr)
                    put("paymentMethod", reg.paymentMethod)
                    put("senderAccountName", reg.senderAccountName)
                    put("senderPhone", reg.senderPhone)
                    put("transactionId", reg.transactionId)
                    put("receiptNote", reg.receiptNote)
                    put("studentPhotoUrl", reg.studentPhotoUrl)
                    put("documentUrl", reg.documentUrl)
                    put("documentName", reg.documentName)
                    put("documentMimeType", reg.documentMimeType)
                    put("paymentStatus", reg.paymentStatus)
                    put("registrationStatus", reg.registrationStatus)
                    put("registrationNumber", reg.registrationNumber)
                    put("rejectionReason", reg.rejectionReason)
                }
            )
        }
        prefs.edit().putString(KEY_ITEMS, arr.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "rabita_local_student_slips"
        const val KEY_ITEMS = "items_json"
        const val MAX_STORED = 25
    }
}
