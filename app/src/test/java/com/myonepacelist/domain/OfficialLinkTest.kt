package com.myonepacelist.domain

import com.myonepacelist.data.catalog.Arc
import com.myonepacelist.data.catalog.Catalog
import com.myonepacelist.data.catalog.Episode
import com.myonepacelist.data.catalog.Language
import com.myonepacelist.data.catalog.OnePaceLinks
import com.myonepacelist.data.catalog.Quality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficialLinkTest {
    private val new = Episode(id = "a-02", arc = "a", part = 2.0, title = "t", go = listOf("sub"))
    private fun cat(vararg e: Episode) = Catalog(schema = 1, version = "v", arcs = listOf(Arc("a", "A", episodes = e.toList())))

    @Test fun `only accepts redirects to a Pixeldrain file`() {
        assertEquals("Nuoa1Epd", pixeldrainIdFrom("https://pixeldrain.net/u/Nuoa1Epd"))
        for (bad in listOf(null, "", "http://pixeldrain.net/u/Nuoa1Epd", "https://pixeldrain.net.evil.com/u/Nuoa1Epd",
            "https://evil.com/https://pixeldrain.net/u/Nuoa1Epd", "https://pixeldrain.net/u/../x", "https://pixeldrain.net/l/Nuoa1Epd", "https://pixeldrain.net/u/Nuoa1Epd?a=1")) {
            assertNull("$bad", pixeldrainIdFrom(bad))
        }
    }

    @Test fun `tries the wanted quality first and then the closest`() {
        assertEquals(listOf(Quality.Q1080, Quality.Q720, Quality.Q480), qualityOrder(Quality.Q1080))
        assertEquals(listOf(Quality.Q720, Quality.Q480, Quality.Q1080), qualityOrder(Quality.Q720))
    }

    @Test fun `an episode with only an official link is available`() {
        assertTrue(new.hasSpanish)
        assertFalse(new.available(Language.DUB))
        assertEquals(Language.SUB, new.resolveLanguage(Language.DUB))
        assertEquals(Quality.Q1080, new.resolveQuality(Language.SUB, Quality.Q1080))
        assertEquals(setOf("480", "720", "1080"), new.qualities(Language.SUB))
        assertEquals("https://onepace.net/go/a-02?lang=es-419&type=sub&res=720", OnePaceLinks.webPage(new, Language.SUB, Quality.Q720))
    }

    @Test fun `a redone episode keeps its old file as a backup`() {
        val redone = new.copy(sub = mapOf("720" to "AbCd1234"))
        assertEquals("AbCd1234", redone.fileId(Language.SUB, Quality.Q1080))
        assertEquals(Quality.Q720, redone.savedQuality(Language.SUB, Quality.Q1080))
    }

    @Test fun `guard drops unknown link languages and a dub by link counts as new`() {
        assertEquals(listOf("sub"), CatalogGuard.sanitize(cat(new.copy(go = listOf("sub", "../x")))).episodes.single().go)
        assertEquals(listOf("a-02"), catalogDiff(cat(new), cat(new.copy(go = listOf("sub", "dub")))).newDubs.map { it.id })
    }
}
