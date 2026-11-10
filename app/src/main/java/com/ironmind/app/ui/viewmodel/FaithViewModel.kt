package com.ironmind.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.app.R
import com.ironmind.app.data.local.dao.FaithDao
import com.ironmind.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.app.data.local.entity.CustomFaithItemEntity
import com.ironmind.app.data.local.entity.FaithLogEntity
import com.ironmind.app.util.faith.BundledPlaces
import com.ironmind.app.util.faith.FaithLocationHelper
import com.ironmind.app.util.faith.FaithReminderWorker
import com.ironmind.app.util.faith.GeoPlace
import com.ironmind.app.util.faith.LocationFixResult
import com.ironmind.app.util.faith.SolarCalculations
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class FaithUiState(
    val selectedReligion: ReligionType = ReligionType.NONE,
    val placeName: String = "Dhaka, Bangladesh",
    val latitude: Double = 23.8103,
    val longitude: Double = 90.4125,
    val timeZoneId: String = "Asia/Dhaka",
    val calcMethod: String = "KARACHI",
    val asrSchool: String = "HANAFI",
    val showNamesOnLock: Boolean = false,
    val sundayServiceTime: String = "10:00",
    val hijriDateString: String = "",
    val items: List<ScheduleItem> = emptyList(),
    val nextItem: ScheduleItem? = null,
    val nextItemCountdownText: String = "",
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0,
    val todayProgressPercent: Float = 0f,
    val sevenDayConsistencyPercent: Int = 0,
    val customItems: List<CustomFaithItemEntity> = emptyList(),
    val uposathaSubtitle: String? = null,
    val sunsetTimeText: String = "",
    val neverUseGps: Boolean = false,
    val isGpsDetected: Boolean = false,
    val isLocating: Boolean = false,
    val locationMessage: String? = null,
    val isPotentialTravelDetected: Boolean = false
)

@HiltViewModel
class FaithViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val faithDao: FaithDao,
    private val userPreferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(FaithUiState())
    val uiState: StateFlow<FaithUiState> = _uiState.asStateFlow()

    private val today = LocalDate.now()

    init {
        observeFaithData()
    }

    private fun observeFaithData() {
        viewModelScope.launch {
            combine(
                userPreferencesDataStore.faithReligion,
                userPreferencesDataStore.faithPlaceName,
                userPreferencesDataStore.faithPlaceLat,
                userPreferencesDataStore.faithPlaceLng,
                userPreferencesDataStore.faithPlaceZone
            ) { religion, placeName, lat, lng, zone ->
                FaithConfig1(religion, placeName, lat, lng, zone)
            }.combine(
                combine(
                    userPreferencesDataStore.faithCalcMethod,
                    userPreferencesDataStore.faithAsrSchool,
                    userPreferencesDataStore.faithShowNamesOnLock,
                    userPreferencesDataStore.faithReminders,
                    userPreferencesDataStore.faithSundayServiceTime
                ) { calc, asr, showNames, reminders, sundayTime ->
                    FaithConfig2(calc, asr, showNames, reminders, sundayTime)
                }
            ) { config1, config2 ->
                Pair(config1, config2)
            }.combine(
                combine(
                    userPreferencesDataStore.faithNeverUseGps,
                    userPreferencesDataStore.faithIsGpsDetected
                ) { neverUse, isGps ->
                    Pair(neverUse, isGps)
                }
            ) { (config1, config2), gpsFlags ->
                Triple(config1, config2, gpsFlags)
            }.combine(
                faithDao.getLogsForDate(today)
            ) { triple, todayLogs ->
                Pair(triple, todayLogs)
            }.combine(
                faithDao.getLogsForDateRange(today.minusDays(6), today)
            ) { (triple, todayLogs), pastLogs ->
                val (config1, config2, gpsFlags) = triple
                calculateState(config1, config2, gpsFlags.first, gpsFlags.second, todayLogs, pastLogs)
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun calculateState(
        config1: FaithConfig1,
        config2: FaithConfig2,
        neverUseGps: Boolean,
        isGpsDetected: Boolean,
        todayLogs: List<FaithLogEntity>,
        pastLogs: List<FaithLogEntity>
    ): FaithUiState {
        val religionStr = config1.religion
        val religion = when (religionStr) {
            "MUSLIM" -> ReligionType.MUSLIM
            "HINDU" -> ReligionType.HINDU
            "CHRISTIAN" -> ReligionType.CHRISTIAN
            "BUDDHIST" -> ReligionType.BUDDHIST
            "OTHER" -> ReligionType.OTHER
            else -> ReligionType.NONE
        }

        val zoneId = try {
            ZoneId.of(config1.zone)
        } catch (e: Exception) {
            ZoneId.of("Asia/Dhaka")
        }

        val calcMethod = when (config2.calcMethod) {
            "MWL" -> SolarCalculations.CalculationMethod.MWL
            "MAKKAH" -> SolarCalculations.CalculationMethod.MAKKAH
            "EGYPT" -> SolarCalculations.CalculationMethod.EGYPT
            "ISNA" -> SolarCalculations.CalculationMethod.ISNA
            else -> SolarCalculations.CalculationMethod.KARACHI
        }

        val solar = SolarCalculations.calculateSolarTimes(
            date = today,
            latitude = config1.lat,
            longitude = config1.lng,
            zoneId = zoneId,
            calcMethod = calcMethod
        )

        val asrTime = if (config2.asrSchool == "SHAFI") solar.asrShafi else solar.asrHanafi

        // Hijri date
        val (hYear, hMonth, hDay) = SolarCalculations.getHijriDate(today)
        val hijriMonths = listOf(
            "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
            "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
        )
        val hMonthName = hijriMonths.getOrElse(hMonth - 1) { "Hijri" }
        val hijriString = "$hDay $hMonthName $hYear AH"

        // Build items based on religion
        val todayDoneSet = todayLogs.map { it.itemId }.toSet()
        val reminderSet = config2.reminders

        val items = mutableListOf<ScheduleItem>()

        when (religion) {
            ReligionType.MUSLIM -> {
                val tahajjud = SolarCalculations.calculateTahajjud(solar.isha, solar.fajr)
                items.add(ScheduleItem("tahajjud", R.string.prayer_tahajjud, "Tahajjud", "তাহাজ্জুদ", tahajjud, reminderSet.contains("tahajjud"), todayDoneSet.contains("tahajjud"), subtitle = "Last 3rd of night"))
                items.add(ScheduleItem("fajr", R.string.prayer_fajr, "Fajr", "ফজর", solar.fajr, reminderSet.contains("fajr"), todayDoneSet.contains("fajr")))
                items.add(ScheduleItem("sunrise", R.string.prayer_sunrise, "Sunrise", "সূর্যোদয়", solar.sunrise, reminderSet.contains("sunrise"), todayDoneSet.contains("sunrise"), subtitle = "End of Fajr"))
                items.add(ScheduleItem("dhuhr", R.string.prayer_dhuhr, "Dhuhr", "যোহর", solar.solarNoon, reminderSet.contains("dhuhr"), todayDoneSet.contains("dhuhr")))
                items.add(ScheduleItem("asr", R.string.prayer_asr, "Asr", "আসর", asrTime, reminderSet.contains("asr"), todayDoneSet.contains("asr")))
                items.add(ScheduleItem("maghrib", R.string.prayer_maghrib, "Maghrib", "মাগরিব", solar.sunset, reminderSet.contains("maghrib"), todayDoneSet.contains("maghrib"), subtitle = "Sunset"))
                items.add(ScheduleItem("isha", R.string.prayer_isha, "Isha", "ইশা", solar.isha, reminderSet.contains("isha"), todayDoneSet.contains("isha")))
            }
            ReligionType.HINDU -> {
                items.add(ScheduleItem("brahma_muhurta", R.string.practice_brahma_muhurta, "Brahma Muhurta", "ব্রাহ্ম মুহূর্ত", solar.brahmaMuhurtaStart, reminderSet.contains("brahma_muhurta"), todayDoneSet.contains("brahma_muhurta"), subtitle = "Ends ${solar.brahmaMuhurtaEnd}"))
                items.add(ScheduleItem("pratah_sandhya", R.string.practice_pratah_sandhya, "Pratah Sandhya", "প্রাতঃসন্ধ্যা", solar.sunrise, reminderSet.contains("pratah_sandhya"), todayDoneSet.contains("pratah_sandhya"), subtitle = "Sunrise devotion"))
                items.add(ScheduleItem("madhyahna_sandhya", R.string.practice_madhyahna_sandhya, "Madhyahna Sandhya", "মধ্যাহ্ন সন্ধ্যা", solar.solarNoon, reminderSet.contains("madhyahna_sandhya"), todayDoneSet.contains("madhyahna_sandhya"), subtitle = "Solar noon"))
                items.add(ScheduleItem("sayam_sandhya", R.string.practice_sayam_sandhya, "Sayam Sandhya", "সায়ংসন্ধ্যা", solar.sunset, reminderSet.contains("sayam_sandhya"), todayDoneSet.contains("sayam_sandhya"), subtitle = "Sunset devotion"))
            }
            ReligionType.CHRISTIAN -> {
                val sundayParsed = try {
                    LocalTime.parse(config2.sundayServiceTime)
                } catch (e: Exception) {
                    LocalTime.of(10, 0)
                }
                items.add(ScheduleItem("morning_prayer", R.string.practice_morning_prayer, "Morning Prayer", "প্রভাতী প্রার্থনা", solar.sunrise, reminderSet.contains("morning_prayer"), todayDoneSet.contains("morning_prayer")))
                items.add(ScheduleItem("terce", R.string.practice_terce, "Terce (09:00)", "টার্স (সকাল ৯:০০)", LocalTime.of(9, 0), reminderSet.contains("terce"), todayDoneSet.contains("terce")))
                items.add(ScheduleItem("sext", R.string.practice_sext, "Sext (12:00)", "সেক্সট (দুপুর ১২:০০)", LocalTime.of(12, 0), reminderSet.contains("sext"), todayDoneSet.contains("sext")))
                items.add(ScheduleItem("none", R.string.practice_none, "None (15:00)", "নান (বিকাল ৩:০০)", LocalTime.of(15, 0), reminderSet.contains("none"), todayDoneSet.contains("none")))
                items.add(ScheduleItem("evening_prayer", R.string.practice_evening_prayer, "Evening Prayer", "সন্ধ্যা প্রার্থনা", solar.sunset, reminderSet.contains("evening_prayer"), todayDoneSet.contains("evening_prayer")))
                items.add(ScheduleItem("compline", R.string.practice_compline, "Compline (21:00)", "কম্পলাইন (রাত ৯:০০)", LocalTime.of(21, 0), reminderSet.contains("compline"), todayDoneSet.contains("compline")))
                items.add(ScheduleItem("sunday_service", R.string.practice_sunday_service, "Sunday Service", "রবিবার উপাসনা", sundayParsed, reminderSet.contains("sunday_service"), todayDoneSet.contains("sunday_service"), subtitle = "Weekly worship"))
            }
            ReligionType.BUDDHIST -> {
                items.add(ScheduleItem("buddhist_morning", R.string.practice_buddhist_morning, "Morning Chanting", "প্রভাতী বন্দনা", solar.sunrise, reminderSet.contains("buddhist_morning"), todayDoneSet.contains("buddhist_morning")))
                items.add(ScheduleItem("buddhist_midday", R.string.practice_buddhist_midday, "Midday Meditation", "মধ্যাহ্ন ভাবনা", solar.solarNoon, reminderSet.contains("buddhist_midday"), todayDoneSet.contains("buddhist_midday")))
                items.add(ScheduleItem("buddhist_evening", R.string.practice_buddhist_evening, "Evening Chanting", "সান্ধ্য বন্দনা", solar.sunset, reminderSet.contains("buddhist_evening"), todayDoneSet.contains("buddhist_evening")))
            }
            ReligionType.OTHER, ReligionType.NONE -> {
                items.add(ScheduleItem("custom_morning", R.string.practice_morning_prayer, "Morning Reflection", "প্রভাতী অনুধ্যান", solar.sunrise, reminderSet.contains("custom_morning"), todayDoneSet.contains("custom_morning")))
                items.add(ScheduleItem("custom_midday", R.string.practice_sext, "Midday Pause", "মধ্যাহ্ন বিরতি", solar.solarNoon, reminderSet.contains("custom_midday"), todayDoneSet.contains("custom_midday")))
                items.add(ScheduleItem("custom_evening", R.string.practice_evening_prayer, "Evening Gratitude", "সান্ধ্য কৃতজ্ঞতা", solar.sunset, reminderSet.contains("custom_evening"), todayDoneSet.contains("custom_evening")))
            }
        }

        // Highlight Next Item
        val now = LocalTime.now(zoneId)
        val sortedUpcoming = items.filter { it.time.isAfter(now) }.sortedBy { it.time }
        val next = sortedUpcoming.firstOrNull() ?: items.minByOrNull { it.time }

        val markedItems = items.map {
            if (it.id == next?.id) it.copy(isNext = true) else it
        }

        val countdownText = if (next != null) {
            val diffMins = ChronoUnit.MINUTES.between(now, next.time).let { if (it < 0) it + 1440 else it }
            val h = diffMins / 60
            val m = diffMins % 60
            if (h > 0) "${h}h ${m}m" else "${m}m"
        } else ""

        // Progress calculations
        val totalCount = items.size
        val completedCount = items.count { it.isDone }
        val progressPercent = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

        // 7-day consistency
        val pastDaysCount = 7
        val expectedWeeklyTotal = (totalCount * pastDaysCount).coerceAtLeast(1)
        val actualWeeklyCompleted = pastLogs.size
        val consistencyPercent = ((actualWeeklyCompleted.toFloat() / expectedWeeklyTotal) * 100).toInt().coerceIn(0, 100)

        // Uposatha info for Buddhist
        val uposathaPair = SolarCalculations.getNextUposatha(today)
        val uposathaSubtitle = "Next: ${uposathaPair.second} on ${uposathaPair.first.monthValue}/${uposathaPair.first.dayOfMonth}"

        // Travel detection: if device system timezone != saved place timezone and GPS is allowed
        val deviceZone = try { ZoneId.systemDefault().id } catch (e: Exception) { "Asia/Dhaka" }
        val potentialTravel = !neverUseGps && deviceZone != config1.zone

        return FaithUiState(
            selectedReligion = religion,
            placeName = config1.placeName,
            latitude = config1.lat,
            longitude = config1.lng,
            timeZoneId = config1.zone,
            calcMethod = config2.calcMethod,
            asrSchool = config2.asrSchool,
            showNamesOnLock = config2.showNamesOnLock,
            sundayServiceTime = config2.sundayServiceTime,
            hijriDateString = hijriString,
            items = markedItems,
            nextItem = next,
            nextItemCountdownText = countdownText,
            todayCompletedCount = completedCount,
            todayTotalCount = totalCount,
            todayProgressPercent = progressPercent,
            sevenDayConsistencyPercent = consistencyPercent,
            uposathaSubtitle = uposathaSubtitle,
            sunsetTimeText = solar.sunset.toString().take(5),
            neverUseGps = neverUseGps,
            isGpsDetected = isGpsDetected,
            isLocating = _uiState.value.isLocating,
            locationMessage = _uiState.value.locationMessage,
            isPotentialTravelDetected = potentialTravel
        )
    }

    fun chooseReligion(religion: ReligionType) {
        viewModelScope.launch {
            userPreferencesDataStore.setFaithReligion(religion.name)
        }
    }

    fun setLocation(place: GeoPlace) {
        viewModelScope.launch {
            userPreferencesDataStore.setFaithPlace(
                name = "${place.nameEn}, ${place.countryEn}",
                lat = place.latitude,
                lng = place.longitude,
                zoneId = place.timeZoneId,
                isGpsDetected = false
            )
            rescheduleActiveReminders()
        }
    }

    fun setManualCoordinates(lat: Double, lng: Double) {
        viewModelScope.launch {
            val roundedLat = (lat * 100.0).let { Math.round(it) / 100.0 }
            val roundedLng = (lng * 100.0).let { Math.round(it) / 100.0 }
            userPreferencesDataStore.setFaithPlace(
                name = "Custom (${String.format("%.2f", roundedLat)}, ${String.format("%.2f", roundedLng)})",
                lat = roundedLat,
                lng = roundedLng,
                zoneId = ZoneId.systemDefault().id,
                isGpsDetected = false
            )
            rescheduleActiveReminders()
        }
    }

    /**
     * Executes ONE approximate location fix via FusedLocationProviderClient.
     * Balanced power accuracy, foreground only, rounded to 2 decimals, zero Geocoder.
     */
    fun fetchCurrentLocation() {
        if (_uiState.value.neverUseGps) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true, locationMessage = null) }

            when (val result = FaithLocationHelper.getOneTimeApproximateFix(context)) {
                is LocationFixResult.Success -> {
                    val placeName = context.getString(
                        R.string.faith_place_auto_detected_format,
                        result.nearestPlace.nameEn
                    )

                    userPreferencesDataStore.setFaithPlace(
                        name = placeName,
                        lat = result.roundedLat,
                        lng = result.roundedLng,
                        zoneId = result.timeZoneId,
                        isGpsDetected = true
                    )

                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            isPotentialTravelDetected = false,
                            locationMessage = context.getString(R.string.faith_location_updated, placeName)
                        )
                    }

                    rescheduleActiveReminders()
                }
                is LocationFixResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            locationMessage = context.getString(R.string.faith_location_permission_denied)
                        )
                    }
                }
                is LocationFixResult.LocationDisabled -> {
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            locationMessage = context.getString(R.string.faith_location_disabled)
                        )
                    }
                }
                is LocationFixResult.TimeoutOrNoSignal -> {
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            locationMessage = context.getString(R.string.faith_location_timeout)
                        )
                    }
                }
                is LocationFixResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            locationMessage = result.message
                        )
                    }
                }
            }
        }
    }

    private fun rescheduleActiveReminders() {
        viewModelScope.launch {
            val currentReminders = _uiState.value.items.filter { it.isReminderEnabled }
            currentReminders.forEach { item ->
                FaithReminderWorker.scheduleReminder(
                    context = context,
                    itemId = item.id,
                    itemName = item.nameEnFallback,
                    targetTime = item.time
                )
            }
        }
    }

    fun setNeverUseGps(neverUse: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setFaithNeverUseGps(neverUse)
            if (neverUse) {
                _uiState.update { it.copy(isPotentialTravelDetected = false) }
            }
        }
    }

    fun dismissTravelSuggestion() {
        _uiState.update { it.copy(isPotentialTravelDetected = false) }
    }

    fun clearLocationMessage() {
        _uiState.update { it.copy(locationMessage = null) }
    }

    fun toggleItemDone(item: ScheduleItem) {
        viewModelScope.launch {
            if (item.isDone) {
                faithDao.deleteLog(today, item.id)
            } else {
                faithDao.insertLog(FaithLogEntity(date = today, itemId = item.id))
            }
        }
    }

    fun toggleReminder(item: ScheduleItem) {
        viewModelScope.launch {
            val newEnabled = !item.isReminderEnabled
            userPreferencesDataStore.toggleFaithReminder(item.id, newEnabled)
            if (newEnabled) {
                FaithReminderWorker.scheduleReminder(
                    context = context,
                    itemId = item.id,
                    itemName = item.nameEnFallback,
                    targetTime = item.time
                )
            } else {
                FaithReminderWorker.cancelReminder(context, item.id)
            }
        }
    }

    fun setCalculationMethod(method: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setFaithCalcMethod(method)
            rescheduleActiveReminders()
        }
    }

    fun setAsrSchool(school: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setFaithAsrSchool(school)
            rescheduleActiveReminders()
        }
    }

    fun setShowNamesOnLock(show: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setFaithShowNamesOnLock(show)
        }
    }
}

private data class FaithConfig1(
    val religion: String?,
    val placeName: String,
    val lat: Double,
    val lng: Double,
    val zone: String
)

private data class FaithConfig2(
    val calcMethod: String,
    val asrSchool: String,
    val showNamesOnLock: Boolean,
    val reminders: Set<String>,
    val sundayServiceTime: String
)
