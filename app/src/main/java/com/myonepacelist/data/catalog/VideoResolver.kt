package com.myonepacelist.data.catalog

import com.myonepacelist.domain.pixeldrainIdFrom
import com.myonepacelist.domain.qualityOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

data class Video(val fileId: String, val quality: Quality)

/**
 * Finds the Pixeldrain file of an episode. Older episodes carry their id in the catalog; newer ones
 * only have One Pace's own link, opened here when the user presses play (never in bulk or ahead of time).
 */
class VideoResolver(http: OkHttpClient, private val userAgent: String) {
    private val client = http.newBuilder().followRedirects(false).build()

    /** @return null when One Pace has no such file yet. @throws IOException when there is no connection. */
    suspend fun resolve(ep: Episode, language: Language, quality: Quality): Video? {
        val saved = ep.fileId(language, quality)?.let { Video(it, ep.savedQuality(language, quality)) }
        if (!ep.usesOfficialLink(language)) return saved
        return try {
            withContext(Dispatchers.IO) { qualityOrder(quality).firstNotNullOfOrNull { q -> follow(ep.id, language, q)?.let { Video(it, q) } } } ?: saved
        } catch (e: IOException) {
            saved ?: throw e
        }
    }

    private fun follow(episodeId: String, language: Language, quality: Quality): String? {
        val request = Request.Builder().url(OnePaceLinks.officialLink(episodeId, language, quality)).header("User-Agent", userAgent).build()
        return client.newCall(request).execute().use { res -> if (res.isRedirect) pixeldrainIdFrom(res.header("Location")) else null }
    }
}
