package app.xalidmuslim.azkar.audio

import app.xalidmuslim.azkar.content.AzkarCatalog
import app.xalidmuslim.azkar.content.AzkarPeriod
import org.junit.Assert.*
import org.junit.Test

class AzkarAudioCatalogTest {
    @Test fun allBundledTracksMatchSourceAndExistingExactWording() {
        val all = AzkarPeriod.values().flatMap { AzkarCatalog.readingItemsFor(it) }
        assertEquals(20, AzkarAudioCatalog.tracks.size)
        AzkarAudioCatalog.tracks.forEach { track ->
            assertTrue(track.fileName, AzkarAudioCatalog.matchesSource(track))
            assertTrue(track.itemId, all.any { it.id == track.itemId && it.arabic == track.appArabic })
        }
    }

    @Test fun nightQueueIncludesCompleteSurahsWithCorrectSource() {
        val items = AzkarCatalog.readingItemsFor(AzkarPeriod.Night)
        assertEquals(listOf("baqarah-last-two", "night-ikhlas", "night-mulk"),
            AzkarAudioCatalog.queue(items).map { it.itemId })
        val ikhlas = AzkarAudioCatalog.trackFor(AzkarCatalog.item("night-ikhlas").resolve(AzkarPeriod.Night))!!
        val mulk = AzkarAudioCatalog.trackFor(AzkarCatalog.item("night-mulk").resolve(AzkarPeriod.Night))!!
        assertEquals("WC-112.mp3", ikhlas.fileName)
        assertEquals("WC-067.mp3", mulk.fileName)
        assertEquals("Aaqib Azeez", mulk.reciter)
        assertNull(AzkarAudioCatalog.trackFor(AzkarCatalog.item("night-mulk").resolve(AzkarPeriod.Night).copy(arabic = "incomplete")))
    }

    @Test fun additionalBlessingIsExplicitAndNeverChangesDisplayedText() {
        for (id in listOf("pleased", "fitrah")) {
            val item = AzkarCatalog.item(id).resolve(AzkarPeriod.Morning)
            val track = AzkarAudioCatalog.trackFor(item)!!
            assertEquals(AudioTextMatch.AdditionalSalawat, track.match)
            assertTrue(track.sourceNote.contains("ﷺ"))
            assertTrue(AzkarAudioCatalog.matchesSource(track))
            assertEquals(item.arabic, track.appArabic)
            assertFalse(AzkarAudioCatalog.matchesSource(track.copy(sourceArabic = track.sourceArabic + " الله")))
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
