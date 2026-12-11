package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

object DateUtils {
    private fun dateFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun displayFormatter(): SimpleDateFormat =
        SimpleDateFormat("EEE, MMM d", Locale.US)

    private fun dayLetterFormatter(): SimpleDateFormat =
        SimpleDateFormat("EEEEE", Locale.US)

    private fun dayShortFormatter(): SimpleDateFormat =
        SimpleDateFormat("EEE", Locale.US)

    fun todayDateKey(): String = dateFormatter().format(Date())

    fun dateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateFormatter().format(cal.time)
    }

    fun lastNDaysKeys(days: Int): List<String> =
        (days - 1 downTo 0).map { dateKeyDaysAgo(it) }

    fun formattedTodayHeader(): String = displayFormatter().format(Date())

    fun dayShortLabel(dateKey: String): String {
        return try {
            val d = dateFormatter().parse(dateKey) ?: return dateKey.takeLast(2)
            dayShortFormatter().format(d)
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun dayInitialLabel(dateKey: String): String {
        return try {
            val d = dateFormatter().parse(dateKey) ?: return "?"
            dayLetterFormatter().format(d)
        } catch (_: Exception) {
            "?"
        }
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night grind"
        }
    }

    fun formatSecondsAsClock(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun computeDurationHours(bedHour: Int, bedMinute: Int, wakeHour: Int, wakeMinute: Int): Double {
        val bedTotal = bedHour * 60 + bedMinute
        val wakeTotal = wakeHour * 60 + wakeMinute
        val diffMins = if (wakeTotal >= bedTotal) {
            wakeTotal - bedTotal
        } else {
            (24 * 60 - bedTotal) + wakeTotal
        }
        return ((diffMins / 60.0) * 100.0).roundToInt() / 100.0
    }
}

object UnitConversions {
    fun kgToLbs(kg: Double): Double = ((kg * 2.20462) * 10.0).roundToInt() / 10.0
    fun lbsToKg(lbs: Double): Double = ((lbs / 2.20462) * 10.0).roundToInt() / 10.0
    fun kmToMiles(km: Double): Double = ((km * 0.621371) * 100.0).roundToInt() / 100.0
    fun cmToInches(cm: Double): Double = ((cm / 2.54) * 10.0).roundToInt() / 10.0
    fun cmToFeetInchesString(cm: Double): String {
        val totalInches = (cm / 2.54).roundToInt()
        val feet = totalInches / 12
        val inches = totalInches % 12
        return "${feet}ft ${inches}in"
    }

    fun formatWeight(kg: Double, isImperial: Boolean): String {
        return if (isImperial) {
            "${kgToLbs(kg)} lbs"
        } else {
            "${((kg * 10.0).roundToInt() / 10.0)} kg"
        }
    }

    fun formatDistance(km: Double, isImperial: Boolean): String {
        return if (isImperial) {
            "${kmToMiles(km)} mi"
        } else {
            "${((km * 100.0).roundToInt() / 100.0)} km"
        }
    }

    fun calculateBmi(weightKg: Double, heightCm: Double): Double {
        if (heightCm <= 0.0) return 0.0
        val meters = heightCm / 100.0
        val raw = weightKg / meters.pow(2.0)
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun bmiCategory(bmi: Double): String = when {
        bmi <= 0.0 -> "Not calculated"
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Healthy"
        bmi < 30.0 -> "Overweight"
        else -> "Obese"
    }
}
