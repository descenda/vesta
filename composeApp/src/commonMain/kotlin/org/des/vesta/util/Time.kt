package org.des.vesta.util

import dev.whyoleg.cryptography.random.CryptographyRandom
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.des.vesta.platform.localizedShortMonthNames
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val ONE_DAY_MILLIS = 86_400_000L

private fun monthName(monthNumber: Int): String {
    val months = localizedShortMonthNames()
    return months[(monthNumber - 1).coerceIn(0, months.lastIndex)]
}

@OptIn(ExperimentalTime::class)
fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()

fun randomHexId(): String {
    val bytes = CryptographyRandom.Default.nextBytes(16)
    val hex = "0123456789abcdef"
    return buildString(bytes.size * 2) {
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            append(hex[value ushr 4])
            append(hex[value and 0x0F])
        }
    }
}

fun randomUuid(): String {
    val hex = randomHexId()
    return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
        "${hex.substring(16, 20)}-${hex.substring(20, 32)}"
}

@OptIn(ExperimentalTime::class)
fun formatStickerTime(): String {
    val dateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    return "${dateTime.hour.pad2()}:${dateTime.minute.pad2()}"
}

@OptIn(ExperimentalTime::class)
fun formatStickerDate(): String {
    val dateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    return "${monthName(dateTime.monthNumber)} " +
        dateTime.dayOfMonth.toString().padStart(2, '0')
}

/** Local calendar month (1..12) used to pick the automatic seasonal theme. */
@OptIn(ExperimentalTime::class)
fun currentMonthNumber(): Int =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).month.ordinal + 1

/**
 * Mirrors the original Android formatting: today's messages show "HH:mm",
 * older messages show "MMM dd, HH:mm".
 */
fun formatTime(timestamp: Long): String {
    val dateTime = Instant.fromEpochMilliseconds(timestamp)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val clock = "${dateTime.hour.pad2()}:${dateTime.minute.pad2()}"
    val isToday = currentTimeMillis() - timestamp < ONE_DAY_MILLIS
    return if (isToday) {
        clock
    } else {
        "${monthName(dateTime.monthNumber)} ${dateTime.dayOfMonth.toString().padStart(2, '0')}, $clock"
    }
}

/**
 * Mirrors the original chat-list formatting: today's messages show "HH:mm",
 * older messages show "MMM dd".
 */
fun formatTimeShort(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val dateTime = Instant.fromEpochMilliseconds(timestamp)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val isToday = currentTimeMillis() - timestamp < ONE_DAY_MILLIS
    return if (isToday) {
        "${dateTime.hour.pad2()}:${dateTime.minute.pad2()}"
    } else {
        "${monthName(dateTime.monthNumber)} ${dateTime.dayOfMonth.toString().padStart(2, '0')}"
    }
}

private fun Int.pad2(): String = if (this < 10) "0$this" else toString()
