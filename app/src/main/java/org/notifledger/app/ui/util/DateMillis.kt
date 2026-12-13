package org.notifledger.app.ui.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Material date pickers speak epoch millis at UTC midnight; the journal speaks [LocalDate]. */
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
