package com.slouka.app.ui.screens.account.timezone.model

import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimezoneViewStateTest {
    private val winter = Instant.parse("2026-01-15T12:00:00Z").toEpochMilliseconds()
    private val summer = Instant.parse("2026-07-15T12:00:00Z").toEpochMilliseconds()

    @Test
    fun restoresEachSortModeAndDefaultsToUtcForMissingOrUnknownKeys() {
        for (sort in TimezoneSort.entries) {
            assertEquals(sort, TimezoneSort.fromKey(sort.key))
        }
        assertEquals(TimezoneSort.UTC_OFFSET, TimezoneSort.fromKey(null))
        assertEquals(TimezoneSort.UTC_OFFSET, TimezoneSort.fromKey("unknown"))
    }

    @Test
    fun deviceComesFirstExactlyOnceAndOtherZonesRemainSorted() {
        val zones = TimezoneOption.available("Europe/Minsk", this.winter, TimezoneSort.NAME)
        assertEquals("Europe/Minsk", zones.first().id)
        assertEquals(zones.first(), zones.single { it.isDevice })
        assertEquals(zones.size, zones.distinctBy { it.id }.size)
        val rest = zones.drop(1).map { it.name }
        assertEquals(rest.sortedWith(String.CASE_INSENSITIVE_ORDER), rest)
    }

    @Test
    fun utcDeviceIsNotDuplicated() {
        val zones = TimezoneOption.available("UTC", this.winter, TimezoneSort.UTC_OFFSET)
        assertEquals(TimezoneOption("UTC", 0, isDevice = true), zones.first())
        assertEquals("UTC+00:00", zones.first().utcOffset)
        assertEquals(1, zones.count { it.id == "UTC" })
    }

    @Test
    fun offsetsIncludeSeasonalChangesAndFractionalHours() {
        val january = TimezoneOption.available("UTC", this.winter, TimezoneSort.UTC_OFFSET).associateBy { it.id }
        val july = TimezoneOption.available("UTC", this.summer, TimezoneSort.UTC_OFFSET).associateBy { it.id }
        assertEquals("UTC-05:00", january.getValue("America/New_York").utcOffset)
        assertEquals("UTC-04:00", july.getValue("America/New_York").utcOffset)
        assertEquals("UTC-03:30", january.getValue("America/St_Johns").utcOffset)
        assertEquals("UTC+05:45", january.getValue("Asia/Kathmandu").utcOffset)
    }

    @Test
    fun searchFiltersDeviceAndKeepsSelectionOutsideResults() {
        val zones = TimezoneOption.available("Europe/Minsk", this.winter, TimezoneSort.UTC_OFFSET)
        val state = TimezoneViewState(savedTimezone = "UTC", selection = "Europe/Minsk", timezones = zones)
        val search = state.copy(query = " new york ")
        assertEquals("America/New_York", search.visibleTimezones.single().id)
        assertEquals(search.visibleTimezones, state.copy(query = "New_York").visibleTimezones)
        assertTrue(state.copy(query = "+05:45").visibleTimezones.any { it.id == "Asia/Kathmandu" })
        assertEquals(zones.first(), search.selectedTimezone)
        assertEquals(zones, search.copy(query = "").visibleTimezones)
        assertTrue(search.canSave)
        assertFalse(search.copy(selection = "UTC").hasChanges)
        assertFalse(search.copy(isSaving = true).canSave)
    }

    @Test
    fun utcOrderUsesSignedMinutesThenNamesWithDeviceFirst() {
        val zones = TimezoneOption.available("Europe/Minsk", this.winter, TimezoneSort.UTC_OFFSET)
        assertEquals("Europe/Minsk", zones.first().id)
        val rest = zones.drop(1)
        assertTrue(rest.first().offsetMinutes < 0)
        assertTrue(rest.last().offsetMinutes > 0)
        assertTrue(rest.zipWithNext().all { (first, second) ->
            first.offsetMinutes < second.offsetMinutes || first.offsetMinutes == second.offsetMinutes &&
                first.name.compareTo(second.name, ignoreCase = true) <= 0
        })
    }

    @Test
    fun utcGroupsKeepTheDeviceSeparateAndPreserveZoneOrder() {
        val device = TimezoneOption("Europe/Minsk", 180, isDevice = true)
        val zones = listOf(
            device,
            TimezoneOption("America/St_Johns", -210),
            TimezoneOption("Africa/Nairobi", 180),
            TimezoneOption("Europe/Moscow", 180),
            TimezoneOption("Asia/Kathmandu", 345)
        )
        val state = TimezoneViewState(timezones = zones)
        val groups = state.timezoneGroups
        assertEquals(listOf(null, "UTC-03:30", "UTC+03:00", "UTC+05:45"), groups.keys.toList())
        assertEquals(listOf(device), groups[null])
        assertEquals(zones.subList(2, 4), groups["UTC+03:00"])
        assertEquals(zones, groups.values.flatten())

        assertEquals(groups, state.withSort(TimezoneSort.NAME).withSort(TimezoneSort.UTC_OFFSET).timezoneGroups)
    }

    @Test
    fun alphabeticalGroupsUseTheFirstLetterAndKeepTheDeviceSeparate() {
        val device = TimezoneOption("Europe/Minsk", 180, isDevice = true)
        val africa = TimezoneOption("Africa/Nairobi", 180)
        val asia = TimezoneOption("Asia/Kathmandu", 345)
        val europe = TimezoneOption("Europe/Moscow", 180)
        val state = TimezoneViewState(timezones = listOf(device, africa, europe, asia)).withSort(TimezoneSort.NAME)
        val groups = state.timezoneGroups

        assertEquals(listOf(null, "A", "E"), groups.keys.toList())
        assertEquals(listOf(device), groups[null])
        assertEquals(listOf(africa, asia), groups["A"])
        assertEquals(listOf(europe), groups["E"])
        assertEquals(mapOf("A" to listOf(asia)), state.copy(query = "kathmandu").timezoneGroups)
        assertEquals(mapOf(null to listOf(device)), state.copy(query = "minsk").timezoneGroups)
    }

    @Test
    fun searchOnlyShowsHeadersForMatchingNonDeviceZones() {
        val device = TimezoneOption("Europe/Minsk", 180, isDevice = true)
        val kathmandu = TimezoneOption("Asia/Kathmandu", 345)
        val state = TimezoneViewState(timezones = listOf(device, kathmandu))
        assertEquals(mapOf(null to listOf(device)), state.copy(query = "Minsk").timezoneGroups)
        assertEquals(mapOf("UTC+05:45" to listOf(kathmandu)), state.copy(query = "+05:45").timezoneGroups)
        assertTrue(state.copy(query = "missing").timezoneGroups.isEmpty())
    }

    @Test
    fun changingSortPreservesQueryAndSelectionAndDoesNotRequireSaving() {
        val zones = TimezoneOption.available("Europe/Minsk", this.winter, TimezoneSort.UTC_OFFSET)
        val state = TimezoneViewState(savedTimezone = "UTC", selection = "UTC", query = "Asia/", timezones = zones)
        val alphabetical = state.withSort(TimezoneSort.NAME)
        assertEquals("Asia/", alphabetical.query)
        assertEquals(state.selectedTimezone, alphabetical.selectedTimezone)
        assertFalse(alphabetical.canSave)
        val names = state.visibleTimezones.map { it.name }
        assertEquals(names.sortedWith(String.CASE_INSENSITIVE_ORDER), alphabetical.visibleTimezones.map { it.name })
        assertEquals(zones.first(), alphabetical.copy(query = "").visibleTimezones.first())
        assertEquals(state, alphabetical.withSort(TimezoneSort.UTC_OFFSET))
    }
}
