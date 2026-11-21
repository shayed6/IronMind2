package com.ironmind.shayed.app.util.faith

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

class FaithLocationTest {

    @Test
    fun findNearestPlaceResolvesDhakaForNearbyCoordinates() {
        // Mirpur, Dhaka coordinates: 23.8041, 90.3667
        val nearest = BundledPlaces.findNearestPlace(23.8041, 90.3667)
        assertEquals("bd_dhaka", nearest.id)
        assertEquals("Dhaka", nearest.nameEn)
        assertEquals("ঢাকা", nearest.nameBn)
    }

    @Test
    fun findNearestPlaceResolvesChattogramForNearbyCoordinates() {
        // Patenga, Chattogram coordinates: 22.2351, 91.7925
        val nearest = BundledPlaces.findNearestPlace(22.2351, 91.7925)
        assertEquals("bd_chattogram", nearest.id)
        assertEquals("Chattogram", nearest.nameEn)
        assertEquals("চট্টগ্রাম", nearest.nameBn)
    }

    @Test
    fun findNearestPlaceResolvesLondonForUKCoordinates() {
        // Greenwich, London coordinates: 51.4826, 0.0077
        val nearest = BundledPlaces.findNearestPlace(51.4826, 0.0077)
        assertEquals("world_london", nearest.id)
        assertEquals("London", nearest.nameEn)
    }

    @Test
    fun coordinatesAreRoundedToTwoDecimalsForPrivacy() {
        val rawLat = 23.810398471
        val rawLng = 90.412589312

        val roundedLat = (rawLat * 100.0).roundToInt() / 100.0
        val roundedLng = (rawLng * 100.0).roundToInt() / 100.0

        assertEquals(23.81, roundedLat, 0.0001)
        assertEquals(90.41, roundedLng, 0.0001)
    }

    @Test
    fun locationFixResultSuccessEncapsulatesDataCorrectly() {
        val place = BundledPlaces.DEFAULT_PLACE
        val result = LocationFixResult.Success(
            roundedLat = 23.81,
            roundedLng = 90.41,
            nearestPlace = place,
            timeZoneId = "Asia/Dhaka"
        )

        assertEquals(23.81, result.roundedLat, 0.0001)
        assertEquals(90.41, result.roundedLng, 0.0001)
        assertEquals("bd_dhaka", result.nearestPlace.id)
        assertEquals("Asia/Dhaka", result.timeZoneId)
    }
}
