package com.hydrotrack.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hydrotrack.app.MainActivity
import com.hydrotrack.app.R
import java.text.NumberFormat
import java.util.Locale

object HydrationNotificationHelper {

    const val CHANNEL_ID = "hydrotrack_hydration_reminders"
    const val NOTIFICATION_ID_REMINDER = 1001
    const val NOTIFICATION_ID_TEST = 1002

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios de hidratación",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos inteligentes para mantener tu hidratación efectiva diaria."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showHydrationNotification(
        context: Context,
        effectiveMl: Int,
        targetMl: Int,
        isTest: Boolean = false
    ): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        if (!hasNotificationPermission(appContext)) return false

        val notificationId = if (isTest) NOTIFICATION_ID_TEST else NOTIFICATION_ID_REMINDER
        val formatter = NumberFormat.getIntegerInstance(Locale("es", "ES"))
        val remainingMl = (targetMl - effectiveMl).coerceAtLeast(0)

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickAddIntent = Intent(appContext, QuickHydrateNotificationReceiver::class.java).apply {
            action = QuickHydrateNotificationReceiver.ACTION_QUICK_ADD_WATER
            putExtra(QuickHydrateNotificationReceiver.EXTRA_VOLUME_ML, 250)
            putExtra(QuickHydrateNotificationReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val quickAddPendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId + 100,
            quickAddIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) {
            "Notificación de prueba · HydroTrack"
        } else {
            "Hora de hidratarte 💧"
        }

        val body = if (remainingMl > 0) {
            "Llevas ${formatter.format(effectiveMl)} / ${formatter.format(targetMl)} ml efectivos. Te faltan ${formatter.format(remainingMl)} ml."
        } else {
            "Llevas ${formatter.format(effectiveMl)} / ${formatter.format(targetMl)} ml efectivos."
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_water)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_notification_water,
                "+250 ml Agua",
                quickAddPendingIntent
            )
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
