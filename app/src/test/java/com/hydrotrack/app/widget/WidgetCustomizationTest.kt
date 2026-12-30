package com.hydrotrack.app.widget

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.hydrotrack.app.data.datastore.UserPreferencesDataStore
import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.model.DrinkPreset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WidgetCustomizationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun preset(
        id: Long,
        name: String,
        icon: String = "water_glass",
        category: BeverageCategory = BeverageCategory.AGUA,
        volumeMl: Int = 250
    ): DrinkPreset {
        val component = DrinkComponent(category = category, volumeMl = volumeMl)
        return DrinkPreset(
            id = id,
            name = name,
            iconName = icon,
            components = listOf(component),
            totalVolumeMl = volumeMl,
            effectiveHydrationMl = (volumeMl * component.effectiveBhi).toInt()
        )
    }

    @Test
    fun `encode and decode preserve exact order of 4 slot IDs including nulls`() {
        val original = listOf(4L, null, 2L, 9L)
        val encoded = WidgetPresetMapper.encodeSlotIds(original)
        assertEquals("4,,2,9", encoded)

        val decoded = WidgetPresetMapper.decodeSlotIds(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `encode returns empty string when all slots are null or invalid`() {
        assertEquals("", WidgetPresetMapper.encodeSlotIds(emptyList()))
        assertEquals("", WidgetPresetMapper.encodeSlotIds(listOf(null, null, 0L, -5L)))
    }

    @Test
    fun `decode safely ignores blank and malformed tokens`() {
        assertTrue(WidgetPresetMapper.decodeSlotIds(null).isEmpty())
        assertTrue(WidgetPresetMapper.decodeSlotIds("   ").isEmpty())
        assertEquals(
            listOf(3L, null, null, 7L),
            WidgetPresetMapper.decodeSlotIds("3, abc, -1, 7, 99")
        )
    }

    @Test
    fun `resolveSlotPresets keeps custom order and fills deleted or null slots automatically`() {
        val presets = listOf(
            preset(1L, "Vaso", category = BeverageCategory.AGUA, volumeMl = 200),
            preset(2L, "Botella", category = BeverageCategory.AGUA, volumeMl = 500),
            preset(3L, "Café", category = BeverageCategory.CAFE, volumeMl = 100),
            preset(4L, "Batido", category = BeverageCategory.LECHE_BATIDO, volumeMl = 400),
            preset(5L, "Té verde", category = BeverageCategory.TE_INFUSION, volumeMl = 250)
        )

        // Custom order without missing IDs
        val customResolved = WidgetPresetMapper.resolveSlotPresets(
            availablePresets = presets,
            configuredPresetIds = listOf(4L, 2L, 5L, 1L)
        )
        assertEquals(listOf(4L, 2L, 5L, 1L), customResolved.map { it.id })

        // Slot 1 points to deleted ID (99L), slot 3 is null -> filled with first unused presets (1L, 3L)
        val withDeletedAndNull = WidgetPresetMapper.resolveSlotPresets(
            availablePresets = presets,
            configuredPresetIds = listOf(4L, 99L, 2L, null)
        )
        assertEquals(listOf(4L, 1L, 2L, 3L), withDeletedAndNull.map { it.id })
    }

    @Test
    fun `mapToSlots handles all-deleted config and fewer than 4 presets gracefully`() {
        val presets = listOf(
            preset(10L, "Agua", volumeMl = 250),
            preset(20L, "Isotónica", category = BeverageCategory.ISOTONICA, volumeMl = 500)
        )

        val slots = WidgetPresetMapper.mapToSlots(
            presets = presets,
            configuredPresetIds = listOf(99L, 88L, 77L, 66L)
        )
        assertEquals(2, slots.size)
        assertEquals(listOf(10L, 20L), slots.map { it.presetId })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `dataStore persists and restores exact widget slot IDs order`() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val backingFile = File(tempFolder.root, "widget_prefs_test.preferences_pb")
        val prefsDataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { backingFile }
        )
        val userPrefs = UserPreferencesDataStore(prefsDataStore)

        // Default empty
        assertTrue(userPrefs.getWidgetPresetIds().isEmpty())
        assertTrue(userPrefs.userPreferencesFlow.first().widgetPresetIds.isEmpty())

        // Save exact order
        val expectedOrder = listOf(4L, 1L, 3L, 2L)
        userPrefs.updateWidgetPresetIds(expectedOrder)
        assertEquals(expectedOrder, userPrefs.getWidgetPresetIds())
        assertEquals(expectedOrder, userPrefs.userPreferencesFlow.first().widgetPresetIds)

        // Update with null hole (e.g. partial config)
        val withHole = listOf(5L, null, 2L, 1L)
        userPrefs.updateWidgetPresetIds(withHole)
        assertEquals(withHole, userPrefs.getWidgetPresetIds())

        // Clear when all null
        userPrefs.updateWidgetPresetIds(listOf(null, null, null, null))
        assertTrue(userPrefs.getWidgetPresetIds().isEmpty())
    }
}
