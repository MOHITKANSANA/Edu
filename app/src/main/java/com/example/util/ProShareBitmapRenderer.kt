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
import com.example.data.cloud.CertificateRecord
import com.example.data.cloud.FeeReceipt
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Generates crisp, shareable PNGs (Course Certificates, Student Digital ID Cards,
 * and Verified Fee Receipts) and shares them securely through FileProvider.
 */
object ProShareBitmapRenderer {

    private fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, shareTitle: String) {
        runCatching {
            val dir = File(context.cacheDir, "shared_pro").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$shareTitle — SUPER RAS RAJASTHAN (https://smartstudyraj.netlify.app)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, shareTitle))
        }
    }

    fun shareCertificatePng(
        context: Context,
        studentName: String,
        rollId: String,
        cert: CertificateRecord
    ) {
        val w = 1400
        val h = 920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#0B1022"), Color.parseColor("#141B34"), Color.parseColor("#090C18")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Gold double border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            color = Color.parseColor("#F5B041")
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#4DFFE082")
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 28f, 28f, outerBorder)
        c.drawRoundRect(RectF(62f, 62f, w - 62f, h - 62f), 20f, 20f, innerBorder)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

        p.color = Color.parseColor("#F5B041")
        p.textSize = 34f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SUPER RAS RAJASTHAN", w / 2f, 165f, p)

        p.color = Color.parseColor("#9BA7C2")
        p.textSize = 24f
        p.typeface = Typeface.DEFAULT
        c.drawText("OFFICIAL ACHIEVEMENT CERTIFICATE", w / 2f, 215f, p)

        p.color = Color.WHITE
        p.textSize = 62f
        p.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        c.drawText(cert.title, w / 2f, 330f, p)

        p.color = Color.parseColor("#B6C2DC")
        p.textSize = 28f
        p.typeface = Typeface.DEFAULT
        c.drawText("This is proudly presented to", w / 2f, 415f, p)

        p.color = Color.parseColor("#22D3EE")
        p.textSize = 64f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(studentName.ifBlank { "RAS Aspirant" }, w / 2f, 505f, p)

        // Underline
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55F5B041")
            strokeWidth = 3f
        }
        c.drawLine(320f, 535f, w - 320f, 535f, lineP)

        p.color = Color.parseColor("#DCE3F2")
        p.textSize = 30f
        p.typeface = Typeface.DEFAULT
        c.drawText(cert.subtitle, w / 2f, 600f, p)

        p.color = Color.parseColor("#10B981")
        p.textSize = 26f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("Milestone: ${cert.milestoneLabel}", w / 2f, 655f, p)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        p.textAlign = Paint.Align.LEFT
        p.color = Color.parseColor("#9BA7C2")
        p.textSize = 24f
        p.typeface = Typeface.DEFAULT
        c.drawText("Roll ID: $rollId", 110f, 795f, p)
        c.drawText("Issued: $dateStr", 110f, 830f, p)

        p.textAlign = Paint.Align.RIGHT
        p.color = Color.parseColor("#F5B041")
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("Verified Digital Seal", w - 110f, 795f, p)
        p.color = Color.parseColor("#9BA7C2")
        p.typeface = Typeface.DEFAULT
        c.drawText("smartstudyraj.netlify.app", w - 110f, 830f, p)

        shareBitmap(context, bmp, "cert_${cert.id}.png", "Share Certificate")
    }

    fun shareStudentIdCardPng(
        context: Context,
        studentName: String,
        rollId: String,
        examLabel: String,
        district: String,
        xpPoints: Long,
        streakDays: Long,
        referralCode: String
    ) {
        val w = 900
        val h = 1320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#0A0F1F"), Color.parseColor("#182246"), Color.parseColor("#0D1326")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 48f, 48f, bg)

        val header = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 240f,
                intArrayOf(Color.parseColor("#F5B041"), Color.parseColor("#D97706")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), 220f, header)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#0B0E17")
        p.textSize = 40f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SUPER RAS RAJASTHAN", w / 2f, 95f, p)
        p.textSize = 24f
        p.typeface = Typeface.DEFAULT
        c.drawText("OFFICIAL STUDENT DIGITAL ID", w / 2f, 145f, p)

        // Monogram badge
        val avatarBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1F2937") }
        val avatarRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = Color.parseColor("#22D3EE")
        }
        c.drawCircle(w / 2f, 320f, 88f, avatarBg)
        c.drawCircle(w / 2f, 320f, 88f, avatarRing)
        val initial = studentName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "R"
        p.color = Color.parseColor("#22D3EE")
        p.textSize = 78f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(initial, w / 2f, 348f, p)

        p.color = Color.WHITE
        p.textSize = 50f
        c.drawText(studentName.ifBlank { "RAS Aspirant" }.take(24), w / 2f, 475f, p)

        p.color = Color.parseColor("#F5B041")
        p.textSize = 30f
        c.drawText("ROLL ID: $rollId", w / 2f, 525f, p)

        // Info card
        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14FFFFFF") }
        c.drawRoundRect(RectF(70f, 575f, w - 70f, 835f), 28f, 28f, box)

        fun row(label: String, value: String, y: Float) {
            p.textAlign = Paint.Align.LEFT
            p.color = Color.parseColor("#9BA7C2")
            p.textSize = 26f
            p.typeface = Typeface.DEFAULT
            c.drawText(label, 110f, y, p)
            p.textAlign = Paint.Align.RIGHT
            p.color = Color.WHITE
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText(value.take(22), w - 110f, y, p)
        }
        row("Target Exam", examLabel, 635f)
        row("District", district.ifBlank { "Rajasthan" }, 695f)
        row("XP & Streak", "$xpPoints XP  •  ${streakDays}d", 755f)
        row("Invite Code", referralCode, 810f)

        // Deterministic QR-style verification matrix
        val qrSize = 250f
        val qrLeft = (w - qrSize) / 2f
        val qrTop = 890f
        val qrBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawRoundRect(RectF(qrLeft - 18f, qrTop - 18f, qrLeft + qrSize + 18f, qrTop + qrSize + 18f), 20f, 20f, qrBg)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B0E17") }
        val grid = 11
        val cell = qrSize / grid
        val seed = abs("$rollId-$referralCode-$examLabel".hashCode())
        for (r in 0 until grid) {
            for (col in 0 until grid) {
                val corner = (r < 3 && col < 3) || (r < 3 && col >= grid - 3) || (r >= grid - 3 && col < 3)
                val bit = ((seed + r * 31 + col * 17 + (r xor col) * 7) % 3) != 0
                if (corner || bit) {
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
        p.color = Color.parseColor("#9BA7C2")
        p.textSize = 24f
        p.typeface = Typeface.DEFAULT
        c.drawText("Scan / Verify ID at smartstudyraj.netlify.app", w / 2f, 1215f, p)
        p.color = Color.parseColor("#10B981")
        p.textSize = 22f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("VERIFIED ACTIVE STUDENT", w / 2f, 1255f, p)

        shareBitmap(context, bmp, "student_id_${rollId.replace("-", "_")}.png", "Share Student ID Card")
    }

    fun shareFeeReceiptPng(context: Context, receipt: FeeReceipt) {
        val w = 1000
        val h = 1180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        c.drawColor(Color.parseColor("#0B0F1E"))
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#151C33") }
        c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 32f, 32f, card)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = if (receipt.status == "VERIFIED") Color.parseColor("#10B981") else Color.parseColor("#F5B041")
        }
        c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 32f, 32f, border)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        p.color = Color.parseColor("#F5B041")
        p.textSize = 38f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("SUPER RAS RAJASTHAN", w / 2f, 130f, p)

        p.color = Color.parseColor("#9BA7C2")
        p.textSize = 26f
        p.typeface = Typeface.DEFAULT
        c.drawText("COACHING FEE PAYMENT RECEIPT", w / 2f, 175f, p)

        p.color = if (receipt.status == "VERIFIED") Color.parseColor("#10B981")
        else if (receipt.status == "REJECTED") Color.parseColor("#F43F5E")
        else Color.parseColor("#F5B041")
        p.textSize = 34f
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("STATUS: ${receipt.status}", w / 2f, 250f, p)

        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33FFFFFF")
            strokeWidth = 2f
        }
        c.drawLine(90f, 290f, w - 90f, 290f, divider)

        fun line(label: String, value: String, y: Float, highlight: Boolean = false) {
            p.textAlign = Paint.Align.LEFT
            p.color = Color.parseColor("#9BA7C2")
            p.textSize = 27f
            p.typeface = Typeface.DEFAULT
            c.drawText(label, 95f, y, p)
            p.textAlign = Paint.Align.RIGHT
            p.color = if (highlight) Color.parseColor("#22D3EE") else Color.WHITE
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText(value.take(28), w - 95f, y, p)
        }

        val dateStr = receipt.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(it)
        } ?: SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())

        line("Receipt No.", receipt.receiptNumber.ifBlank { "Pending Verification" }, 365f, true)
        line("Date", dateStr, 435f)
        line("Student Name", receipt.studentName, 505f)
        line("Batch / Course", receipt.batchTitle, 575f)
        line("Payment Ref / UPI", receipt.paymentRef, 645f)
        line("Base Fee", "₹${receipt.baseAmountInr}", 715f)
        line(
            "Discount ${if (receipt.couponCode.isNotBlank()) "(${receipt.couponCode})" else ""}",
            "- ₹${receipt.discountInr}",
            785f
        )

        c.drawLine(90f, 835f, w - 90f, 835f, divider)
        line("Net Paid Amount", "₹${receipt.finalAmountInr}", 905f, true)

        if (receipt.adminNote.isNotBlank()) {
            p.textAlign = Paint.Align.CENTER
            p.color = Color.parseColor("#B6C2DC")
            p.textSize = 24f
            p.typeface = Typeface.DEFAULT
            c.drawText("Note: ${receipt.adminNote.take(56)}", w / 2f, 995f, p)
        }

        p.textAlign = Paint.Align.CENTER
        p.color = Color.parseColor("#64748B")
        p.textSize = 22f
        c.drawText("Computer-generated digital ledger receipt • smartstudyraj.netlify.app", w / 2f, 1085f, p)

        shareBitmap(context, bmp, "receipt_${receipt.id}.png", "Share Fee Receipt")
    }
}
