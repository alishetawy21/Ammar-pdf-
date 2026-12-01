package com.example.calendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.CalendarContract
import com.example.ai.ExtractedCalendarDraft
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object CalendarIntegrationHelper {

  fun parseEpochMillis(dateIso: String, timeHm: String): Long {
    val cal = Calendar.getInstance()
    val parsedDate =
      runCatching {
          SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(dateIso.trim())
        }
        .getOrNull()
    if (parsedDate != null) {
      cal.time = parsedDate
    }

    val parts = timeHm.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  fun buildInsertIntent(draft: ExtractedCalendarDraft): Intent {
    val beginMillis = parseEpochMillis(draft.dateIso, draft.startTime)
    val endMillis =
      parseEpochMillis(draft.dateIso, draft.endTime).let {
        if (it > beginMillis) it else beginMillis + 60 * 60 * 1000L
      }

    return Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, draft.title)
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
      putExtra(CalendarContract.Events.EVENT_LOCATION, draft.location)
      putExtra(CalendarContract.Events.DESCRIPTION, draft.description)
      putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
    }
  }

  /**
   * Direct CalendarContract insertion (requires WRITE_CALENDAR permission and explicit user confirmation).
   */
  fun insertDirectlyIntoCalendar(context: Context, draft: ExtractedCalendarDraft): Result<Long> =
    runCatching {
      val resolver = context.contentResolver
      val calendarId =
        queryPrimaryCalendarId(context) ?: error("No writable local/synced calendar found on device.")
      val beginMillis = parseEpochMillis(draft.dateIso, draft.startTime)
      val endMillis =
        parseEpochMillis(draft.dateIso, draft.endTime).let {
          if (it > beginMillis) it else beginMillis + 60 * 60 * 1000L
        }

      val eventValues =
        ContentValues().apply {
          put(CalendarContract.Events.DTSTART, beginMillis)
          put(CalendarContract.Events.DTEND, endMillis)
          put(CalendarContract.Events.TITLE, draft.title)
          put(CalendarContract.Events.DESCRIPTION, draft.description)
          put(CalendarContract.Events.EVENT_LOCATION, draft.location)
          put(CalendarContract.Events.CALENDAR_ID, calendarId)
          put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }
      val uri =
        resolver.insert(CalendarContract.Events.CONTENT_URI, eventValues)
          ?: error("Calendar provider rejected event insertion.")
      val eventId = uri.lastPathSegment?.toLongOrNull() ?: error("Invalid inserted event ID.")

      if (draft.reminderMinutes > 0) {
        val reminderValues =
          ContentValues().apply {
            put(CalendarContract.Reminders.MINUTES, draft.reminderMinutes)
            put(CalendarContract.Reminders.EVENT_ID, eventId)
            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
          }
        resolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
      }
      eventId
    }

  /**
   * Schedules a Play-compliant local reminder notification using AlarmManager.setAndAllowWhileIdle
   * when confirmed by the user and the reminder trigger is in the future.
   */
  fun scheduleLocalReminderNotification(context: Context, draft: ExtractedCalendarDraft): Boolean {
    if (draft.reminderMinutes <= 0) return false
    val beginMillis = parseEpochMillis(draft.dateIso, draft.startTime)
    val triggerAt = beginMillis - draft.reminderMinutes * 60_000L
    if (triggerAt <= System.currentTimeMillis()) return false

    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    val requestCode = "${draft.title}_${draft.dateIso}_${draft.startTime}".hashCode()
    val details =
      listOfNotNull(
          "${draft.dateIso} ${draft.startTime}",
          draft.location.takeIf { it.isNotBlank() },
        )
        .joinToString(" · ")
    val intent =
      Intent(context, CalendarReminderReceiver::class.java).apply {
        putExtra(CalendarReminderReceiver.EXTRA_TITLE, draft.title)
        putExtra(CalendarReminderReceiver.EXTRA_DETAILS, details)
        putExtra(CalendarReminderReceiver.EXTRA_NOTIF_ID, requestCode)
      }
    val pi =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    } else {
      am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }
    return true
  }

  private fun queryPrimaryCalendarId(context: Context): Long? {
    val projection =
      arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.IS_PRIMARY)
    context.contentResolver
      .query(
        CalendarContract.Calendars.CONTENT_URI,
        projection,
        "${CalendarContract.Calendars.VISIBLE} = 1",
        null,
        null,
      )
      ?.use { cursor ->
        var fallbackId: Long? = null
        while (cursor.moveToNext()) {
          val id = cursor.getLong(0)
          val isPrimary = cursor.getInt(1) == 1
          if (isPrimary) return id
          if (fallbackId == null) fallbackId = id
        }
        return fallbackId
      }
    return null
  }
}
