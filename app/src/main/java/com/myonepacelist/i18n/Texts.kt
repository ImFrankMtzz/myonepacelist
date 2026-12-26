package com.myonepacelist.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.myonepacelist.data.catalog.Edition
import java.util.Locale

/** Texts follow the app's own language setting, not the phone's; works the same on every Android version. */
fun Context.localized(edition: Edition): Context =
    createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(edition.tag)) })

// Own local instead of stringResource(): dialogs and bottom sheets reset Compose's resources to the phone's language.
private val LocalTexts = staticCompositionLocalOf<Resources> { error("Wrap the screen in AppTexts") }

@Composable
fun AppTexts(edition: Edition, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val texts = remember(context, configuration, edition) { context.localized(edition).resources }
    CompositionLocalProvider(LocalTexts provides texts, content = content)
}

/** A text in the app's language. */
@Composable
fun tr(@StringRes id: Int, vararg args: Any): String = LocalTexts.current.getString(id, *args)
