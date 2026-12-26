package com.myonepacelist.ui.components

import com.myonepacelist.R
import com.myonepacelist.i18n.tr
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.myonepacelist.data.catalog.Episode
import com.myonepacelist.data.catalog.Edition
import com.myonepacelist.data.catalog.Language
import com.myonepacelist.data.catalog.OnePaceLinks
import com.myonepacelist.ui.theme.SpaceGrotesk
import com.myonepacelist.ui.theme.Tokens

val Language.label: String
    @Composable get() = when (this) {
        Language.DUB -> tr(R.string.dub)
        Language.SUB -> tr(R.string.sub)
    }

/** "Doblaje y subtítulos" / "Solo subtítulos" / "Sin versión en español aún" */
@Composable
fun Episode.availabilityLabel(): String = when {
    available(Language.DUB) && available(Language.SUB) -> tr(R.string.avail_both)
    available(Language.DUB) -> tr(R.string.avail_dub)
    available(Language.SUB) -> tr(R.string.avail_sub)
    else -> tr(R.string.avail_none)
}

/** "24 min", or null for new episodes: the release feed doesn't say how long they are. */
fun Episode.durationLabel(): String? = durationMin.takeIf { it > 0 }?.let { "$it min" }

/** iOS-style segmented control built from accessible radio buttons. */
@Composable
fun <T> Segmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    icon: ((T) -> ImageVector?)? = null,
    /** Rail and selected-pill colors; the defaults suit controls placed on a card (surface). */
    track: Color = Tokens.bg,
    selectedColor: Color = Tokens.surface2,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(track)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { opt ->
            val on = opt == selected
            val ok = enabled(opt)
            val bg by animateColorAsState(if (on) selectedColor else Color.Transparent, label = "seg")
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .then(if (on) Modifier.border(1.dp, Tokens.accent, RoundedCornerShape(10.dp)) else Modifier)
                    .selectable(selected = on, enabled = ok, role = Role.RadioButton) { onSelect(opt) }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = when {
                    !ok -> Tokens.textMuted.copy(alpha = 0.45f)
                    on -> Tokens.text
                    else -> Tokens.textMuted
                }
                icon?.invoke(opt)?.let {
                    Icon(it, null, tint = color, modifier = Modifier.size(18.dp))
                    androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
                }
                Text(
                    label(opt),
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp, color: Color = Tokens.accent) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(Tokens.track),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(CircleShape).background(color))
    }
}

/** One segment per episode of an arc: watched, in progress or pending. */
@Composable
fun EpisodeSegments(states: List<SegmentState>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        states.forEach { s ->
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(
                        when (s) {
                            SegmentState.WATCHED -> Tokens.accent
                            SegmentState.CURRENT -> Tokens.accentDim
                            SegmentState.PENDING -> Tokens.track
                        },
                    ),
            )
        }
    }
}

enum class SegmentState { WATCHED, CURRENT, PENDING }

@Composable
fun Thumb(src: String?, fallback: String, modifier: Modifier, width: Int = 640, contentDescription: String? = null) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Tokens.surface2), contentAlignment = Alignment.Center) {
        Text(fallback, color = Tokens.textMuted, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
        if (src != null) {
            AsyncImage(
                model = OnePaceLinks.image(src, width),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Tokens.surface2).padding(horizontal = 10.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelSmall,
        color = Tokens.textMuted,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = Tokens.textMuted,
        letterSpacing = androidx.compose.ui.unit.TextUnit(0.4f, androidx.compose.ui.unit.TextUnitType.Sp),
    )
}

/** Round check used in episode lists; amber ring marks the episode in progress. */
@Composable
fun WatchCheck(watched: Boolean, inProgress: Boolean) {
    val bg by animateColorAsState(if (watched) Tokens.accent else Color.Transparent, label = "check")
    Box(
        Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(bg)
            .then(if (!watched) Modifier.border(2.dp, if (inProgress) Tokens.accent else Tokens.border, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (watched) Icon(Icons.Rounded.Check, null, tint = Tokens.onAccent, modifier = Modifier.size(18.dp))
    }
}

/** The launcher mark (3/4 progress ring + play), drawn with theme colors so it works in light and dark. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    val track = Tokens.track
    val accent = Tokens.accent
    val fg = Tokens.text
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension * 0.38f
        val c = center
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.32f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val topLeft = androidx.compose.ui.geometry.Offset(c.x - r, c.y - r)
        val arcSize = androidx.compose.ui.geometry.Size(r * 2, r * 2)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = stroke)
        drawArc(accent, -90f, 270f, false, topLeft, arcSize, style = stroke)
        val k = r / 22f
        val play = androidx.compose.ui.graphics.Path().apply {
            moveTo(c.x - 5 * k, c.y - 9.5f * k)
            lineTo(c.x + 10 * k, c.y)
            lineTo(c.x - 5 * k, c.y + 9.5f * k)
            close()
        }
        drawPath(play, fg)
    }
}

/** "1 episodio" / "4 episodios" */
@Composable
fun episodesLabel(n: Int) = if (n == 1) tr(R.string.one_episode) else tr(R.string.n_episodes, n)

/** 754000 -> "12:34", 4000000 -> "1:06:40" */
fun formatClock(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

/** Names the version really playing, which may be in the other language than the menus. */
@Composable
fun versionLabel(edition: Edition, language: Language): String = tr(
    when (edition) {
        Edition.ES -> if (language == Language.DUB) R.string.dub_spanish else R.string.sub_spanish
        Edition.EN -> if (language == Language.DUB) R.string.dub_english else R.string.sub_english
    },
)

/** Offers the other language when an episode isn't out in the chosen one. Never switches on its own. */
@Composable
fun WatchOtherButton(onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Tokens.accent, contentColor = Tokens.onAccent),
    ) { Text(tr(R.string.watch_other), style = MaterialTheme.typography.labelLarge) }
}
