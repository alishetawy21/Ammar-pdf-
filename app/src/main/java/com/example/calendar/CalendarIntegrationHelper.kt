package com.example.calendar

import android.content.ContentValues
import android.content.Context
import android.content.Intent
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
