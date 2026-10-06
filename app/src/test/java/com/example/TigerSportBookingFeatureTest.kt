package com.example

import com.example.model.*
import com.example.util.TigerSportNotificationManager
import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.*

class TigerSportBookingFeatureTest {

    @Test
    fun testDurationIntervalsAndLabels() {
        val durationOptions = listOf(1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0, 6.0)

        // Verify minimum booking duration is 1.0 hour (cannot book 30 minutes)
        assertTrue("Minimum duration must be >= 1.0 hour", durationOptions.minOrNull()!! >= 1.0)
        assertFalse("30 minutes (0.5 hr) must not be in allowed durations", durationOptions.contains(0.5))

        // Verify formatting
        assertEquals("1h", TigerSportNotificationManager.formatDurationLabel(1.0))
        assertEquals("1h30", TigerSportNotificationManager.formatDurationLabel(1.5))
        assertEquals("2h", TigerSportNotificationManager.formatDurationLabel(2.0))
        assertEquals("2h30", TigerSportNotificationManager.formatDurationLabel(2.5))
        assertEquals("3h", TigerSportNotificationManager.formatDurationLabel(3.0))
        assertEquals("3h30", TigerSportNotificationManager.formatDurationLabel(3.5))
    }

    @Test
    fun testPhoneCleaning() {
        val raw1 = "+265 99 123 4567"
        val clean1 = raw1.replace(" ", "").replace("-", "")
        assertEquals("+265991234567", clean1)

        val raw2 = "0991234567"
        val clean2 = if (raw2.startsWith("0")) "+265" + raw2.substring(1) else raw2
        assertEquals("+265991234567", clean2)
    }

    @Test
    fun testEndTimeCalculationFor30MinIntervals() {
        fun calculateEndTime(startTime: String, durationHours: Double): String {
            val parts = startTime.split(":").map { it.toInt() }
            val startMins = parts[0] * 60 + parts[1]
            val endMins = startMins + (durationHours * 60).toInt()
            val endH = endMins / 60
            val endM = endMins % 60
            return String.format(Locale.US, "%02d:%02d", endH, endM)
        }

        // 13:30 + 1.5 hours -> 15:00
        assertEquals("15:00", calculateEndTime("13:30", 1.5))

        // 10:00 + 1.0 hour -> 11:00
        assertEquals("11:00", calculateEndTime("10:00", 1.0))

        // 17:00 + 2.5 hours -> 19:30
        assertEquals("19:30", calculateEndTime("17:00", 2.5))
    }
}
