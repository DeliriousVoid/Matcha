package com.deliriousvoid.openvkmatcha

import com.deliriousvoid.openvkmatcha.ui.util.formatCompactDate
import com.deliriousvoid.openvkmatcha.ui.util.formatDatePill
import com.deliriousvoid.openvkmatcha.ui.util.isSameDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class FormatUtilsTest {

    @Test
    fun testFormatCompactDate_today() {
        val now = Calendar.getInstance()
        val formatted = formatCompactDate(now.timeInMillis / 1000)
        val expectedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now.time)
        assertEquals(expectedTime, formatted)
    }

    @Test
    fun testFormatCompactDate_yesterday() {
        val yesterday = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val formatted = formatCompactDate(yesterday.timeInMillis / 1000)
        val expectedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(yesterday.time)
        assertEquals(expectedTime, formatted)
    }

    @Test
    fun testFormatCompactDate_otherDate() {
        val oct17 = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2023)
            set(Calendar.MONTH, Calendar.OCTOBER)
            set(Calendar.DAY_OF_MONTH, 17)
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 30)
        }
        val formatted = formatCompactDate(oct17.timeInMillis / 1000)
        assertEquals("17 окт", formatted)
    }

    @Test
    fun testFormatCompactDate_invalidTimestamp() {
        assertEquals("", formatCompactDate(0))
        assertEquals("", formatCompactDate(-100))
    }

    @Test
    fun testFormatDatePill_todayAndYesterday() {
        val now = Calendar.getInstance()
        assertEquals("Сегодня", formatDatePill(now.timeInMillis / 1000))

        val yesterday = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        assertEquals("Вчера", formatDatePill(yesterday.timeInMillis / 1000))
    }

    @Test
    fun testFormatDatePill_currentAndPastYears() {
        val nowYear = Calendar.getInstance().get(Calendar.YEAR)

        val currentYearDate = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.MAY)
            set(Calendar.DAY_OF_MONTH, 15)
        }
        // If today happens to be May 15 or May 16 (today/yesterday), set month to Oct 3 instead
        if (nowYear == currentYearDate.get(Calendar.YEAR) &&
            (Calendar.getInstance().get(Calendar.DAY_OF_YEAR) == currentYearDate.get(Calendar.DAY_OF_YEAR) ||
             Calendar.getInstance().get(Calendar.DAY_OF_YEAR) - 1 == currentYearDate.get(Calendar.DAY_OF_YEAR))) {
            currentYearDate.set(Calendar.MONTH, Calendar.OCTOBER)
            currentYearDate.set(Calendar.DAY_OF_MONTH, 3)
            assertEquals("3 октября", formatDatePill(currentYearDate.timeInMillis / 1000))
        } else {
            assertEquals("15 мая", formatDatePill(currentYearDate.timeInMillis / 1000))
        }

        val pastYearDate = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2025)
            set(Calendar.MONTH, Calendar.MAY)
            set(Calendar.DAY_OF_MONTH, 15)
        }
        if (nowYear != 2025) {
            assertEquals("15 мая 2025", formatDatePill(pastYearDate.timeInMillis / 1000))
        }
    }

    @Test
    fun testIsSameDay() {
        val cal1 = Calendar.getInstance().apply {
            set(2025, Calendar.MAY, 15, 10, 0, 0)
        }
        val cal2 = Calendar.getInstance().apply {
            set(2025, Calendar.MAY, 15, 23, 59, 59)
        }
        val cal3 = Calendar.getInstance().apply {
            set(2025, Calendar.MAY, 14, 23, 59, 59)
        }

        assertTrue(isSameDay(cal1.timeInMillis / 1000, cal2.timeInMillis / 1000))
        assertFalse(isSameDay(cal1.timeInMillis / 1000, cal3.timeInMillis / 1000))
    }

    @Test
    fun testFormatShortCount() {
        assertEquals("0", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(0))
        assertEquals("500", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(500))
        assertEquals("1K", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(1000))
        assertEquals("1.2K", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(1200))
        assertEquals("15K", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(15000))
        assertEquals("1M", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(1000000))
        assertEquals("2.5M", com.deliriousvoid.openvkmatcha.ui.util.formatShortCount(2500000))
    }
}
