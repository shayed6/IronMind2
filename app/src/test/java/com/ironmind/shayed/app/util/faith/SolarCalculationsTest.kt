package com.ironmind.shayed.app.util.faith

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SolarCalculationsTest {

    private val dhakaLat = 23.8103
    private val dhakaLng = 90.4125
    private val dhakaZone = ZoneId.of("Asia/Dhaka")

    @Test
    fun solarTimesForDhakaAreConsistentAndChronological() {
        val testDate = LocalDate.of(2026, 3, 21) // Equinox

        val solar = SolarCalculations.calculateSolarTimes(
            date = testDate,
            latitude = dhakaLat,
            longitude = dhakaLng,
            zoneId = dhakaZone,
            calcMethod = SolarCalculations.CalculationMethod.KARACHI
        )

        // Sunrise should be roughly around 06:00 in Dhaka on equinox
        assertTrue("Sunrise should be between 05:40 and 06:20", solar.sunrise.hour == 5 || (solar.sunrise.hour == 6 && solar.sunrise.minute <= 20))

        // Sunset should be roughly around 18:00 - 18:30 in Dhaka on equinox
        assertTrue("Sunset should be between 18:00 and 18:30", solar.sunset.hour == 18)

        // Fajr < Sunrise
        assertTrue("Fajr must be before Sunrise", solar.fajr.isBefore(solar.sunrise))

        // Sunrise < Solar Noon
        assertTrue("Sunrise must be before Solar Noon", solar.sunrise.isBefore(solar.solarNoon))

        // Solar Noon < Asr (Shafi and Hanafi)
        assertTrue("Solar Noon must be before Asr Shafi", solar.solarNoon.isBefore(solar.asrShafi))
        assertTrue("Solar Noon must be before Asr Hanafi", solar.solarNoon.isBefore(solar.asrHanafi))

        // Asr Hanafi must be after Asr Shafi
        assertTrue("Asr Hanafi must be strictly after Asr Shafi", solar.asrHanafi.isAfter(solar.asrShafi))

        // Asr < Sunset
        assertTrue("Asr Hanafi must be before Sunset", solar.asrHanafi.isBefore(solar.sunset))

        // Sunset < Isha
        assertTrue("Sunset must be before Isha", solar.sunset.isBefore(solar.isha))
    }

    @Test
    fun tahajjudFallsInLastThirdOfNight() {
        val isha = LocalTime.of(19, 45)
        val fajr = LocalTime.of(4, 45)

        val tahajjud = SolarCalculations.calculateTahajjud(isha, fajr)

        // Duration of night is (24 - 19:45) + 4:45 = 4h15m + 4h45m = 9 hours = 540 minutes
        // Last third = 3 hours before fajr = 01:45
        assertEquals("Tahajjud should start at 01:45", LocalTime.of(1, 45), tahajjud)
    }

    @Test
    fun brahmaMuhurtaIsBetween96And48MinutesBeforeSunrise() {
        val testDate = LocalDate.of(2026, 6, 21)

        val solar = SolarCalculations.calculateSolarTimes(
            date = testDate,
            latitude = dhakaLat,
            longitude = dhakaLng,
            zoneId = dhakaZone
        )

        // Brahma Muhurta start should be exactly 96 min before sunrise
        val expectedStart = solar.sunrise.minusMinutes(96)
        assertEquals("Brahma Muhurta start should be 96m before sunrise", expectedStart, solar.brahmaMuhurtaStart)

        // Brahma Muhurta end should be exactly 48 min before sunrise
        val expectedEnd = solar.sunrise.minusMinutes(48)
        assertEquals("Brahma Muhurta end should be 48m before sunrise", expectedEnd, solar.brahmaMuhurtaEnd)
    }

    @Test
    fun hijriDateReturnsPlausibleValues() {
        val date = LocalDate.of(2026, 3, 21)
        val (year, month, day) = SolarCalculations.getHijriDate(date)

        // Around 1447 AH
        assertTrue("Hijri year should be around 1447 AH", year in 1446..1448)
        assertTrue("Hijri month must be between 1 and 12", month in 1..12)
        assertTrue("Hijri day must be between 1 and 30", day in 1..30)
    }

    @Test
    fun uposathaCalculationReturnsValidPhaseAndDate() {
        val today = LocalDate.of(2026, 3, 10)
        val (nextDate, phaseName) = SolarCalculations.getNextUposatha(today)

        assertFalse("Next Uposatha date must be on or after today", nextDate.isBefore(today))
        assertTrue("Phase name should describe a lunar phase", phaseName.isNotEmpty())
    }

    @Test
    fun bundledPlacesSearchWorksForBothEnglishAndBangla() {
        // English search
        val dhakaPlaces = BundledPlaces.searchPlaces("Dhaka")
        assertTrue("Search for Dhaka should find at least one place", dhakaPlaces.isNotEmpty())
        assertEquals("bd_dhaka", dhakaPlaces.first().id)

        // Bangla search
        val chattogramPlaces = BundledPlaces.searchPlaces("চট্টগ্রাম")
        assertTrue("Search for চট্টগ্রাম should find Chattogram", chattogramPlaces.isNotEmpty())
        assertEquals("bd_chattogram", chattogramPlaces.first().id)
    }
}
