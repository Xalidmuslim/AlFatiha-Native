package app.xalidmuslim.azkar.ui.reading

import app.xalidmuslim.azkar.content.AzkarPeriod
import app.xalidmuslim.azkar.persistence.AzkarPreferencesSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AzkarNumberedPickerTest {
    @Test
    fun legacyListPreferenceRestoresSingleCardReaderWithoutLosingProgress() {
        val snapshot = AzkarPreferencesSnapshot(
            viewMode = AzkarReaderViewMode.List,
            progressById = mapOf("dhikr" to 2),
            lastItemByPeriod = mapOf(AzkarPeriod.Morning to "dhikr"),
        )
        val controller = AzkarReaderUiController(initialSnapshot = snapshot)
        assertEquals(AzkarReaderViewMode.Cards, controller.state.viewMode)
        assertEquals(2, controller.currentCount("dhikr"))
        assertEquals("dhikr", controller.state.lastItemByPeriod[AzkarPeriod.Morning])
        assertTrue(controller.state.allowsHorizontalPaging(3))
    }

    @Test
    fun listActionOpensContentsInsteadOfSwitchingReadingMode() {
        val controller = AzkarReaderUiController(initialViewMode = AzkarReaderViewMode.List)
        assertEquals(AzkarReaderViewMode.Cards, controller.state.viewMode)
        controller.setViewMode(AzkarReaderViewMode.List)
        assertEquals(AzkarReaderSheet.Contents, controller.state.activeSheet)
        assertEquals(AzkarReaderViewMode.Cards, controller.state.viewMode)
        assertTrue(controller.closeSheet())
        assertTrue(controller.state.allowsHorizontalPaging(3))
    }

    @Test
    fun selectingNumberNavigatesToItsCardAndPreservesBackHistory() {
        val navigation = AzkarReaderNavigationController(itemCount = 22)
        val ui = AzkarReaderUiController()
        ui.openContents()
        assertTrue(navigation.navigateTo(21))
        ui.closeSheet()
        assertEquals(21, navigation.state.activeIndex)
        assertEquals(AzkarReaderSheet.None, ui.state.activeSheet)
        assertTrue(navigation.back())
        assertEquals(0, navigation.state.activeIndex)
    }
}
