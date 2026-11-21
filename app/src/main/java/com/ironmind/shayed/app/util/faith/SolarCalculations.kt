package com.ironmind.shayed.app.util.faith

import java.time.*
import kotlin.math.*

/**
 * High-precision offline solar position & prayer times engine.
 * Implements the standard astronomical algorithms (NOAA Solar Calculations & Islamic Prayer Time standard formulas).
 */
object SolarCalculations {

    data class SolarTimes(
        val sunrise: LocalTime,
        val solarNoon: LocalTime,
        val sunset: LocalTime,
        val fajr: LocalTime,
        val isha: LocalTime,
        val asrHanafi: LocalTime,
        val asrShafi: LocalTime,
        val brahmaMuhurtaStart: LocalTime,
        val brahmaMuhurtaEnd: LocalTime
    )

    enum class CalculationMethod(val fajrAngle: Double, val ishaAngle: Double, val ishaIntervalMins: Int? = null) {
        KARACHI(18.0, 18.0),
        MWL(18.0, 17.0),
        MAKKAH(18.5, 0.0, ishaIntervalMins = 90),
        EGYPT(19.5, 17.5),
        ISNA(15.0, 15.0)
    }

    enum class AsrSchool {
        HANAFI, // shadow ratio 2 + shadow at noon
        SHAFI   // shadow ratio 1 + shadow at noon
    }

    /**
     * Compute solar times for given date and geographic coordinates.
     */
    fun calculateSolarTimes(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        calcMethod: CalculationMethod = CalculationMethod.KARACHI
    ): SolarTimes {
        val year = date.year
        val month = date.monthValue
        val day = date.dayOfMonth

        // 1. Julian Day
        val julianDay = getJulianDay(year, month, day)
        val julianCentury = (julianDay - 2451545.0) / 36525.0

        // 2. Solar coordinates
        val geomMeanLongSun = (280.46646 + julianCentury * (36000.76983 + julianCentury * 0.0003032)) % 360.0
        val geomMeanAnomSun = 357.52911 + julianCentury * (35999.05029 - 0.0001537 * julianCentury)
        val eccentEarthOrbit = 0.016708634 - julianCentury * (0.000042037 + 0.0000001267 * julianCentury)

        val sunEqOfCtr = sin(Math.toRadians(geomMeanAnomSun)) * (1.914602 - julianCentury * (0.004817 + 0.000014 * julianCentury)) +
                sin(Math.toRadians(2.0 * geomMeanAnomSun)) * (0.019993 - 0.000101 * julianCentury) +
                sin(Math.toRadians(3.0 * geomMeanAnomSun)) * 0.000289

        val sunTrueLong = geomMeanLongSun + sunEqOfCtr
        val sunAppLong = sunTrueLong - 0.00569 - 0.00478 * sin(Math.toRadians(125.04 - 1934.136 * julianCentury))

        val meanObliqEcliptic = 23.0 + (26.0 + ((21.448 - julianCentury * (46.815 + julianCentury * (0.00059 - julianCentury * 0.001813)))) / 60.0) / 60.0
        val obliqCorr = meanObliqEcliptic + 0.00256 * cos(Math.toRadians(125.04 - 1934.136 * julianCentury))

        // Sun declination (delta)
        val sunDeclinRad = asin(sin(Math.toRadians(obliqCorr)) * sin(Math.toRadians(sunAppLong)))
        val sunDeclinDeg = Math.toDegrees(sunDeclinRad)

        // Equation of Time (EOT in minutes)
        val varY = tan(Math.toRadians(obliqCorr) / 2.0).pow(2.0)
        val eqOfTime = 4.0 * Math.toDegrees(
            varY * sin(2.0 * Math.toRadians(geomMeanLongSun)) -
                    2.0 * eccentEarthOrbit * sin(Math.toRadians(geomMeanAnomSun)) +
                    4.0 * eccentEarthOrbit * varY * sin(Math.toRadians(geomMeanAnomSun)) * cos(2.0 * Math.toRadians(geomMeanLongSun)) -
                    0.5 * varY * varY * sin(4.0 * Math.toRadians(geomMeanLongSun)) -
                    1.25 * eccentEarthOrbit * eccentEarthOrbit * sin(2.0 * Math.toRadians(geomMeanAnomSun))
        )

        // Standard UTC offset for timezone at 12:00
        val testZdt = date.atTime(12, 0).atZone(zoneId)
        val timeZoneOffsetHours = testZdt.offset.totalSeconds / 3600.0

        // Solar noon in local hours
        val solarNoonHours = (720.0 - 4.0 * longitude - eqOfTime + timeZoneOffsetHours * 60.0) / 60.0
        val solarNoon = decimalHoursToLocalTime(solarNoonHours)

        // Standard sunrise/sunset zenith angle: 90.8333 degrees (accounting for atmospheric refraction and solar radius)
        val sunZenithDeg = 90.8333
        val haSunrise = hourAngle(latitude, sunDeclinDeg, sunZenithDeg)

        val sunriseHours = if (haSunrise != null) solarNoonHours - (haSunrise / 15.0) else solarNoonHours - 6.0
        val sunsetHours = if (haSunrise != null) solarNoonHours + (haSunrise / 15.0) else solarNoonHours + 6.0

        val sunrise = decimalHoursToLocalTime(sunriseHours)
        val sunset = decimalHoursToLocalTime(sunsetHours)

        // Fajr (Dawn)
        val haFajr = hourAngle(latitude, sunDeclinDeg, 90.0 + calcMethod.fajrAngle)
        val fajrHours = if (haFajr != null) solarNoonHours - (haFajr / 15.0) else sunriseHours - 1.5
        val fajr = decimalHoursToLocalTime(fajrHours)

        // Isha (Nightfall)
        val isha = if (calcMethod.ishaIntervalMins != null) {
            sunset.plusMinutes(calcMethod.ishaIntervalMins.toLong())
        } else {
            val haIsha = hourAngle(latitude, sunDeclinDeg, 90.0 + calcMethod.ishaAngle)
            val ishaHours = if (haIsha != null) solarNoonHours + (haIsha / 15.0) else sunsetHours + 1.5
            decimalHoursToLocalTime(ishaHours)
        }

        // Asr times (Shafi: shadow length = 1 + noon shadow; Hanafi: shadow length = 2 + noon shadow)
        val latRad = Math.toRadians(latitude)
        val noonShadow = abs(tan(latRad - sunDeclinRad))

        val asrShafiAltRad = atan(1.0 / (1.0 + noonShadow))
        val asrShafiZenithDeg = 90.0 - Math.toDegrees(asrShafiAltRad)
        val haAsrShafi = hourAngle(latitude, sunDeclinDeg, asrShafiZenithDeg)
        val asrShafiHours = if (haAsrShafi != null) solarNoonHours + (haAsrShafi / 15.0) else solarNoonHours + 3.0
        val asrShafi = decimalHoursToLocalTime(asrShafiHours)

        val asrHanafiAltRad = atan(1.0 / (2.0 + noonShadow))
        val asrHanafiZenithDeg = 90.0 - Math.toDegrees(asrHanafiAltRad)
        val haAsrHanafi = hourAngle(latitude, sunDeclinDeg, asrHanafiZenithDeg)
        val asrHanafiHours = if (haAsrHanafi != null) solarNoonHours + (haAsrHanafi / 15.0) else solarNoonHours + 4.0
        val asrHanafi = decimalHoursToLocalTime(asrHanafiHours)

        // Brahma Muhurta (Hindu): exactly 2 muhurtas before sunrise (1 muhurta = 48 minutes).
        // That is from 96 minutes before sunrise to 48 minutes before sunrise.
        val brahmaMuhurtaStart = sunrise.minusMinutes(96)
        val brahmaMuhurtaEnd = sunrise.minusMinutes(48)

        return SolarTimes(
            sunrise = sunrise,
            solarNoon = solarNoon,
            sunset = sunset,
            fajr = fajr,
            isha = isha,
            asrHanafi = asrHanafi,
            asrShafi = asrShafi,
            brahmaMuhurtaStart = brahmaMuhurtaStart,
            brahmaMuhurtaEnd = brahmaMuhurtaEnd
        )
    }

    /**
     * Compute hour angle for given zenith angle. Returns null if sun never reaches that angle.
     */
    private fun hourAngle(latitudeDeg: Double, declinationDeg: Double, zenithDeg: Double): Double? {
        val latRad = Math.toRadians(latitudeDeg)
        val decRad = Math.toRadians(declinationDeg)
        val zenRad = Math.toRadians(zenithDeg)

        val cosHa = (cos(zenRad) - sin(latRad) * sin(decRad)) / (cos(latRad) * cos(decRad))
        if (cosHa < -1.0 || cosHa > 1.0) return null
        return Math.toDegrees(acos(cosHa))
    }

    private fun getJulianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun decimalHoursToLocalTime(hours: Double): LocalTime {
        var h = hours % 24.0
        if (h < 0) h += 24.0
        val hour = h.toInt().coerceIn(0, 23)
        val remainderMins = (h - hour) * 60.0
        val min = remainderMins.toInt().coerceIn(0, 59)
        val remainderSecs = (remainderMins - min) * 60.0
        val sec = remainderSecs.roundToInt().coerceIn(0, 59)
        return LocalTime.of(hour, min, sec)
    }

    /**
     * Calculate Tahajjud start:
     * Tahajjud begins at the start of the last third of the night (between Maghrib/Isha of previous evening and Fajr of morning).
     */
    fun calculateTahajjud(previousIsha: LocalTime, todayFajr: LocalTime): LocalTime {
        val ishaSecs = previousIsha.toSecondOfDay()
        val fajrSecs = todayFajr.toSecondOfDay()

        // Night length from Isha to Fajr
        val nightDurationSecs = if (fajrSecs >= ishaSecs) {
            fajrSecs - ishaSecs
        } else {
            (86400 - ishaSecs) + fajrSecs
        }

        val lastThirdStartSecs = (fajrSecs - (nightDurationSecs / 3.0)).let {
            if (it < 0) it + 86400 else it
        }.toInt() % 86400

        return LocalTime.ofSecondOfDay(lastThirdStartSecs.toLong())
    }

    /**
     * Approximate Hijri Date calculation offline based on Kuwaiti/Umm al-Qura astronomical algorithm.
     */
    fun getHijriDate(date: LocalDate): Triple<Int, Int, Int> { // year, month (1-12), day (1-30)
        val jd = getJulianDay(date.year, date.monthValue, date.dayOfMonth) + 0.5
        val l = (jd - 1948440 + 10632).toLong()
        val n = ((l - 1) / 10631).toLong()
        val l1 = l - 10631 * n + 354
        val j = (((10985 - l1) / 5316).toLong()) * (((50 * l1) / 17719).toLong()) +
                ((l1 / 5670).toLong()) * (((43 * l1) / 15238).toLong())
        val l2 = l1 - (((30 - j) / 15).toLong()) * (((17719 * j) / 50).toLong()) -
                ((j / 16).toLong()) * (((15238 * j) / 43).toLong()) + 29
        val m = ((24 * l2) / 709).toInt()
        val d = (l2 - ((709 * m) / 24)).toInt()
        val y = (30 * n + j - 30).toInt()
        return Triple(y, m, d)
    }

    /**
     * Lunar Phase Calculation (0.0 to 1.0, where 0/1 = New Moon, 0.25 = First Quarter, 0.5 = Full Moon, 0.75 = Third Quarter).
     */
    fun getMoonPhase(date: LocalDate): Double {
        val jd = getJulianDay(date.year, date.monthValue, date.dayOfMonth)
        val daysSinceNew = jd - 2451549.5
        val newMoons = daysSinceNew / 29.53058770576
        val phase = newMoons - floor(newMoons)
        return phase
    }

    /**
     * Finds the next Uposatha day (New Moon, Full Moon, or Quarter Moon) on or after date.
     */
    fun getNextUposatha(date: LocalDate): Pair<LocalDate, String> {
        var current = date
        for (i in 0..35) {
            val p = getMoonPhase(current)
            // Near Full Moon (0.47..0.53)
            if (p in 0.47..0.53) {
                return Pair(current, "Full Moon (Purnima)")
            }
            // Near New Moon (0.97..1.0 or 0.0..0.03)
            if (p in 0.97..1.0 || p in 0.0..0.03) {
                return Pair(current, "New Moon (Amavasya)")
            }
            // First Quarter (0.22..0.28)
            if (p in 0.22..0.28) {
                return Pair(current, "First Quarter Moon")
            }
            // Third Quarter (0.72..0.78)
            if (p in 0.72..0.78) {
                return Pair(current, "Last Quarter Moon")
            }
            current = current.plusDays(1)
        }
        return Pair(date, "Uposatha Day")
    }
}
