package app.xalidmuslim.azkar.audio

import app.xalidmuslim.azkar.content.AzkarCatalog
import app.xalidmuslim.azkar.content.AzkarPeriod
import org.junit.Assert.*
import org.junit.Test

class AzkarAudioCatalogTest {
    @Test fun allBundledTracksMatchSourceAndExistingExactWording() {
        val all = AzkarPeriod.values().flatMap { AzkarCatalog.readingItemsFor(it) }
        assertEquals(16, AzkarAudioCatalog.tracks.size)
        AzkarAudioCatalog.tracks.forEach { track ->
            assertTrue(track.fileName, AzkarAudioCatalog.matchesSource(track))
            assertTrue(track.itemId, all.any { it.id == track.itemId && it.arabic == track.appArabic })
        }
    }

    @Test fun eveningNeverFallsBackToDifferentMorningWording() {
        val morning = AzkarCatalog.item("kingdom").resolve(AzkarPeriod.Morning)
        val evening = AzkarCatalog.item("kingdom").resolve(AzkarPeriod.Evening)
        assertNotNull(AzkarAudioCatalog.trackFor(morning))
        assertNull(AzkarAudioCatalog.trackFor(evening))
        val item = AzkarCatalog.item("by-you")
        assertNotEquals(
            AzkarAudioCatalog.trackFor(item.resolve(AzkarPeriod.Morning))?.fileName,
            AzkarAudioCatalog.trackFor(item.resolve(AzkarPeriod.Evening))?.fileName,
        )
        assertNotEquals(AzkarAudioStore.key(morning), AzkarAudioStore.key(evening))
    }

    @Test fun queueFollowsReaderOrderAndDoesNotSubstituteUnmatchedText() {
        for (period in AzkarPeriod.values()) {
            val items = AzkarCatalog.readingItemsFor(period)
            val actual = AzkarAudioCatalog.queue(items)
            assertEquals(items.mapNotNull { AzkarAudioCatalog.trackFor(it)?.itemId }, actual.map { it.itemId })
        }
        val item = AzkarCatalog.item("tasbih-hundred").resolve(AzkarPeriod.Morning)
        assertNotNull(AzkarAudioCatalog.trackFor(item))
        assertNull(AzkarAudioCatalog.trackFor(item.copy(arabic = item.arabic + " الله")))
        assertNotEquals(AzkarAudioStore.key(item), AzkarAudioStore.key(item.copy(arabic = item.arabic + " الله")))
    }
}
