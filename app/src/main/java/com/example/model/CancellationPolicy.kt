package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * =============================================================================
 * TIGER SPORTS PADEL CANCELLATION POLICY
 *
 * Rules:
 * 1. If the client cancels 24 hours or more before the scheduled booking date
 *    and time, the cancellation is free (no charge: 0).
 * 2. If the client cancels less than 24 hours before the scheduled booking date
 *    and time, charge the client 30% of the booking fee.
 * 3. Returns the amount to be charged to the client (either 0 or 30% of bookingFee).
 * =============================================================================
 */

const val TWENTY_FOUR_HOURS_MILLIS: Long = 24L * 60 * 60 * 1000 // 86,400,000 ms
const val CANCELLATION_FEE_RATE: Double = 0.30 // 30%

/**
 * Evaluates cancellation charge using Date timestamps.
 *
 * @param bookingDateTime Scheduled start Date and time of the booking
 * @param cancelRequestTime Date and time the cancellation is requested
 * @param bookingFee Total fee of the booking (Long in MWK)
 * @return Amount to be charged to the client (0 or 30% of bookingFee)
 */
fun cancelBooking(bookingDateTime: Date, cancelRequestTime: Date, bookingFee: Long): Long {
    val diffMillis = bookingDateTime.time - cancelRequestTime.time
    return if (diffMillis >= TWENTY_FOUR_HOURS_MILLIS) {
        0L
    } else {
        Math.round(bookingFee * CANCELLATION_FEE_RATE)
    }
}

/**
 * Overload for Double bookingFee
 */
fun cancelBooking(bookingDateTime: Date, cancelRequestTime: Date, bookingFee: Double): Double {
    val diffMillis = bookingDateTime.time - cancelRequestTime.time
    return if (diffMillis >= TWENTY_FOUR_HOURS_MILLIS) {
        0.0
    } else {
        bookingFee * CANCELLATION_FEE_RATE
    }
}

/**
 * Overload using raw epoch milliseconds
 */
fun cancelBooking(bookingDateTimeMillis: Long, cancelRequestTimeMillis: Long, bookingFee: Long): Long {
    val diffMillis = bookingDateTimeMillis - cancelRequestTimeMillis
    return if (diffMillis >= TWENTY_FOUR_HOURS_MILLIS) {
        0L
    } else {
        Math.round(bookingFee * CANCELLATION_FEE_RATE)
    }
}

/**
 * Overload for date and time strings.
 * Supports formats:
 * - "yyyy-MM-dd HH:mm"
 * - "yyyy-MM-dd'T'HH:mm:ss"
 * - "yyyy-MM-dd"
 */
fun cancelBooking(bookingDateTime: String, cancelRequestTime: String, bookingFee: Long): Long {
    val bookingDate = parseDateTimeString(bookingDateTime)
    val cancelDate = parseDateTimeString(cancelRequestTime)
    return cancelBooking(bookingDate, cancelDate, bookingFee)
}

/**
 * Overload taking date and start_time separately (e.g. "2026-10-02" and "17:00")
 */
fun cancelBooking(bookingDate: String, bookingStartTime: String, cancelRequestTime: Date, bookingFee: Long): Long {
    val bookingDateObj = parseDateTimeString("$bookingDate $bookingStartTime")
    return cancelBooking(bookingDateObj, cancelRequestTime, bookingFee)
}

private fun parseDateTimeString(dateTimeStr: String): Date {
    val patterns = arrayOf(
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm",
        "yyyy-MM-dd"
    )

    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US)
            sdf.isLenient = false
            return sdf.parse(dateTimeStr.trim()) ?: continue
        } catch (_: Exception) {
            // Try next format pattern
        }
    }

    // Fallback: try parsing timestamp as Long millis
    dateTimeStr.toLongOrNull()?.let {
        return Date(it)
    }

    throw IllegalArgumentException("Unable to parse date/time string: $dateTimeStr")
}
