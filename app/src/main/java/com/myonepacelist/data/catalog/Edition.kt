package com.myonepacelist.data.catalog

import kotlinx.serialization.Serializable

/** The language of everything at once: menus, titles and videos. */
@Serializable
enum class Edition(val key: String, val tag: String, val displayName: String) {
    ES("es-419", "es", "Español"),
    EN("en", "en", "English");

    val other: Edition get() = if (this == ES) EN else ES

    companion object {
        fun forPhone(language: String) = if (language == "es") ES else EN
    }
}

/**
 * The catalog as seen in one language: titles and available videos of that [edition], plus whether
 * each episode can be watched in the other one. There are no official English synopses, so they are left empty.
 */
fun Catalog.forEdition(edition: Edition): Catalog = copy(
    arcs = arcs.map { arc ->
        val episodes = arc.episodes.map { it.forEdition(edition) }
        if (edition == Edition.ES) arc.copy(episodes = episodes)
        else arc.copy(title = arc.titleEn ?: arc.title, description = "", episodes = episodes)
    },
)

private fun Episode.forEdition(edition: Edition): Episode {
    val inEnglish = !en?.go.isNullOrEmpty()
    return when (edition) {
        Edition.ES -> copy(edition = Edition.ES, elsewhere = inEnglish)
        Edition.EN -> copy(
            edition = Edition.EN, elsewhere = sub != null || dub != null || go.isNotEmpty(),
            title = en?.title ?: title, description = "", sub = null, dub = null, extended = null, go = en?.go.orEmpty(),
        )
    }
}
