package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.cloud.CommunityConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class DomainCheckResult(
    val url: String,
    val httpCode: Int,
    val packageMatched: Boolean,
    val shaMatched: Boolean,
    val summary: String
)

/**
 * Generates escaped self-contained website HTML (index.html, privacy.html) and
 * Android App Links Digital Asset Links JSON (assetlinks.json), plus live HTTPS checker
 * and Photo Picker thumbnail compressor for Scholarship Admit Cards.
 */
object WebPortalExporter {

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    fun readSigningSha(context: Context, algorithm: String = "SHA-256"): String {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val sigs = info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures?.firstOrNull()?.toByteArray()
            } ?: return ""
            val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("")
    }

    fun buildAssetLinksJson(context: Context): String {
        val pkg = context.packageName
        val sha256 = readSigningSha(context, "SHA-256").ifBlank { "REPLACE_WITH_YOUR_PLAY_OR_RELEASE_SHA256" }
        return """
[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "$pkg",
      "sha256_cert_fingerprints": [
        "$sha256"
      ]
    }
  }
]
        """.trimIndent()
    }

    fun buildPrivacyHtml(cfg: CommunityConfig): String {
        val email = escapeHtml(cfg.supportEmail.ifBlank { "mohitkansana82@gmail.com" })
        val site = escapeHtml(cfg.websiteUrl.ifBlank { "https://smartstudyraj.netlify.app" })
        return """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Privacy Policy — SUPER RAS RAJASTHAN</title>
<style>
body{font-family:system-ui,-apple-system,sans-serif;background:#0b1120;color:#e2e8f0;margin:0;padding:24px;line-height:1.65}
.card{max-width:780px;margin:auto;background:#131c31;border:1px solid #26324d;border-radius:18px;padding:28px}
h1,h2{color:#f59e0b;margin-top:22px}h1{margin-top:0}a{color:#22d3ee}
</style></head><body><div class="card">
<h1>Privacy Policy</h1>
<p><strong>SUPER RAS RAJASTHAN</strong> respects every student's privacy. This policy explains what data we collect and how we protect it.</p>
<h2>1. Information We Collect</h2>
<ul>
<li><strong>Google Sign-In Profile:</strong> Name, email, and profile picture to personalize your account and sync progress across devices.</li>
<li><strong>Study &amp; Exam Progress:</strong> Quiz attempts, syllabus checklist, bookmarks, handwritten ink notes (stored locally on your device), and leaderboard XP (public leaderboard never exposes your email or phone).</li>
<li><strong>Scholarship Registrations:</strong> Name, father's name, district, category, medium, optional passport photo, and private mobile number. Mobile numbers are strictly visible only to the applicant and authorized coaching Admin for verification calls.</li>
</ul>
<h2>2. Permissions We Use</h2>
<ul>
<li><strong>Internet:</strong> To sync classes, PDFs, tests, and cloud progress.</li>
<li><strong>Notifications (optional):</strong> For live class reminders and important coaching announcements.</li>
<li><strong>Camera / Photo Picker:</strong> Only when you explicitly pick a photo for your profile, Mains copy evaluation, or Scholarship Admit Card. We never scan your gallery automatically.</li>
</ul>
<h2>3. Data Deletion &amp; Contact</h2>
<p>To request account or data deletion, email <a href="mailto:$email">$email</a> or visit <a href="$site">$site</a>. Verified requests are completed within 7 business days.</p>
</div></body></html>
        """.trimIndent()
    }

    fun buildCompanionWebsiteHtml(cfg: CommunityConfig): String {
        val site = escapeHtml(cfg.websiteUrl.ifBlank { "https://smartstudyraj.netlify.app" })
        val email = escapeHtml(cfg.supportEmail.ifBlank { "mohitkansana82@gmail.com" })
        val phone = escapeHtml(cfg.helplinePhone)
        val apkHref = escapeHtml(cfg.apkDownloadUrl.trim().ifBlank { "superras://open" })
        val apkLabel = escapeHtml(cfg.apkVersionLabel.ifBlank { "Latest Free APK" })
        val tagline = escapeHtml(cfg.promoTagline.ifBlank { "Rajasthan RAS, SI, Patwar, REET & Sainik Exam Preparation" })
        val ctaText = if (cfg.apkDownloadUrl.isNotBlank()) "Download Free APK" else "Launch Android App"
        val waBtn = if (cfg.whatsappUrl.isNotBlank()) """<a class="btn sec" href="${escapeHtml(cfg.whatsappUrl)}">WhatsApp Channel</a>""" else ""
        val tgBtn = if (cfg.telegramUrl.isNotBlank()) """<a class="btn sec" href="${escapeHtml(cfg.telegramUrl)}">Telegram Group</a>""" else ""
        val ytBtn = if (cfg.youtubeUrl.isNotBlank()) """<a class="btn sec" href="${escapeHtml(cfg.youtubeUrl)}">YouTube Classes</a>""" else ""
        return """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Super RAS Rajasthan — Free APK Download &amp; Official Portal</title>
<meta name="description" content="$tagline — Free Scholarship Exam, Live Courses, Test Series, PDF Notes &amp; PYQ Bank.">
<meta property="og:type" content="website">
<meta property="og:url" content="$site">
<meta property="og:title" content="Super RAS Rajasthan — Free Exam Prep App">
<meta property="og:description" content="$tagline. Download free APK for Scholarship Tests, Admit Cards, Mock Series &amp; Free PDFs!">
<meta name="twitter:card" content="summary_large_image">
<style>
*{box-sizing:border-box}body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:linear-gradient(160deg,#060913,#111a34 55%,#1e1233);color:#f8fafc;min-height:100vh}
.wrap{max-width:960px;margin:auto;padding:22px 16px 64px}
header{display:flex;align-items:center;justify-content:space-between;padding:8px 0 24px;gap:12px}
.brand{font-weight:900;letter-spacing:.5px;color:#f59e0b;font-size:18px}
.pill{display:inline-block;padding:6px 14px;border-radius:999px;background:rgba(16,185,129,.18);border:1px solid rgba(16,185,129,.55);color:#6ee7b7;font-size:12px;font-weight:700;margin-bottom:14px}
.hero{background:rgba(19,28,49,.88);border:1.5px solid rgba(245,158,11,.42);border-radius:26px;padding:34px 22px;text-align:center}
h1{font-size:32px;line-height:1.18;margin:0 0 12px}
p.lead{color:#cbd5e1;max-width:640px;margin:0 auto 22px;font-size:15px}
.refbox{display:none;max-width:420px;margin:0 auto 18px;padding:12px 16px;border-radius:14px;background:rgba(245,158,11,.18);border:1px solid #f59e0b;color:#fde68a;font-size:13px;font-weight:700}
.btns{display:flex;flex-wrap:wrap;gap:12px;justify-content:center}
.btn{display:inline-block;padding:14px 24px;border-radius:14px;text-decoration:none;font-weight:800;font-size:15px;background:linear-gradient(135deg,#f59e0b,#ea580c);color:#0b0e17}
.btn.open{background:#10b981;color:#052e16}
.btn.sec{background:#1e293b;color:#f8fafc;border:1px solid #334155;font-size:13px;padding:11px 18px}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:14px;margin-top:26px}
.card{background:#131c31;border:1px solid #26324d;border-radius:18px;padding:18px}
.card h3{color:#22d3ee;margin:0 0 6px;font-size:16px}.card p{color:#94a3b8;margin:0;font-size:13px}
.steps{margin-top:28px;background:rgba(15,23,42,.92);border:1px solid rgba(56,189,248,.35);border-radius:20px;padding:22px}
.steps h2{margin:0 0 12px;font-size:19px;color:#38bdf8}
.step{display:flex;gap:12px;align-items:flex-start;margin:10px 0;color:#e2e8f0;font-size:13.5px}
.num{flex:0 0 28px;height:28px;border-radius:50%;background:#f59e0b;color:#0b0e17;font-weight:900;display:flex;align-items:center;justify-content:center;font-size:13px}
footer{text-align:center;color:#94a3b8;font-size:12px;margin-top:38px}
footer a{color:#f59e0b;text-decoration:none}
</style></head><body><div class="wrap">
<header><div class="brand">SUPER RAS RAJASTHAN</div><a class="btn sec" id="openAppTop" href="superras://open">Open App</a></header>
<section class="hero">
<div class="pill">✓ $apkLabel • Official Direct Download</div>
<h1>$tagline</h1>
<p class="lead">Live batches, free Scholarship Exams with official Roll No. Admit Cards, Test Series with negative marking, PDF Notes, PYQ Bank &amp; daily revision streaks.</p>
<div class="refbox" id="refBanner"></div>
<div class="btns">
<a class="btn" href="$apkHref">⬇ $ctaText</a>
<a class="btn open" id="openAppHero" href="superras://open">Already Installed? Open App</a>
</div>
<div class="btns" style="margin-top:14px">
$waBtn $tgBtn $ytBtn
</div>
</section>
<section class="steps">
<h2>Safe Install Guide (3 Easy Steps)</h2>
<div class="step"><div class="num">1</div><div><strong>Download APK:</strong> Upar diye <em>Download Free APK</em> button par tap karein aur file download hone dein.</div></div>
<div class="step"><div class="num">2</div><div><strong>Allow Install:</strong> Browser pooche to <em>Settings → Allow from this source</em> ON karein (sirf official website se download karein).</div></div>
<div class="step"><div class="num">3</div><div><strong>Sign In &amp; Start:</strong> App kholkar Google Sign-In karein. Scholarship Test, Free PDFs aur Test Series turant ready!</div></div>
</section>
<section class="grid">
<div class="card"><h3>Scholarship Admit Card</h3><p>Register online, get Admin-verified Roll &amp; Seat Number Admit Card, attempt test &amp; win free courses.</p></div>
<div class="card"><h3>Live Courses &amp; PDFs</h3><p>Stream batches with Google Drive PDFs, saved progress &amp; quick doubt support.</p></div>
<div class="card"><h3>Test Series &amp; PYQs</h3><p>Real exam timer, negative marking, instant scorecard &amp; shareable challenge cards.</p></div>
<div class="card"><h3>Refer &amp; Earn XP</h3><p>Invite classmates using your code and earn +100 Bonus XP &amp; Top Promoter recognition.</p></div>
</section>
<footer>
<p>© Super RAS Rajasthan • <a href="$site">$site</a> • Support: <a href="mailto:$email">$email</a>${if (phone.isNotBlank()) " • Helpline: $phone" else ""}</p>
<p><a href="privacy.html">Privacy Policy &amp; Terms</a></p>
</footer></div>
<script>
(function(){var r=new URLSearchParams(window.location.search).get('ref');if(r){r=r.replace(/[^a-zA-Z0-9_-]/g,'').toUpperCase().slice(0,24);if(r){var b=document.getElementById('refBanner');b.style.display='block';b.textContent='🎁 Friend Invite Code: '+r+' — Install app & enter this code for +100 Bonus XP!';var u='superras://open?ref='+encodeURIComponent(r);document.getElementById('openAppTop').href=u;document.getElementById('openAppHero').href=u;}}})();
</script></body></html>
        """.trimIndent()
    }

    fun shareTextFile(context: Context, fileName: String, content: String, mimeType: String, chooserTitle: String) {
        runCatching {
            val dir = File(context.cacheDir, "shared_pro").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        }
    }

    suspend fun verifyAssetLinksLive(context: Context, domain: String): DomainCheckResult =
        withContext(Dispatchers.IO) {
            val cleanDomain = domain.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .trimEnd('/')
                .ifBlank { "smartstudyraj.netlify.app" }
            val url = "https://$cleanDomain/.well-known/assetlinks.json"
            val pkg = context.packageName
            val expectedSha = readSigningSha(context, "SHA-256")
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                }
                val code = conn.responseCode
                val body = if (code in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText().take(20_000) }
                } else ""
                conn.disconnect()
                val pkgOk = body.contains(pkg, ignoreCase = false)
                val shaOk = expectedSha.isNotBlank() && body.contains(expectedSha, ignoreCase = true)
                val summary = when {
                    code != 200 -> "HTTP $code — Upload assetlinks.json to $url over HTTPS."
                    pkgOk && shaOk -> "VERIFIED! Android will automatically enable Open by default."
                    pkgOk -> "File found & package matched, but SHA-256 does not match this APK signature."
                    else -> "File returned HTTP 200, but package_name '$pkg' is missing."
                }
                DomainCheckResult(url, code, pkgOk, shaOk, summary)
            }.getOrElse { err ->
                DomainCheckResult(
                    url = url,
                    httpCode = 0,
                    packageMatched = false,
                    shaMatched = false,
                    summary = "Unreachable (${err.localizedMessage ?: "No file hosted yet"}). Upload assetlinks.json to $url."
                )
            }
        }

    /**
     * Compresses a user-selected Photo Picker URI into a tiny JPEG data URL (~25-70 KB)
     * so it fits comfortably inside a Firestore document while rendering crisply on Admit Cards.
     */
    suspend fun compressUriToDataUrl(context: Context, uri: Uri, maxDimPx: Int = 260, quality: Int = 72): String? =
        withContext(Dispatchers.IO) {
            encodePickedImageToDataUrl(context, uri, maxDimPx, quality).ifBlank { null }
        }

    suspend fun compressImageToDataUrl(context: Context, uri: Uri, maxDimPx: Int = 260, quality: Int = 72): String =
        withContext(Dispatchers.IO) {
            encodePickedImageToDataUrl(context, uri, maxDimPx, quality)
        }

    fun encodePickedImageToDataUrl(context: Context, uri: Uri, maxDimPx: Int = 360, quality: Int = 75): String =
        runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return ""
            val raw = input.use { BitmapFactory.decodeStream(it) } ?: return ""
            val scale = maxDimPx.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1).toFloat()
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else raw
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), out)
            val bytes = out.toByteArray()
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrDefault("")

    fun decodeDataUrlBitmap(dataUrl: String): Bitmap? {
        if (!dataUrl.startsWith("data:image")) return null
        return runCatching {
            val base64 = dataUrl.substringAfter(",", "")
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
