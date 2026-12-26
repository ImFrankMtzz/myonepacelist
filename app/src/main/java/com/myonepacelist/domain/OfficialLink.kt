package com.myonepacelist.domain

import com.myonepacelist.data.catalog.Quality

private val PIXELDRAIN_VIEWER = Regex("https://pixeldrain\\.(?:net|com)/u/([A-Za-z0-9]{4,32})")

/** The file id in the redirect of a One Pace /go/ link, or null when it leads anywhere but a Pixeldrain file. */
fun pixeldrainIdFrom(location: String?): String? = location?.let { PIXELDRAIN_VIEWER.matchEntire(it)?.groupValues?.get(1) }

/** Qualities to try, starting with [wanted] and then the closest ones (ties go lower). */
fun qualityOrder(wanted: Quality): List<Quality> =
    Quality.entries.sortedWith(compareBy({ kotlin.math.abs(it.ordinal - wanted.ordinal) }, { it.ordinal }))
