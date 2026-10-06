package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.Booking

object TigerSportNotificationManager {
    private const val TAG = "TigerNotificationMgr"
    const val CHANNEL_ID = "tiger_sports_bookings_channel"
    private const val CHANNEL_NAME = "Tiger Sports Booking Alerts"
    private const val CHANNEL_DESCRIPTION = "Alerts for confirmed bookings, cancellations, and reservation updates"

    fun initNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
                enableLights(true)
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showBookingConfirmedNotification(context: Context, booking: Booking) {
        try {
            initNotificationChannel(context)
            if (!hasNotificationPermission(context)) {
                Log.d(TAG, "Notification permission not granted, skipping system alert")
                return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                booking.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val durationLabel = formatDurationLabel(booking.durationHours)
            val title = "🎾 Booking Confirmed! (${booking.courtName})"
            val content = "Reservation on ${booking.date} at ${booking.startTime} ($durationLabel) is confirmed! Ref: ${booking.id}"

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText("$content\nCustomer: ${booking.customerName}"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(booking.id.hashCode(), notification)
        } catch (e: Exception) {
            Log.e(TAG, "Error displaying confirmed notification: ${e.message}")
        }
    }

    fun showBookingCancelledNotification(context: Context, booking: Booking) {
        try {
            initNotificationChannel(context)
            if (!hasNotificationPermission(context)) {
                Log.d(TAG, "Notification permission not granted, skipping system alert")
                return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                booking.id.hashCode() + 1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = "❌ Booking Cancelled"
            val content = "Reservation ${booking.id} on ${booking.courtName} for ${booking.date} at ${booking.startTime} has been cancelled."

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(booking.id.hashCode() + 1, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Error displaying cancelled notification: ${e.message}")
        }
    }

    fun showBookingPendingNotification(context: Context, booking: Booking) {
        try {
            initNotificationChannel(context)
            if (!hasNotificationPermission(context)) return

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                booking.id.hashCode() + 2,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = "⏳ Booking Reserved (30-Min Hold)"
            val content = "Slot held on ${booking.courtName} (${booking.date} @ ${booking.startTime}). Upload payment proof within 30 mins to confirm."

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(booking.id.hashCode() + 2, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Error displaying pending notification: ${e.message}")
        }
    }

    fun formatDurationLabel(dur: Double): String {
        val hours = dur.toInt()
        val mins = ((dur - hours) * 60).toInt()
        return if (mins > 0) "${hours}h${mins}" else "${hours}h"
    }
}
