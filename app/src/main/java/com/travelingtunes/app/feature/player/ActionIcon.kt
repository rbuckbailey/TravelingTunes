package com.travelingtunes.app.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.travelingtunes.app.R
import com.travelingtunes.app.core.model.Profile
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Filter3
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BorderBottom
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.CarRental
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.automirrored.filled.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.filled.AlignHorizontalRight
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SignalCellular4Bar
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.TimeToLeave
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignCenter
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.core.model.RepeatMode
import com.travelingtunes.app.core.model.ShuffleMode

@Composable
fun ActionIcon(
    action: GestureAction,
    modifier: Modifier = Modifier,
    optionKey: String? = null,
    repeatMode: RepeatMode = RepeatMode.OFF,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    isPlaying: Boolean = false,
    drivingModeEnabled: Boolean = false,
    activeProfileEmoji: String? = null,
    allProfiles: List<Profile> = emptyList(),
    tint: Color = MaterialTheme.colorScheme.primary,
    iconSize: Dp = 28.dp,
) {
    if (action == GestureAction.UNASSIGNED) return

    val alpha = getActionAlpha(action, repeatMode, shuffleMode, isPlaying, drivingModeEnabled)
    val effectiveTint = tint.copy(alpha = alpha)

    Box(
        modifier = modifier.size(iconSize),
        contentAlignment = Alignment.Center,
    ) {
        when (action) {
            GestureAction.TOGGLE_REPEAT -> RepeatModeIcon(
                repeatMode = repeatMode,
                tint = effectiveTint,
                iconSize = iconSize,
            )

            GestureAction.TOGGLE_SHUFFLE -> ShuffleModeIcon(
                shuffleMode = shuffleMode,
                tint = effectiveTint,
                iconSize = iconSize
            )

            GestureAction.PLAY -> Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.PAUSE -> Icon(
                imageVector = Icons.Default.Pause,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.PLAY_PAUSE -> Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.FAST_FORWARD -> Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.REWIND -> Icon(
                imageVector = Icons.Default.FastRewind,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.NEXT -> Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.PREVIOUS -> Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.RESTART -> Icon(
                imageVector = Icons.Default.Replay,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.RESTART_PREVIOUS -> Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.SONG_PICKER -> Icon(
                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.SHOW_QUEUE -> Icon(
                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.MENU -> Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.VOLUME_UP -> Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.VOLUME_DOWN -> Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.SHUFFLE_ALL_SONGS -> Icon(
                painter = painterResource(id = R.drawable.ic_shuffle_all),
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.PLAY_CURRENT_ARTIST -> Icon(
                imageVector = Icons.Default.Person,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.PLAY_CURRENT_ALBUM -> Icon(
                imageVector = Icons.Default.LibraryMusic,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.NEXT_ALBUM -> Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.PREVIOUS_ALBUM -> Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.SELECT_ALBUM_VIEW -> Icon(
                imageVector = Icons.Default.Album,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.SELECT_ARTIST_VIEW -> Icon(
                imageVector = Icons.Default.Person,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.INCREASE_RATING -> Icon(
                imageVector = Icons.Default.ThumbUp,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.DECREASE_RATING -> Icon(
                imageVector = Icons.Default.ThumbDown,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.SHOW_QUICK_START -> Icon(
                imageVector = Icons.AutoMirrored.Filled.Help,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.DELETE_DOWNLOADED_ART -> Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.TOGGLE_DRIVING_MODE -> Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.TOGGLE_DOCKED_ART -> Icon(
                imageVector = Icons.Default.Album,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.EDIT_TAGS -> {
                EditTagsCutoutIcon(
                    tint = effectiveTint,
                    iconSize = iconSize,
                    modifier = modifier
                )
            }

            GestureAction.SHARE_TUNES -> {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = action.displayName,
                    tint = effectiveTint,
                    modifier = Modifier.size(iconSize)
                )
            }

            GestureAction.ALBUM_CROSSFEED -> {
                CrossfeedHeadphonesIcon(
                    tint = effectiveTint,
                    iconSize = iconSize,
                    modifier = modifier
                )
            }

            GestureAction.SELECT_PROFILE -> {
                val emoji = activeProfileEmoji.takeUnless { it.isNullOrBlank() } ?: "🏷️"
                MonochromeEmojiIcon(
                    emoji = emoji,
                    tint = effectiveTint,
                    iconSize = iconSize,
                    modifier = modifier
                )
            }

            GestureAction.RADIAL_MENU -> Icon(
                imageVector = Icons.Default.DonutLarge,
                contentDescription = action.displayName,
                tint = effectiveTint,
                modifier = Modifier.size(iconSize)
            )

            GestureAction.OTHER_OPTION -> {
                if (optionKey != null) {
                    ConfigOptionIcon(
                        optionKey = optionKey,
                        activeProfileEmoji = activeProfileEmoji,
                        allProfiles = allProfiles,
                        tint = effectiveTint,
                        iconSize = iconSize,
                        modifier = modifier
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = action.displayName,
                        tint = effectiveTint,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            else -> {}
        }
    }
}

@Composable
fun MonochromeEmojiIcon(
    emoji: String,
    tint: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontSize = with(density) { (iconSize * 0.72f).toSp() }
    val displayEmoji = emoji.ifBlank { "🏷️" }

    Box(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer { alpha = 0.99f }
            .drawWithContent {
                drawContent()
                drawRect(color = tint, blendMode = BlendMode.SrcIn)
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayEmoji,
            style = TextStyle(
                fontSize = fontSize,
                textAlign = TextAlign.Center,
                color = tint
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun EditTagsCutoutIcon(
    tint: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pencilPainter = rememberVectorPainter(Icons.Default.Edit)
    val fontSize = with(density) { (iconSize * 0.72f).toSp() }

    val pxSize = with(density) { iconSize.toPx().coerceAtLeast(1f).roundToInt() }
    val pencilBitmap = remember(pxSize, pencilPainter) {
        val bitmap = ImageBitmap(pxSize, pxSize)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
        val drawScope = CanvasDrawScope()
        drawScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(pxSize.toFloat(), pxSize.toFloat())
        ) {
            pencilPainter.apply {
                draw(
                    size = Size(pxSize.toFloat(), pxSize.toFloat()),
                    colorFilter = ColorFilter.tint(Color.Black)
                )
            }
        }
        bitmap
    }

    Box(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer { alpha = 0.99f },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "🏷️",
            style = TextStyle(
                fontSize = fontSize,
                textAlign = TextAlign.Center,
                color = tint
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    drawRect(color = tint, blendMode = BlendMode.SrcIn)

                    val w = size.width
                    val h = size.height

                    val pencilW = w * 0.54f
                    val pencilH = h * 0.54f
                    val pencilSizeInt = IntSize(pencilW.roundToInt(), pencilH.roundToInt())
                    val pencilOffsetInt = IntOffset((w * 0.40f).roundToInt(), (h * 0.38f).roundToInt())

                    val cutoutScale = 1.25f
                    val cutoutW = pencilW * cutoutScale
                    val cutoutH = pencilH * cutoutScale
                    val cutoutSizeInt = IntSize(cutoutW.roundToInt(), cutoutH.roundToInt())
                    val cutoutOffsetInt = IntOffset(
                        (pencilOffsetInt.x - (cutoutW - pencilW) / 2f).roundToInt(),
                        (pencilOffsetInt.y - (cutoutH - pencilH) / 2f).roundToInt()
                    )

                    drawImage(
                        image = pencilBitmap,
                        dstOffset = cutoutOffsetInt,
                        dstSize = cutoutSizeInt,
                        blendMode = BlendMode.DstOut
                    )

                    drawImage(
                        image = pencilBitmap,
                        dstOffset = pencilOffsetInt,
                        dstSize = pencilSizeInt,
                        colorFilter = ColorFilter.tint(tint),
                        blendMode = BlendMode.SrcOver
                    )
                }
        )
    }
}

@Composable
fun ConfigOptionIcon(
    optionKey: String,
    modifier: Modifier = Modifier,
    activeProfileEmoji: String? = null,
    allProfiles: List<Profile> = emptyList(),
    tint: Color = MaterialTheme.colorScheme.primary,
    iconSize: Dp = 24.dp,
) {
    if (optionKey.equals("THEME_MONDRIAN", ignoreCase = true)) {
        MondrianIcon(modifier = modifier, iconSize = iconSize)
        return
    }

    if (optionKey.equals("ACTION_ALBUM_CROSSFEED", ignoreCase = true)) {
        CrossfeedHeadphonesIcon(
            tint = tint,
            iconSize = iconSize,
            modifier = modifier
        )
        return
    }

    if (optionKey.equals("ACTION_EDIT_TAGS", ignoreCase = true) ||
        optionKey.equals("ACTION_EDIT_TRACK_TAGS", ignoreCase = true) ||
        optionKey.equals("ACTION_EDIT_ALBUM_TAGS", ignoreCase = true) ||
        optionKey.equals("ACTION_OPEN_ART_TAGS_EDITOR", ignoreCase = true)) {
        EditTagsCutoutIcon(
            tint = tint,
            iconSize = iconSize,
            modifier = modifier
        )
        return
    }

    if (optionKey.startsWith("PROFILE_", ignoreCase = true)) {
        val targetId = optionKey.substringAfter("PROFILE_").lowercase()
        val foundProfile = allProfiles.find { it.id.equals(targetId, ignoreCase = true) }
        val emoji = foundProfile?.emoji
            ?: when (targetId) {
                "default" -> Profile.DEFAULT.emoji
                "traveling" -> Profile.TRAVELING.emoji
                "driving" -> Profile.DRIVING.emoji
                "transit" -> Profile.TRANSIT.emoji
                "docked" -> Profile.DOCKED.emoji
                "undocked" -> Profile.UNDOCKED.emoji
                else -> activeProfileEmoji ?: "🏷️"
            }
        MonochromeEmojiIcon(
            emoji = emoji,
            tint = tint,
            iconSize = iconSize,
            modifier = modifier
        )
        return
    }

    val (baseVector, overlayBadge) = getConfigOptionIconVector(optionKey)

    Box(
        modifier = modifier.size(iconSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = baseVector,
            contentDescription = optionKey,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )

        overlayBadge?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(iconSize * 0.45f)
                    .align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
fun MondrianIcon(
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    Canvas(
        modifier = modifier.size(iconSize)
    ) {
        val w = size.width
        val h = size.height

        // Background canvas: crisp white
        drawRect(color = Color.White, size = size)

        // Mondrian Red block top-left (0..0.6w, 0..0.6h)
        drawRect(
            color = Color(0xFFDD2C00),
            topLeft = Offset(0f, 0f),
            size = Size(w * 0.6f, h * 0.6f)
        )

        // Mondrian Blue block bottom-left (0..0.3w, 0.75h..h)
        drawRect(
            color = Color(0xFF1976D2),
            topLeft = Offset(0f, h * 0.75f),
            size = Size(w * 0.3f, h * 0.25f)
        )

        // Mondrian Yellow block right (0.8w..w, 0.6h..0.85h)
        drawRect(
            color = Color(0xFFFFD600),
            topLeft = Offset(w * 0.8f, h * 0.6f),
            size = Size(w * 0.2f, h * 0.25f)
        )

        // Black grid lines
        val strokeW = (w * 0.08f).coerceAtLeast(1.5f)
        val black = Color.Black

        // Horizontal grid lines
        drawLine(black, start = Offset(0f, h * 0.6f), end = Offset(w, h * 0.6f), strokeWidth = strokeW)
        drawLine(black, start = Offset(0f, h * 0.75f), end = Offset(w * 0.8f, h * 0.75f), strokeWidth = strokeW)
        drawLine(black, start = Offset(w * 0.8f, h * 0.85f), end = Offset(w, h * 0.85f), strokeWidth = strokeW)

        // Vertical grid lines
        drawLine(black, start = Offset(w * 0.6f, 0f), end = Offset(w * 0.6f, h * 0.6f), strokeWidth = strokeW)
        drawLine(black, start = Offset(w * 0.3f, h * 0.6f), end = Offset(w * 0.3f, h), strokeWidth = strokeW)
        drawLine(black, start = Offset(w * 0.8f, h * 0.6f), end = Offset(w * 0.8f, h), strokeWidth = strokeW)

        // Outer border stroke
        drawRect(color = black, style = Stroke(width = strokeW))
    }
}

private fun getConfigOptionIconVector(optionKey: String): Pair<ImageVector, ImageVector?> {
    return when (optionKey) {
        // Colors & Themes
        "THEME_MATCH_ALBUM_ART" -> Icons.Default.Palette to null
        "THEME_WHITE_ON_GREY" -> Icons.Default.Contrast to null
        "THEME_GREY_ON_BLACK" -> Icons.Default.DarkMode to null
        "THEME_LEAF" -> Icons.Default.Spa to null
        "THEME_OLD_WEST" -> Icons.Default.Landscape to null
        "THEME_PERIWINKLE_BLUE" -> Icons.Default.WaterDrop to null
        "THEME_LAVENDER" -> Icons.Default.LocalFlorist to null
        "THEME_BLUSH" -> Icons.Default.Favorite to null
        "THEME_HOT_DOG_STAND" -> Icons.Default.Fastfood to null
        "THEME_CUSTOM" -> Icons.Default.ColorLens to null
        "THEME_dimAtNight" -> Icons.Default.NightsStay to null
        "THEME_invertAtNight" -> Icons.Default.InvertColors to null
        "THEME_isRounded" -> Icons.Default.RoundedCorner to null
        "THEME_isGlass" -> Icons.Default.BlurOn to null

        // Alignments
        "ALIGN_ARTIST_LEFT" -> Icons.AutoMirrored.Filled.FormatAlignLeft to Icons.Default.Person
        "ALIGN_ARTIST_CENTER" -> Icons.Default.FormatAlignCenter to Icons.Default.Person
        "ALIGN_ARTIST_RIGHT" -> Icons.AutoMirrored.Filled.FormatAlignRight to Icons.Default.Person
        "ALIGN_SONG_LEFT" -> Icons.AutoMirrored.Filled.FormatAlignLeft to Icons.Default.MusicNote
        "ALIGN_SONG_CENTER" -> Icons.Default.FormatAlignCenter to Icons.Default.MusicNote
        "ALIGN_SONG_RIGHT" -> Icons.AutoMirrored.Filled.FormatAlignRight to Icons.Default.MusicNote
        "ALIGN_ALBUM_LEFT" -> Icons.AutoMirrored.Filled.FormatAlignLeft to Icons.Default.Album
        "ALIGN_ALBUM_CENTER" -> Icons.Default.FormatAlignCenter to Icons.Default.Album
        "ALIGN_ALBUM_RIGHT" -> Icons.AutoMirrored.Filled.FormatAlignRight to Icons.Default.Album

        // Font Styles
        "DISPLAY_artistBold" -> Icons.Default.FormatBold to Icons.Default.Person
        "DISPLAY_artistItalic" -> Icons.Default.FormatItalic to Icons.Default.Person
        "DISPLAY_artistUnderline" -> Icons.Default.FormatUnderlined to Icons.Default.Person
        "DISPLAY_songBold" -> Icons.Default.FormatBold to Icons.Default.MusicNote
        "DISPLAY_songItalic" -> Icons.Default.FormatItalic to Icons.Default.MusicNote
        "DISPLAY_songUnderline" -> Icons.Default.FormatUnderlined to Icons.Default.MusicNote
        "DISPLAY_albumBold" -> Icons.Default.FormatBold to Icons.Default.Album
        "DISPLAY_albumItalic" -> Icons.Default.FormatItalic to Icons.Default.Album
        "DISPLAY_albumUnderline" -> Icons.Default.FormatUnderlined to Icons.Default.Album

        // Title Shrink/Scroll & Typography
        "DISPLAY_titleShrinkInPortrait" -> Icons.Default.Compress to null
        "DISPLAY_titleShrinkLong" -> Icons.Default.FitScreen to null
        "DISPLAY_titleScrollLong" -> Icons.Default.SwapHoriz to null
        "DISPLAY_titleDropShadow" -> Icons.Default.Layers to Icons.Default.Title
        "DISPLAY_titleSolidShadow" -> Icons.Default.CheckBoxOutlineBlank to Icons.Default.Title
        "DISPLAY_titleStrokeText" -> Icons.Default.BorderColor to Icons.Default.Title
        "DISPLAY_titleVerticalAlignment" -> Icons.Default.VerticalAlignCenter to Icons.Default.Title
        "DISPLAY_edgeButtonRadialMenu" -> Icons.Default.DonutLarge to Icons.Default.TouchApp

        // Art, HUD & Display
        "DISPLAY_showAlbumArt" -> Icons.Default.Image to null
        "DISPLAY_albumArtColors" -> Icons.Default.AutoFixHigh to null
        "ART_SCALE_FILL_SCREEN" -> Icons.Default.Fullscreen to null
        "ART_SCALE_ASPECT_FIT" -> Icons.Default.FullscreenExit to null
        "ART_LAYOUT_OVERLAY" -> Icons.Default.FlipToBack to null
        "ART_LAYOUT_DOCKED" -> Icons.Default.VerticalSplit to null
        "ART_ALIGN_PORT_TOP" -> Icons.Default.VerticalAlignTop to null
        "ART_ALIGN_PORT_MIDDLE" -> Icons.Default.VerticalAlignCenter to null
        "ART_ALIGN_PORT_BOTTOM" -> Icons.Default.VerticalAlignBottom to null
        "ART_ALIGN_LAND_LEFT" -> Icons.AutoMirrored.Filled.AlignHorizontalLeft to null
        "ART_ALIGN_LAND_CENTER" -> Icons.Default.AlignHorizontalCenter to null
        "ART_ALIGN_LAND_RIGHT" -> Icons.AutoMirrored.Filled.AlignHorizontalRight to null

        "DISPLAY_stretchArt" -> Icons.Default.AspectRatio to null
        "DISPLAY_echoArtEnabled" -> Icons.Default.FilterNone to null
        "DISPLAY_blurArtEnabled" -> Icons.Default.BlurCircular to null
        "DISPLAY_blurArtRadius" -> Icons.Default.BlurOn to null
        "DISPLAY_echoArtCount" -> Icons.Default.Filter3 to null
        "DISPLAY_echoFadeSpread" -> Icons.Default.Gradient to null
        "DISPLAY_echoBaseAlpha" -> Icons.Default.Opacity to null
        "DISPLAY_stretchBlendPoint" -> Icons.Default.Straighten to null
        "DISPLAY_stretchBlendDistance" -> Icons.Default.LinearScale to null
        "DISPLAY_stretchSampleWidth" -> Icons.Default.Tune to null
        "DISPLAY_stretchFadeEdge" -> Icons.Default.Gradient to null
        "DISPLAY_blendPretreatment" -> Icons.Default.AutoFixHigh to null
        "DISPLAY_adaptiveDockedArt" -> Icons.Default.VerticalSplit to null
        "DISPLAY_separateTouchZones" -> Icons.Default.TouchApp to null

        "ACTION_OPEN_ART_TAGS_EDITOR" -> Icons.Default.Edit to Icons.Default.Image
        "ACTION_REPLACE_ART" -> Icons.Default.AutoFixHigh to Icons.Default.Image
        "ACTION_DELETE_DOWNLOADED_ART" -> Icons.Default.Delete to Icons.Default.Image

        "HUD_TYPE_NONE" -> Icons.Default.VisibilityOff to null
        "HUD_TYPE_EDGE_HUD" -> Icons.Default.BorderOuter to null
        "HUD_TYPE_NUMBER" -> Icons.Default.LinearScale to null
        "HUD_TYPE_BAR_VOLUME" -> Icons.Default.BarChart to null
        "SCRUB_HUD_TYPE_NONE" -> Icons.Default.TimerOff to null
        "SCRUB_HUD_TYPE_EDGE_HUD" -> Icons.Default.BorderBottom to null
        "SCRUB_HUD_TYPE_POPUP" -> Icons.AutoMirrored.Filled.ShortText to null
        "SCRUB_HUD_TYPE_BAR_PROGRESS" -> Icons.Default.HorizontalRule to null
        "DISPLAY_hudDropShadow" -> Icons.Default.Layers to Icons.Default.BarChart

        "DISPLAY_volumeAlwaysOn" -> Icons.Default.LockClock to null
        "DISPLAY_showStatusBar" -> Icons.Default.SignalCellular4Bar to null
        "DISPLAY_showActions" -> Icons.Default.Widgets to null
        "DISPLAY_keepScreenOn" -> Icons.Default.WbSunny to null
        "DISPLAY_immersiveMode" -> Icons.Default.Tv to null

        // Library & Auto
        "ACTION_SONG_PICKER" -> Icons.AutoMirrored.Filled.QueueMusic to null
        "ACTION_SELECT_ALBUM_VIEW" -> Icons.Default.Album to null
        "ACTION_SELECT_ARTIST_VIEW" -> Icons.Default.Person to null
        "ACTION_SHOW_QUEUE" -> Icons.AutoMirrored.Filled.PlaylistPlay to null
        "ACTION_EDIT_TAGS", "ACTION_EDIT_TRACK_TAGS", "ACTION_EDIT_ALBUM_TAGS" -> Icons.Default.Edit to Icons.Default.LocalOffer
        "ACTION_SHARE_TUNES", "ACTION_SHARE_TRACK_TEXT", "ACTION_SHARE_TRACK_FILE",
        "ACTION_SHARE_ALBUM_TEXT", "ACTION_SHARE_ALBUM_FILES" -> Icons.Default.Share to null
        "ACTION_ALBUM_CROSSFEED" -> Icons.Default.Tune to null
        "ACTION_DUPLICATE_TRACK_IDENTIFIER" -> Icons.Default.ContentCopy to Icons.Default.MusicNote
        "LIBRARY_autoRescan" -> Icons.Default.Sync to null
        "LIBRARY_gpsVolume" -> Icons.Default.Speed to null
        "LIBRARY_pickerAlphabetBarOnLeft" -> Icons.AutoMirrored.Filled.Sort to Icons.AutoMirrored.Filled.FormatAlignLeft

        // Playback & Denoise / Normalization
        "DENOISE_FILTER_OFF" -> Icons.AutoMirrored.Filled.VolumeOff to null
        "DENOISE_FILTER_LIBSPECBLEACH" -> Icons.Default.GraphicEq to null
        "DENOISE_FILTER_AUDIO_DENOISE" -> Icons.Default.SurroundSound to null
        "DENOISE_FILTER_WEBRTC" -> Icons.Default.NoiseAware to null
        "DENOISE_DAMPENING_INTENSITY" -> Icons.Default.Equalizer to null

        "NORMALIZATION_MODE_OFF" -> Icons.AutoMirrored.Filled.VolumeOff to null
        "NORMALIZATION_MODE_ALBUM" -> Icons.AutoMirrored.Filled.VolumeUp to Icons.Default.Album
        "NORMALIZATION_MODE_TRACK" -> Icons.AutoMirrored.Filled.VolumeUp to Icons.Default.MusicNote

        "ACTION_TOGGLE_REPEAT" -> Icons.Default.Repeat to null
        "ACTION_REPEAT_OFF" -> Icons.Default.Repeat to null
        "ACTION_REPEAT_SONG" -> Icons.Default.RepeatOn to null
        "ACTION_REPEAT_ALBUM" -> Icons.Default.Repeat to Icons.Default.Album
        "ACTION_REPEAT_ARTIST" -> Icons.Default.Repeat to Icons.Default.Person
        "ACTION_REPEAT_GENRE" -> Icons.Default.Repeat to Icons.Default.MusicNote
        "ACTION_REPEAT_FOLDER" -> Icons.Default.Repeat to Icons.Default.Folder
        "ACTION_TOGGLE_SHUFFLE" -> Icons.Default.Shuffle to null
        "ACTION_SHUFFLE_OFF" -> Icons.Default.Shuffle to null
        "ACTION_SHUFFLE_SONGS" -> Icons.Default.Shuffle to Icons.Default.MusicNote
        "ACTION_SHUFFLE_ALBUMS" -> Icons.Default.Shuffle to Icons.Default.Album
        "ACTION_SHUFFLE_ALL_SONGS" -> Icons.Default.Shuffle to Icons.Default.MusicNote
        "ACTION_PLAY_CURRENT_ARTIST" -> Icons.Default.PlayArrow to Icons.Default.Person
        "ACTION_PLAY_CURRENT_ALBUM" -> Icons.Default.PlayArrow to Icons.Default.Album

        // App, Settings & Traveling Mode
        "ACTION_MENU" -> Icons.Default.Settings to null
        "ACTION_SHOW_QUICK_START" -> Icons.AutoMirrored.Filled.Help to null
        "ACTION_SELECT_PROFILE" -> Icons.Default.AccountCircle to null

        "AUTO_drivingMode" -> Icons.Default.DirectionsCar to null
        "AUTO_autoEnableDrivingMode" -> Icons.Default.TimeToLeave to null
        "AUTO_speedVolume" -> Icons.Default.CarRental to null
        "AUTO_ambientNoise" -> Icons.AutoMirrored.Filled.VolumeUp to null

        else -> Icons.Default.Tune to null
    }
}

@Composable
fun RepeatModeIcon(
    repeatMode: RepeatMode,
    tint: Color,
    iconSize: Dp
) {
    Box(
        modifier = Modifier.size(iconSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Repeat,
            contentDescription = repeatMode.displayName,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )

        val centerIconSize = iconSize * 0.38f
        val badgeSize = iconSize * 0.48f

        if (repeatMode != RepeatMode.OFF) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = tint,
                modifier = Modifier.size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when (repeatMode) {
                        RepeatMode.SONG -> {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(centerIconSize)
                            )
                        }
                        RepeatMode.ALBUM -> {
                            Icon(
                                imageVector = Icons.Default.Album,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(centerIconSize)
                            )
                        }
                        RepeatMode.ARTIST -> {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(centerIconSize)
                            )
                        }
                        RepeatMode.GENRE -> {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_tuning_fork),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(centerIconSize)
                            )
                        }
                        RepeatMode.FOLDER -> {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(centerIconSize)
                            )
                        }
                        RepeatMode.OFF -> {}
                    }
                }
            }
        }
    }
}

@Composable
fun ShuffleModeIcon(
    shuffleMode: ShuffleMode,
    tint: Color,
    iconSize: Dp
) {
    Box(
        modifier = Modifier.size(iconSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Shuffle,
            contentDescription = shuffleMode.displayName,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )

        val centerIconSize = iconSize * 0.38f
        val badgeSize = iconSize * 0.48f

        when (shuffleMode) {
            ShuffleMode.SONGS -> {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = tint,
                    modifier = Modifier.size(badgeSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(centerIconSize)
                        )
                    }
                }
            }
            ShuffleMode.ALBUMS -> {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = tint,
                    modifier = Modifier.size(badgeSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Album,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(centerIconSize)
                        )
                    }
                }
            }
            ShuffleMode.OFF -> {}
        }
    }
}

private fun getActionAlpha(
    action: GestureAction,
    repeatMode: RepeatMode,
    shuffleMode: ShuffleMode,
    isPlaying: Boolean,
    drivingModeEnabled: Boolean = false
): Float {
    return when (action) {
        GestureAction.TOGGLE_REPEAT -> if (repeatMode != RepeatMode.OFF) 1.0f else 0.45f
        GestureAction.TOGGLE_SHUFFLE -> if (shuffleMode != ShuffleMode.OFF) 1.0f else 0.45f
        GestureAction.TOGGLE_DRIVING_MODE -> if (drivingModeEnabled) 1.0f else 0.45f
        GestureAction.PLAY -> if (isPlaying) 1.0f else 0.55f
        GestureAction.PAUSE -> if (!isPlaying) 1.0f else 0.55f
        GestureAction.PLAY_PAUSE -> if (isPlaying) 1.0f else 0.55f
        else -> 1.0f
    }
}

@Composable
fun CrossfeedHeadphonesIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    iconSize: Dp = 28.dp
) {
    Canvas(
        modifier = modifier.size(iconSize)
    ) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.075f).coerceAtLeast(1.5f)

        // 1. Headband Arc
        val headbandTop = h * 0.08f
        val headbandLeft = w * 0.17f
        val headbandSize = w * 0.66f
        drawArc(
            color = tint,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(headbandLeft, headbandTop),
            size = Size(headbandSize, headbandSize),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Headband stems connecting to earcups
        val stemW = w * 0.06f
        val stemH = h * 0.10f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.35f),
            size = Size(stemW, stemH),
            cornerRadius = CornerRadius(w * 0.02f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.76f, h * 0.35f),
            size = Size(stemW, stemH),
            cornerRadius = CornerRadius(w * 0.02f)
        )

        // 2. Earcups (Left and Right Cans)
        val canW = w * 0.15f
        val canH = h * 0.42f
        val canRadius = CornerRadius(w * 0.05f)

        // Left Can
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.11f, h * 0.42f),
            size = Size(canW, canH),
            cornerRadius = canRadius
        )
        // Left Earpad Cushion Detail
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.23f, h * 0.47f),
            size = Size(w * 0.04f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.02f)
        )

        // Right Can
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.74f, h * 0.42f),
            size = Size(canW, canH),
            cornerRadius = canRadius
        )
        // Right Earpad Cushion Detail
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.73f, h * 0.47f),
            size = Size(w * 0.04f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.02f)
        )

        // 3. Crossed Audio Waves between the cans
        val waveStrokeW = (w * 0.065f).coerceAtLeast(1.2f)
        val amp = w * 0.055f

        val wave1Start = Offset(w * 0.31f, h * 0.46f)
        val wave1End = Offset(w * 0.69f, h * 0.78f)
        val wave1Path = buildCrossedWavePath(wave1Start, wave1End, cycles = 1.5f, amplitude = amp)

        val wave2Start = Offset(w * 0.31f, h * 0.78f)
        val wave2End = Offset(w * 0.69f, h * 0.46f)
        val wave2Path = buildCrossedWavePath(wave2Start, wave2End, cycles = 1.5f, amplitude = amp)

        drawPath(
            path = wave1Path,
            color = tint,
            style = Stroke(width = waveStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawPath(
            path = wave2Path,
            color = tint,
            style = Stroke(width = waveStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun buildCrossedWavePath(
    start: Offset,
    end: Offset,
    cycles: Float = 1.5f,
    amplitude: Float,
    steps: Int = 30
): Path {
    val path = Path()
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx, dy)
    if (len == 0f) return path

    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux

    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val currentDist = t * len
        val basePx = start.x + ux * currentDist
        val basePy = start.y + uy * currentDist

        val waveOffset = kotlin.math.sin(t * 2f * Math.PI.toFloat() * cycles) * amplitude
        val x = basePx + px * waveOffset
        val y = basePy + py * waveOffset

        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    return path
}
