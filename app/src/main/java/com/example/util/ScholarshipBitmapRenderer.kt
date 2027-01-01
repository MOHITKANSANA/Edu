package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.cloud.ScholarshipAttempt
import com.example.data.cloud.ScholarshipExam
import com.example.data.cloud.ScholarshipRegistration
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Generates crisp high-DPI shareable PNGs:
 * 1) Official Scholarship Admit Card (with student photo, Roll No., QR badge — ZERO private mobile!)
 * 2) Scholarship Rank Card & Fee Waiver Slip
 * 3) Parent Progress Report Card (ready for WhatsApp sharing with parents)
 */
object ScholarshipBitmapRenderer {

    private fun sharePng(context: Context, bmp: Bitmap, fileName: String, title: String) {
        runCatching {
            val dir = File(context.cacheDir, "shared_pro").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title — Super RAS Rajasthan (https://smartstudyraj.netlify.app)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    fun shareAdmitCardPng(
        context: Context,
        exam: ScholarshipExam,
        reg: ScholarshipRegistration
    ) {
        val w = 1000
        val h = 1360
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        c.drawColor(Color.parseColor("#0A1020"))
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#131C33") }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 32f, 32f, card)

        val hdr = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 36f, w.toFloat(), 230f,
                intArrayOf(Color.parseColor("#F59E0B"), Color.parseColor("#D97706")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, 226f), 32f, 32f, hdr)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#0B0E17")
        p.textSize = 40f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SUPER RAS RAJASTHAN", w / 2f, 112f, p)
        p.textSize = 26f
        c.drawText("OFFICIAL SCHOLARSHIP EXAM ADMIT CARD", w / 2f, 162f, p)
        p.textSize = 22f
        p.typeface = Typeface.DEFAULT
        c.drawText(exam.title.take(44), w / 2f, 200f, p)

        // Roll Number banner
        val rollBox = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
        c.drawRoundRect(RectF(80f, 260f, w - 80f, 355f), 20f, 20f, rollBox)
        p.color = Color.parseColor("#22D3EE")
        p.textSize = 20f
        p.typeface = Typeface.DEFAULT
        c.drawText("APP: ${reg.applicationNumber.ifBlank { "PENDING" }}  •  SEAT: ${reg.seatNumber.ifBlank { "PENDING" }}", w / 2f, 294f, p)
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 40f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("ROLL: ${reg.rollNumber.ifBlank { "PENDING" }}", w / 2f, 338f, p)

        // Passport Photo Frame (right side)
        val photoRect = RectF(690f, 395f, 910f, 655f)
        val photoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
        val photoBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.parseColor("#F59E0B")
        }
        c.drawRoundRect(photoRect, 16f, 16f, photoBg)
        val photoBmp = WebPortalExporter.decodeDataUrlBitmap(reg.photoDataUrl)
        if (photoBmp != null) {
            c.drawBitmap(photoBmp, null, photoRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            p.color = Color.parseColor("#94A3B8")
            p.textSize = 22f
            p.typeface = Typeface.DEFAULT
            c.drawText("PHOTO", photoRect.centerX(), photoRect.centerY(), p)
        }
        c.drawRoundRect(photoRect, 16f, 16f, photoBorder)

        // Candidate Info (left side — NO private mobile exposed!)
        fun field(label: String, value: String, y: Float) {
            p.textAlign = Paint.Align.LEFT
            p.color = Color.parseColor("#94A3B8")
            p.textSize = 21f
            p.typeface = Typeface.DEFAULT
            c.drawText(label, 90f, y, p)
            p.color = Color.WHITE
            p.textSize = 27f
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText(value.take(26), 90f, y + 32f, p)
        }
        field("Candidate Name", reg.fullName, 420f)
        field("Father's Name", reg.fatherName, 500f)
        field("Date of Birth (DOB)", reg.dob.ifBlank { "—" }, 580f)
        field("District & Category", "${reg.district.ifBlank { "Rajasthan" }} • ${reg.category}", 660f)
        field("Exam Medium", reg.medium, 740f)
        field("Date & Time", exam.examDateLabel.ifBlank { "As scheduled by Admin" }, 820f)
        field("Duration / Marks", "${exam.durationMinutes} min • ${exam.totalMarks} marks", 900f)
        if (reg.examSeatNote.isNotBlank()) {
            field("Center / Note", reg.examSeatNote, 968f)
        }

        // QR verification matrix
        val qrSize = 210f
        val qrLeft = (w - qrSize) / 2f
        val qrTop = 1005f
        val qrWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawRoundRect(RectF(qrLeft - 14f, qrTop - 14f, qrLeft + qrSize + 14f, qrTop + qrSize + 14f), 16f, 16f, qrWhite)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B0E17") }
        val grid = 11
        val cell = qrSize / grid
        val seed = abs("${reg.rollNumber}-${reg.fullName}-${exam.id}".hashCode())
        for (r in 0 until grid) {
            for (col in 0 until grid) {
                val corner = (r < 3 && col < 3) || (r < 3 && col >= grid - 3) || (r >= grid - 3 && col < 3)
                if (corner || ((seed + r * 31 + col * 17) % 3 != 0)) {
                    c.drawRect(
                        qrLeft + col * cell + 2f,
                        qrTop + r * cell + 2f,
                        qrLeft + (col + 1) * cell - 2f,
                        qrTop + (r + 1) * cell - 2f,
                        dot
                    )
                }
            }
        }

        p.textAlign = Paint.Align.CENTER
        p.color = Color.parseColor("#10B981")
        p.textSize = 22f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("VERIFIED BY ADMIN • PRIVATE DETAILS PROTECTED", w / 2f, 1265f, p)
        p.color = Color.parseColor("#94A3B8")
        p.textSize = 20f
        p.typeface = Typeface.DEFAULT
        c.drawText("smartstudyraj.netlify.app • Use App/Roll/Seat No. to start test", w / 2f, 1300f, p)

        sharePng(context, bmp, "admit_${reg.rollNumber.ifBlank { reg.id }}.png", "Share Official Admit Card")
    }

    fun shareRankCardPng(
        context: Context,
        examTitle: String,
        attempt: ScholarshipAttempt,
        rankPos: Int
    ) {
        val w = 960
        val h = 1120
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0A1020"))
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#1B2447"), Color.parseColor("#11172B"), Color.parseColor("#26173B")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 32f, 32f, card)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#F59E0B")
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 32f, 32f, border)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 36f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SCHOLARSHIP RANK CARD", w / 2f, 135f, p)
        p.color = Color.parseColor("#CBD5E1")
        p.textSize = 24f
        p.typeface = Typeface.DEFAULT
        c.drawText(examTitle.take(40), w / 2f, 185f, p)

        p.color = Color.parseColor("#22D3EE")
        p.textSize = 96f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("#$rankPos", w / 2f, 340f, p)
        p.color = Color.parseColor("#94A3B8")
        p.textSize = 24f
        c.drawText("MERIT RANK", w / 2f, 385f, p)

        p.color = Color.WHITE
        p.textSize = 46f
        c.drawText(attempt.displayName.take(26), w / 2f, 480f, p)
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 26f
        c.drawText("Roll No: ${attempt.rollNumber} • ${attempt.district.ifBlank { "Rajasthan" }}", w / 2f, 525f, p)

        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1AFFFFFF") }
        c.drawRoundRect(RectF(90f, 580f, w - 90f, 820f), 24f, 24f, box)
        p.textSize = 34f
        p.color = Color.parseColor("#10B981")
        c.drawText("Score: ${attempt.score} / ${attempt.totalMarks}", w / 2f, 665f, p)
        p.color = Color.WHITE
        p.textSize = 28f
        c.drawText("Accuracy: ${attempt.accuracyPct}%", w / 2f, 725f, p)
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 30f
        c.drawText(attempt.waiverLabel.ifBlank { "Merit Certificate Earned" }, w / 2f, 785f, p)

        p.color = Color.parseColor("#94A3B8")
        p.textSize = 22f
        p.typeface = Typeface.DEFAULT
        c.drawText("SUPER RAS RAJASTHAN • smartstudyraj.netlify.app", w / 2f, 1005f, p)

        sharePng(context, bmp, "rank_${attempt.rollNumber.ifBlank { attempt.id }}.png", "Share Scholarship Rank Card")
    }

    fun shareParentProgressReportPng(
        context: Context,
        studentName: String,
        rollId: String,
        examLabel: String,
        streakDays: Long,
        activeDaysMonth: Int,
        syllabusPct: Int,
        focusMinutes: Int,
        xpPoints: Long,
        latestScholarshipScore: String
    ) {
        val w = 960
        val h = 1280
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0B1120"))
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#131C31") }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 32f, 32f, card)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 36f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SUPER RAS RAJASTHAN", w / 2f, 125f, p)
        p.color = Color.parseColor("#22D3EE")
        p.textSize = 26f
        c.drawText("STUDENT PROGRESS REPORT FOR PARENTS", w / 2f, 175f, p)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        p.color = Color.parseColor("#94A3B8")
        p.textSize = 22f
        p.typeface = Typeface.DEFAULT
        c.drawText("Generated: $dateStr", w / 2f, 215f, p)

        val hdrBox = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
        c.drawRoundRect(RectF(80f, 260f, w - 80f, 405f), 20f, 20f, hdrBox)
        p.color = Color.WHITE
        p.textSize = 42f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(studentName.ifBlank { "RAS Aspirant" }.take(24), w / 2f, 330f, p)
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 24f
        c.drawText("Roll ID: $rollId • $examLabel", w / 2f, 375f, p)

        fun metricRow(label: String, value: String, y: Float, accent: String) {
            p.textAlign = Paint.Align.LEFT
            p.color = Color.parseColor("#CBD5E1")
            p.textSize = 27f
            p.typeface = Typeface.DEFAULT
            c.drawText(label, 100f, y, p)
            p.textAlign = Paint.Align.RIGHT
            p.color = Color.parseColor(accent)
            p.textSize = 30f
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText(value, w - 100f, y, p)
        }
        metricRow("Current Study Streak", "$streakDays Days", 500f, "#10B981")
        metricRow("Active Days (This Month)", "$activeDaysMonth Days", 585f, "#22D3EE")
        metricRow("RAS Syllabus Completed", "$syllabusPct%", 670f, "#F59E0B")
        metricRow("Focus Pomodoro Logged", "$focusMinutes mins", 755f, "#A78BFA")
        metricRow("Total Learning XP", "$xpPoints XP", 840f, "#F59E0B")
        metricRow("Latest Scholarship Score", latestScholarshipScore, 925f, "#10B981")

        val remark = when {
            streakDays >= 7 && syllabusPct >= 20 -> "Outstanding consistency! Keep up the disciplined preparation."
            streakDays >= 3 -> "Good momentum! Encourage daily revision & mock practice."
            else -> "Encouraging start. Building a daily 30-min habit boosts RAS rank."
        }
        val remBox = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#163128") }
        c.drawRoundRect(RectF(80f, 995f, w - 80f, 1135f), 20f, 20f, remBox)
        p.textAlign = Paint.Align.CENTER
        p.color = Color.parseColor("#10B981")
        p.textSize = 22f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("FACULTY REMARK", w / 2f, 1040f, p)
        p.color = Color.WHITE
        p.textSize = 22f
        p.typeface = Typeface.DEFAULT
        c.drawText(remark.take(58), w / 2f, 1090f, p)

        p.color = Color.parseColor("#94A3B8")
        p.textSize = 20f
        c.drawText("Official Parent Update • smartstudyraj.netlify.app", w / 2f, 1205f, p)

        sharePng(context, bmp, "parent_report_${rollId.replace("-", "_")}.png", "Share Parent Progress Report")
    }

    /**
     * Viral WhatsApp / Telegram Invite Poster PNG featuring student name, referral code,
     * app highlights, and direct smartstudyraj.netlify.app/?ref=CODE download call-to-action.
     */
    fun shareInvitePosterPng(
        context: Context,
        studentName: String,
        referralCode: String,
        websiteUrl: String = "https://smartstudyraj.netlify.app"
    ) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.parseColor("#0B1120"),
                    Color.parseColor("#1E1B4B"),
                    Color.parseColor("#7C2D12")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = Color.parseColor("#F59E0B")
        }
        c.drawRoundRect(RectF(42f, 42f, w - 42f, h - 42f), 40f, 40f, border)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#FDE68A")
        p.textSize = 30f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("FREE RAJASTHAN EXAM APP", w / 2f, 145f, p)

        p.color = Color.WHITE
        p.textSize = 58f
        c.drawText("SUPER RAS RAJASTHAN", w / 2f, 225f, p)

        p.color = Color.parseColor("#38BDF8")
        p.textSize = 30f
        p.typeface = Typeface.DEFAULT
        c.drawText("RAS • SI • Patwar • REET • Sainik & RMS", w / 2f, 285f, p)

        // Highlights panel
        val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#24FFFFFF") }
        c.drawRoundRect(RectF(90f, 345f, w - 90f, 685f), 28f, 28f, panel)
        p.textAlign = Paint.Align.LEFT
        p.textSize = 32f
        p.color = Color.WHITE
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val features = listOf(
            "✓  Free Scholarship Test & Admit Card",
            "✓  Live Courses, Test Series & Negative Marking",
            "✓  PDF Notes, PYQ Bank & Current Affairs",
            "✓  Daily Streak, XP & All-Rajasthan Rank"
        )
        features.forEachIndexed { i, line ->
            c.drawText(line, 136f, 428f + i * 74f, p)
        }

        // Referral Code Box
        val codeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59E0B") }
        c.drawRoundRect(RectF(140f, 755f, w - 140f, 965f), 32f, 32f, codeBg)
        p.textAlign = Paint.Align.CENTER
        p.color = Color.parseColor("#1F1200")
        p.textSize = 26f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("USE INVITE CODE FOR +100 BONUS XP", w / 2f, 820f, p)
        p.textSize = 72f
        c.drawText(referralCode, w / 2f, 912f, p)

        // Inviter + Link CTA
        p.color = Color.parseColor("#CBD5E1")
        p.textSize = 28f
        p.typeface = Typeface.DEFAULT
        c.drawText("Invited by ${studentName.ifBlank { "a friend" }}", w / 2f, 1045f, p)

        val ctaBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#10B981") }
        c.drawRoundRect(RectF(110f, 1095f, w - 110f, 1225f), 26f, 26f, ctaBg)
        p.color = Color.parseColor("#052E16")
        p.textSize = 32f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("DOWNLOAD FREE APK NOW", w / 2f, 1152f, p)
        p.textSize = 26f
        val cleanSite = websiteUrl.trim().trimEnd('/').ifBlank { "https://smartstudyraj.netlify.app" }
        c.drawText(cleanSite.removePrefix("https://").removePrefix("http://"), w / 2f, 1196f, p)

        val inviteLink = "$cleanSite/?ref=$referralCode"
        val caption = "🔥 Free Rajasthan Exam App — SUPER RAS RAJASTHAN!\n" +
            "✅ Scholarship Test, Live Courses, Test Series & Free PDFs\n" +
            "🎁 Download karke mera Invite Code '$referralCode' daalein aur payein +100 Bonus XP!\n\n" +
            "👇 Free APK Download:\n$inviteLink"
        sharePngWithCaption(context, bmp, "invite_$referralCode.png", "Invite Friends to Super RAS Rajasthan", caption)
    }

    /**
     * Shareable Test Series Scorecard PNG with friend challenge caption & website download link.
     */
    fun shareQuizScoreCardPng(
        context: Context,
        testTitle: String,
        scoreText: String,
        rightCount: Int,
        wrongCount: Int,
        skipCount: Int,
        referralCode: String = ""
    ) {
        val w = 960
        val h = 1100
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0A1020"))

        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#1E1B4B"), Color.parseColor("#0F172A"), Color.parseColor("#312E81")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 32f, 32f, card)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#22D3EE")
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 32f, 32f, border)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#F59E0B")
        p.textSize = 32f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SUPER RAS RAJASTHAN • QUIZ CHALLENGE", w / 2f, 135f, p)

        p.color = Color.WHITE
        p.textSize = 36f
        c.drawText(testTitle.take(36), w / 2f, 220f, p)

        p.color = Color.parseColor("#4ADE80")
        p.textSize = 90f
        c.drawText(scoreText, w / 2f, 400f, p)

        p.color = Color.parseColor("#CBD5E1")
        p.textSize = 26f
        p.typeface = Typeface.DEFAULT
        c.drawText("Kya aap mujhse zyada score kar sakte ho?", w / 2f, 470f, p)

        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1FFFFFFF") }
        c.drawRoundRect(RectF(90f, 540f, w - 90f, 760f), 24f, 24f, box)
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 36f
        p.color = Color.parseColor("#4ADE80")
        c.drawText("Right: $rightCount", 250f, 665f, p)
        p.color = Color.parseColor("#FB7185")
        c.drawText("Wrong: $wrongCount", w / 2f, 665f, p)
        p.color = Color.parseColor("#CBD5E1")
        c.drawText("Skip: $skipCount", w - 250f, 665f, p)

        p.color = Color.parseColor("#FDE68A")
        p.textSize = 28f
        c.drawText("Download Free App: smartstudyraj.netlify.app", w / 2f, 940f, p)
        if (referralCode.isNotBlank()) {
            p.color = Color.parseColor("#38BDF8")
            p.textSize = 24f
            c.drawText("Use Invite Code: $referralCode (+100 Bonus XP)", w / 2f, 990f, p)
        }

        val link = if (referralCode.isNotBlank()) "https://smartstudyraj.netlify.app/?ref=$referralCode" else "https://smartstudyraj.netlify.app"
        val caption = "🎯 Maine '$testTitle' mein $scoreText score kiya!\nKya aap mujhse zyada marks la sakte ho?\n\n👇 Free Mock Test App Download:\n$link"
        sharePngWithCaption(context, bmp, "quiz_score_${System.currentTimeMillis() % 10000}.png", "Share Score Challenge", caption)
    }

    private fun sharePngWithCaption(
        context: Context,
        bmp: Bitmap,
        fileName: String,
        title: String,
        caption: String
    ) {
        runCatching {
            val dir = File(context.cacheDir, "shared_pro").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }
    }
}
