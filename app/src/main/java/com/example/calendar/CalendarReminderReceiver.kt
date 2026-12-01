package com.example.calendar

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class CalendarReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "Smart PDF Study Event"
    val details = intent.getStringExtra(EXTRA_DETAILS).orEmpty()
    val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, title.hashCode())

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          "Calendar & Study Reminders",
          NotificationManager.IMPORTANCE_DEFAULT,
        )
      nm.createNotificationChannel(channel)
    }

    val openIntent =
      PendingIntent.getActivity(
        context,
        notifId,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(details.ifBlank { "Upcoming scheduled event" })
        .setAutoCancel(true)
        .setContentIntent(openIntent)
        .build()

    nm.notify(notifId, notification)
  }

  companion object {
    const val CHANNEL_ID = "smart_pdf_calendar_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_DETAILS = "extra_details"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
  }
}
