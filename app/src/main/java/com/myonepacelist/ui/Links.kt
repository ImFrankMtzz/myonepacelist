package com.myonepacelist.ui

import com.myonepacelist.domain.BackupError
import com.myonepacelist.domain.BackupException
import com.myonepacelist.data.catalog.Edition
import androidx.annotation.StringRes
import com.myonepacelist.R
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.myonepacelist.domain.BackupCodec
import androidx.core.net.toUri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import com.myonepacelist.data.catalog.Language
import com.myonepacelist.data.catalog.Quality
import com.myonepacelist.player.PlayLauncherActivity

/** Opens a page in a Chrome Custom Tab (falls back to any browser). */
fun Context.openInBrowser(url: String) {
    val tab = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(0xFF0E1116.toInt()).build())
        .setShowTitle(true)
        .build()
    try {
        tab.launchUrl(this, url.toUri())
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** What to tell the user when a backup can't be read. */
@StringRes
fun backupMessage(error: Throwable): Int = when ((error as? BackupException)?.reason) {
    BackupError.TOO_BIG -> R.string.backup_too_big
    BackupError.INVALID -> R.string.backup_invalid
    BackupError.OTHER_APP -> R.string.backup_other_app
    BackupError.NEWER -> R.string.backup_newer
    BackupError.TOO_MANY -> R.string.backup_too_many
    null -> R.string.msg_read_failed
}

/** Reads a backup the user picked, refusing huge files instead of loading them in memory. */
fun Context.readBackupFile(uri: Uri): String {
    val limit = BackupCodec.MAX_CHARS
    val bytes = contentResolver.openInputStream(uri)!!.use { it.readNBytesCompat(limit + 1) }
    if (bytes.size > limit) throw BackupException(BackupError.TOO_BIG)
    return bytes.decodeToString()
}

private fun java.io.InputStream.readNBytesCompat(n: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (out.size() < n) {
        val r = read(buf, 0, minOf(buf.size, n - out.size()))
        if (r < 0) break
        out.write(buf, 0, r)
    }
    return out.toByteArray()
}

/** Plays an episode honoring the settings (mobile data, external player). */
fun Context.playEpisode(episodeId: String, language: Language, quality: Quality, edition: Edition) {
    startActivity(PlayLauncherActivity.intent(this, episodeId, language, quality, edition))
}
