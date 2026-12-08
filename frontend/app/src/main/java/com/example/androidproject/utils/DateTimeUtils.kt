package com.example.androidproject.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone


/**
 * Dátum- és időkezelő segédfüggvények. A szerver UTC ISO formátumot használ (2026-12-08T09:00:00.000Z),
 * a felületen helyi időt jelenítünk meg.
 */
object DateTimeUtils {
    // Formázók: UTC ISO (szerverhez), dátum, megjelenített dátum, óra:perc.
    private val isoUtcFormatter =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormatter = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

    // A mai dátum yyyy-MM-dd alakban.
    fun todayDate(): String = dateFormatter.format(Date())
    // A pillanatnyi idő HH:mm alakban.
    fun currentTime(): String = timeFormatter.format(Date())

    // Dátum szép megjelenítése (pl. Tue, 8 Dec).
    fun formatDisplayDate(date: String): String {
        val parsed = runCatching { dateFormatter.parse(date) }.getOrNull() ?: return date
        return displayDateFormatter.format(parsed)
    }

    // Az ütemezés idősávja szövegként (pl. 09:00 - 09:30); ha nincs vége, az időtartamból számolja.
    fun formatScheduleTime(
        scheduleStart: String?,
        scheduleEnd: String?,
        durationMinutes: Int?
    ): String {
        val start = parseIso(scheduleStart) ?: return "Time not set"
        val end = parseIso(scheduleEnd) ?: durationMinutes?.let { minutes ->
            Calendar.getInstance().apply {
                time = start
                add(Calendar.MINUTE, minutes)
            }.time
        }
        val startText = timeFormatter.format(start)
        val endText = end?.let { timeFormatter.format(it) }
        return if (endText != null) "$startText - $endText" else startText
    }

    // ISO időből csak az óra:perc rész.
    fun formatTime(iso: String?): String {
        val parsed = parseIso(iso) ?: return ""
        return timeFormatter.format(parsed)
    }

    // A kiválasztott helyi dátumból és időből UTC ISO szöveget készít a szervernek.
    fun buildIsoDateTime(date: String, time: String): String {
        val localFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        val selected = localFormatter.parse("$date $time") ?: Date()
        return isoUtcFormatter.format(selected)
    }

    // Egy ISO időponthoz perceket ad (a befejezési idő kiszámításához).
    fun addMinutesToIso(iso: String, minutes: Int): String? {
        val start = parseIso(iso) ?: return null
        val end = Calendar.getInstance().apply {
            time = start
            add(Calendar.MINUTE, minutes)
        }.time
        return isoUtcFormatter.format(end)
    }

    // Többféle ISO formátumot is megpróbál értelmezni, mert a szerver nem mindig ugyanazt adja.
    private fun parseIso(value: String?): Date? {
        if (value.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
                }.parse(value)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }
}