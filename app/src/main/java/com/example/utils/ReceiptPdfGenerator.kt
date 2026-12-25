package com.example.utils

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.CompetitionRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates an official emerald-and-gold Rabitatul Madaris KPK Student Competition
 * Registration Receipt PDF and writes it directly to a Storage Access Framework Uri.
 */
object ReceiptPdfGenerator {

    suspend fun writeReceiptPdf(
        context: Context,
        destinationUri: Uri,
        registration: CompetitionRegistration
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val emerald = Color.rgb(15, 76, 58)
            val emeraldLight = Color.rgb(232, 244, 239)
            val gold = Color.rgb(184, 142, 47)
            val goldLight = Color.rgb(252, 246, 230)
            val ivory = Color.rgb(250, 247, 240)
            val darkText = Color.rgb(26, 35, 31)
            val mutedText = Color.rgb(90, 102, 97)
            val approvedGreen = Color.rgb(22, 101, 52)
            val approvedBg = Color.rgb(220, 252, 231)
            val rejectedRed = Color.rgb(153, 27, 27)
            val rejectedBg = Color.rgb(254, 226, 226)
            val pendingAmber = Color.rgb(146, 64, 14)
            val pendingBg = Color.rgb(254, 243, 199)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Page background
            fillPaint.color = ivory
            canvas.drawRect(0f, 0f, 595f, 842f, fillPaint)

            // Outer ornate double border
            strokePaint.color = emerald
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(RectF(28f, 28f, 567f, 814f), 14f, 14f, strokePaint)

            strokePaint.color = gold
            strokePaint.strokeWidth = 1.2f
            canvas.drawRoundRect(RectF(36f, 36f, 559f, 806f), 10f, 10f, strokePaint)

            // Header Banner
            fillPaint.color = emerald
            canvas.drawRoundRect(RectF(46f, 46f, 549f, 152f), 8f, 8f, fillPaint)

            textPaint.color = Color.rgb(245, 225, 165)
            textPaint.textSize = 13f
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("WIFAQ UL MADARIS AL-ARABIA PAKISTAN — KPK", 297.5f, 76f, textPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 24f
            canvas.drawText("RABITATUL MADARIS KPK", 297.5f, 108f, textPaint)

            val isDemo = registration.isDemoSubmission()
            textPaint.color = if (isDemo) Color.rgb(255, 213, 102) else Color.rgb(220, 238, 230)
            textPaint.textSize = if (isDemo) 11.5f else 12f
            textPaint.typeface = if (isDemo) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            canvas.drawText(
                if (isDemo) "DEMO — TEST DATA ONLY (NOT AN OFFICIAL RECEIPT)"
                else "Official Student Competition Registration Receipt",
                297.5f,
                132f,
                textPaint
            )

            // Registration Number Highlight Strip
            fillPaint.color = goldLight
            canvas.drawRoundRect(RectF(46f, 168f, 549f, 220f), 8f, 8f, fillPaint)
            strokePaint.color = gold
            strokePaint.strokeWidth = 1.2f
            canvas.drawRoundRect(RectF(46f, 168f, 549f, 220f), 8f, 8f, strokePaint)

            textPaint.color = if (isDemo) Color.rgb(146, 64, 14) else mutedText
            textPaint.textSize = 10.5f
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(
                if (isDemo) "DEMO TEST REFERENCE NUMBER (NOT LIVE)" else "UNIQUE REGISTRATION NUMBER",
                297.5f,
                187f,
                textPaint
            )

            textPaint.color = if (isDemo) Color.rgb(146, 64, 14) else emerald
            textPaint.textSize = 20f
            val regNo = registration.registrationNumber.ifBlank { registration.id.take(12).uppercase() }
            canvas.drawText(regNo, 297.5f, 210f, textPaint)

            // Status Badges Row
            val payStatus = registration.paymentStatus
            val regStatus = registration.effectiveRegistrationStatus()

            drawStatusBox(
                canvas = canvas,
                rect = RectF(46f, 236f, 288f, 284f),
                title = "PAYMENT STATUS",
                value = payStatus.replace('_', ' '),
                bgColor = when (payStatus) {
                    "VERIFIED" -> approvedBg
                    "REJECTED" -> rejectedBg
                    else -> pendingBg
                },
                textColor = when (payStatus) {
                    "VERIFIED" -> approvedGreen
                    "REJECTED" -> rejectedRed
                    else -> pendingAmber
                },
                fillPaint = fillPaint,
                textPaint = textPaint
            )

            drawStatusBox(
                canvas = canvas,
                rect = RectF(307f, 236f, 549f, 284f),
                title = "REGISTRATION APPROVAL",
                value = regStatus,
                bgColor = when (regStatus) {
                    "APPROVED" -> approvedBg
                    "REJECTED" -> rejectedBg
                    else -> pendingBg
                },
                textColor = when (regStatus) {
                    "APPROVED" -> approvedGreen
                    "REJECTED" -> rejectedRed
                    else -> pendingAmber
                },
                fillPaint = fillPaint,
                textPaint = textPaint
            )

            // Details Table
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(RectF(46f, 304f, 549f, 680f), 8f, 8f, fillPaint)
            strokePaint.color = Color.rgb(214, 222, 218)
            strokePaint.strokeWidth = 1f
            canvas.drawRoundRect(RectF(46f, 304f, 549f, 680f), 8f, 8f, strokePaint)

            val rows = buildList {
                add("Student Full Name" to registration.studentName)
                add("Father's Name" to registration.fatherName)
                add("Age / Date of Birth" to "${registration.age} yrs" + if (registration.dateOfBirth.isNotBlank()) "  (${registration.dateOfBirth})" else "")
                if (registration.mobileNumber.isNotBlank()) {
                    add("Mobile Number" to registration.mobileNumber)
                }
                add("Madrasa Name" to registration.madrasaName)
                add("Wifaq Affiliation No." to registration.wifaqNumber)
                add(
                    "District / Tehsil" to listOfNotNull(
                        registration.district.takeIf { it.isNotBlank() },
                        registration.tehsil.takeIf { it.isNotBlank() }
                    ).joinToString(" — ").ifBlank { "Khyber Pakhtunkhwa" }
                )
                add("Competition Name" to registration.competitionTitle)
                add("Competition Category" to registration.category)
                add("Registration Fee" to "PKR ${registration.feeAmountPkr}")
                add("Payment Method" to registration.paymentMethod)
                add("Transaction ID (TID)" to registration.transactionId)
                if (registration.documentName.isNotBlank()) {
                    add("Attached Document" to registration.documentName)
                }
            }

            var y = 330f
            val step = if (rows.size > 11) 25f else 28f
            rows.forEachIndexed { idx, (label, value) ->
                if (idx % 2 == 1) {
                    fillPaint.color = emeraldLight
                    canvas.drawRect(47f, y - 16f, 548f, y + 8f, fillPaint)
                }
                textPaint.textAlign = Paint.Align.LEFT
                textPaint.textSize = 11f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.color = mutedText
                canvas.drawText(label, 64f, y, textPaint)

                textPaint.textAlign = Paint.Align.LEFT
                textPaint.textSize = 11.2f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.color = darkText
                val clipped = if (value.length > 44) value.take(42) + "…" else value
                canvas.drawText(clipped, 236f, y, textPaint)

                y += step
            }

            if (registration.adminNotes.isNotBlank()) {
                y += 8f
                textPaint.textAlign = Paint.Align.LEFT
                textPaint.textSize = 10f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                textPaint.color = emerald
                canvas.drawText("Admin Remarks: ${registration.adminNotes.take(74)}", 64f, y.coerceAtMost(670f), textPaint)
            }

            // Footer
            val issuedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())
            fillPaint.color = emeraldLight
            canvas.drawRoundRect(RectF(46f, 704f, 549f, 774f), 8f, 8f, fillPaint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 11f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.color = if (isDemo) Color.rgb(146, 64, 14) else emerald
            canvas.drawText(
                if (isDemo) "DEMO TEST PREVIEW — NOT ISSUED AS AN OFFICIAL RECEIPT"
                else "Issued by Rabitatul Madaris KPK Central Administration",
                297.5f,
                728f,
                textPaint
            )

            textPaint.textSize = 9.5f
            textPaint.typeface = Typeface.DEFAULT
            textPaint.color = mutedText
            canvas.drawText(
                if (isDemo) "This test record was not saved to Firebase or verified as a real payment."
                else "Please bring this receipt (digital or printed) on the day of the competition.",
                297.5f,
                746f,
                textPaint
            )
            canvas.drawText("Downloaded: $issuedDate", 297.5f, 762f, textPaint)

            pdf.finishPage(page)

            val stream = context.contentResolver.openOutputStream(destinationUri)
                ?: error("Unable to open destination file for receipt PDF.")
            stream.use { pdf.writeTo(it) }
            pdf.close()
        }
    }

    private fun drawStatusBox(
        canvas: android.graphics.Canvas,
        rect: RectF,
        title: String,
        value: String,
        bgColor: Int,
        textColor: Int,
        fillPaint: Paint,
        textPaint: Paint
    ) {
        fillPaint.color = bgColor
        canvas.drawRoundRect(rect, 8f, 8f, fillPaint)

        textPaint.color = textColor
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, rect.centerX(), rect.top + 18f, textPaint)

        textPaint.textSize = 13.5f
        canvas.drawText(value, rect.centerX(), rect.top + 37f, textPaint)
    }
}
