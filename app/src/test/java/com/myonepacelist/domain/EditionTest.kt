package com.myonepacelist.domain

import com.myonepacelist.data.catalog.Arc
import com.myonepacelist.data.catalog.Catalog
import com.myonepacelist.data.catalog.Edition
import com.myonepacelist.data.catalog.English
import com.myonepacelist.data.catalog.Episode
import com.myonepacelist.data.catalog.Language
import com.myonepacelist.data.catalog.OnePaceLinks
import com.myonepacelist.data.catalog.Quality
import com.myonepacelist.data.catalog.forEdition
import com.myonepacelist.data.progress.AppState
import com.myonepacelist.data.progress.Settings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EditionTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val both = Episode("a-01", "a", 1.0, "Uno", description = "Sinopsis", sub = mapOf("720" to "AbCd1234"), en = English("One", listOf("sub", "dub")))
    private val onlyEnglish = Episode("a-02", "a", 2.0, "Dos", en = English("Two", listOf("sub")))
    private val onlySpanish = Episode("a-03", "a", 3.0, "Tres", go = listOf("sub"), en = English("Three"))
    private val catalog = Catalog(1, "v", arcs = listOf(Arc("a", "Arco", titleEn = "Arc", description = "d", episodes = listOf(both, onlyEnglish, onlySpanish))))
    private val es = catalog.forEdition(Edition.ES)
    private val en = catalog.forEdition(Edition.EN)

    @Test fun `each edition shows its own titles and hides Spanish synopses in English`() {
        assertEquals(listOf("Arco", "Uno", "Sinopsis"), es.arcs[0].let { listOf(it.title, it.episodes[0].title, it.episodes[0].description) })
        assertEquals(listOf("Arc", "One", ""), en.arcs[0].let { listOf(it.title, it.episodes[0].title, it.episodes[0].description) })
    }

    @Test fun `English never plays a Spanish file and links to the English version`() {
        val ep = en.episode("a-01")!!
        assertNull(ep.fileId(Language.SUB, Quality.Q720))
        assertTrue(ep.available(Language.DUB))
        assertEquals("https://onepace.net/go/a-01?lang=en&type=dub&res=1080", OnePaceLinks.webPage(ep, Language.DUB, Quality.Q1080))
        assertEquals("AbCd1234", es.episode("a-01")!!.fileId(Language.SUB, Quality.Q720))
    }

    @Test fun `knows when an episode is only out in the other language`() {
        assertEquals(false to true, es.episode("a-02")!!.let { it.playable to it.elsewhere })
        assertEquals(true to false, en.episode("a-02")!!.let { it.playable to it.elsewhere })
        assertEquals(false to true, en.episode("a-03")!!.let { it.playable to it.elsewhere })
    }

    @Test fun `current users keep Spanish and new ones follow the phone`() {
        assertEquals(Edition.ES, AppState(onboarded = true).edition("en"))
        assertEquals(Edition.EN, AppState().edition("en"))
        assertEquals(Edition.EN, AppState().edition("fr"))
        assertEquals(Edition.ES, AppState().edition("es"))
        assertEquals(Edition.EN, AppState(onboarded = true, settings = Settings(edition = Edition.EN)).edition("es"))
    }

    @Test fun `state and backups from older versions still load`() {
        val old = json.decodeFromString(AppState.serializer(), """{"onboarded":true,"settings":{"language":"SUB","wifiOnly":true}}""")
        assertEquals(Language.SUB, old.settings.language)
        assertEquals(Edition.ES, old.edition("en"))
        assertNull(BackupCodec.decode("""{"app":"MyOnePaceList","schema":1,"exportedAt":1,"progress":{},"settings":{}}""").settings.edition)
    }

    @Test fun `alerts are about the chosen language`() {
        val before = catalog.copy(arcs = listOf(catalog.arcs[0].copy(episodes = listOf(both.copy(en = English("One", listOf("sub"))), onlyEnglish, onlySpanish))))
        assertEquals(listOf("a-01"), catalogDiff(before.forEdition(Edition.EN), en).newDubs.map { it.id })
        assertTrue(catalogDiff(before.forEdition(Edition.ES), es).isEmpty)
    }

    @Test fun `guard drops unknown English links`() {
        val bad = catalog.copy(arcs = listOf(catalog.arcs[0].copy(episodes = listOf(both.copy(en = English("One", listOf("sub", "../x")))))))
        assertEquals(listOf("sub"), CatalogGuard.sanitize(bad).episodes.single().en!!.go)
    }

    @Test fun `bundled catalog has English for almost everything`() {
        val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.exists() }
        val real = json.decodeFromString(Catalog.serializer(), file.readText())
        assertTrue(real.arcs.all { it.titleEn != null })
        assertTrue(real.episodes.all { !it.en?.title.isNullOrBlank() })
        assertFalse(real.forEdition(Edition.EN).episodes.count { !it.playable } > 5)
    }
}
