package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object AppNotificationHelper {
    private const val CHANNEL_ID = "superedu_broadcast_channel"
    private const val CHANNEL_NAME = "SUPER RAS RAJASTHAN Live Alerts"
    private val imageExecutor = Executors.newSingleThreadExecutor()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Admin broadcasts, welcome alerts, new classes, OMR tests & daily current affairs"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showBroadcastNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        imageUrl: String = "",
        linkUrl: String = "",
        isWelcome: Boolean = false
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val safeTitle = title.ifBlank {
            if (isWelcome) "स्वागत है! SUPER RAS RAJASTHAN" else "SUPER RAS RAJASTHAN"
        }

        val cleanLink = linkUrl.trim()
        val hasWebLink = cleanLink.startsWith("http://", ignoreCase = true) ||
            cleanLink.startsWith("https://", ignoreCase = true)

        val clickIntent = if (hasWebLink) {
            Intent(Intent.ACTION_VIEW, Uri.parse(cleanLink)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cleanImg = imageUrl.trim()
        if (cleanImg.isBlank()) {
            dispatchNotification(appContext, notificationId, safeTitle, body, null, pendingIntent)
            return
        }

        // Decode Base64 data URI or fetch HTTP image off main thread for BigPictureStyle
        imageExecutor.execute {
            val bitmap = loadNotificationBitmap(cleanImg)
            dispatchNotification(appContext, notificationId, safeTitle, body, bitmap, pendingIntent)
        }
    }

    private fun dispatchNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        bitmap: Bitmap?,
        pendingIntent: PendingIntent
    ) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (bitmap != null) {
            builder.setLargeIcon(bitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(body)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    private fun loadNotificationBitmap(raw: String): Bitmap? {
        return runCatching {
            if (raw.startsWith("data:image/")) {
                val comma = raw.indexOf(',')
                if (comma < 0) return null
                val bytes = Base64.decode(raw.substring(comma + 1), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } else if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
                val conn = (URL(raw).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    instanceFollowRedirects = true
                }
                conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
            } else {
                null
            }
        }.getOrNull()
    }
}
