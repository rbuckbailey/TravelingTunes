package com.travelingtunes.app.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.travelingtunes.app.core.model.ConfigOption
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.core.model.RadialMenuStyle
import com.travelingtunes.app.core.model.RepeatMode
import com.travelingtunes.app.core.model.ShuffleMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class RadialSlotItem(
    val action: GestureAction,
    val optionKey: String?,
    val originalIndex: Int
)

/**
 * Calculates the shortest angular distance in radians between two angles, in [0, PI].
 */
fun shortestAngleDiff(angle1: Float, angle2: Float): Float {
    var diff = angle1 - angle2
    while (diff < -PI.toFloat()) diff += (2 * PI).toFloat()
    while (diff > PI.toFloat()) diff -= (2 * PI).toFloat()
    return abs(diff)
}

fun getItemAngle(
    index: Int,
    numActions: Int,
    effectiveStyle: RadialMenuStyle,
    fanCenterAngleRad: Float,
    arcSpanRad: Float
): Float {
    return when (effectiveStyle) {
        RadialMenuStyle.RADIAL -> {
            ((2 * PI * index) / numActions - (PI / 2)).toFloat()
        }
        RadialMenuStyle.FAN -> {
            if (numActions <= 1) {
                fanCenterAngleRad
            } else {
                val startAngle = fanCenterAngleRad - arcSpanRad / 2f
                startAngle + (index * arcSpanRad / (numActions - 1))
            }
        }
        RadialMenuStyle.LIST -> 0f
    }
}

fun calculateRadialSelection(
    centerOffset: Offset,
    touchOffset: Offset,
    actions: List<GestureAction>,
    otherOptionKeys: List<String?> = emptyList(),
    menuStyle: RadialMenuStyle = RadialMenuStyle.FAN,
    screenWidthPx: Float,
    screenHeightPx: Float,
    densityDp: Float
): RadialSlotItem? {
    val displayItems = actions.mapIndexed { idx, act -> RadialSlotItem(act, otherOptionKeys.getOrNull(idx), idx) }
        .filter { it.action != GestureAction.UNASSIGNED }
        .take(12)

    if (displayItems.isEmpty()) return null
    val numActions = displayItems.size

    val itemDiameterDp = 42f
    val itemRadiusDp = itemDiameterDp / 2f
    val minPaddingDp = itemDiameterDp * 0.20f
    val minCenterDistanceDp = itemDiameterDp + minPaddingDp
    val centerDiskSizeDp = 64f
    val minRadiusDp = (centerDiskSizeDp / 2f) + itemRadiusDp + 4f

    val hasOffset = centerOffset.isSpecified && centerOffset != Offset.Unspecified && centerOffset != Offset.Zero
    val rawX = if (hasOffset) centerOffset.x else screenWidthPx / 2f
    val rawY = if (hasOffset) centerOffset.y else screenHeightPx / 2f

    val isTop = rawY < screenHeightPx * 0.28f
    val isBottom = rawY > screenHeightPx * 0.72f
    val isLeft = rawX < screenWidthPx * 0.28f
    val isRight = rawX > screenWidthPx * 0.72f
    val isCorner = (isTop || isBottom) && (isLeft || isRight)

    val fanCenterAngleRad: Float = when {
        isTop && isLeft -> (PI / 4).toFloat()
        isTop && isRight -> (3 * PI / 4).toFloat()
        isBottom && isLeft -> (-PI / 4).toFloat()
        isBottom && isRight -> (-3 * PI / 4).toFloat()
        isTop -> (PI / 2).toFloat()
        isBottom -> (-PI / 2).toFloat()
        isLeft -> 0f
        isRight -> PI.toFloat()
        else -> atan2(screenHeightPx / 2f - rawY, screenWidthPx / 2f - rawX)
    }

    val arcSpanRad: Float = when {
        isCorner -> (PI * 0.60f).toFloat()
        isTop || isBottom || isLeft || isRight -> (PI * 0.80f).toFloat()
        else -> PI.toFloat()
    }

    val radialRadiusDp = if (numActions <= 1) minRadiusDp else {
        val sinHalfAngle = sin(PI / numActions).toFloat()
        val rCalc = minCenterDistanceDp / (2f * sinHalfAngle)
        maxOf(minRadiusDp, rCalc)
    }

    val radialRadiusPx = radialRadiusDp * densityDp
    val itemRadiusPx = itemRadiusDp * densityDp
    val totalRadialRadiusPx = radialRadiusPx + itemRadiusPx + 6f * densityDp

    val fitsFullCircle = (rawX >= totalRadialRadiusPx) &&
            (rawX <= screenWidthPx - totalRadialRadiusPx) &&
            (rawY >= totalRadialRadiusPx) &&
            (rawY <= screenHeightPx - totalRadialRadiusPx)

    val effectiveStyle = when {
        menuStyle == RadialMenuStyle.LIST -> RadialMenuStyle.LIST
        menuStyle == RadialMenuStyle.RADIAL -> RadialMenuStyle.RADIAL
        fitsFullCircle -> RadialMenuStyle.RADIAL
        else -> RadialMenuStyle.FAN
    }

    val pushOffsetDp = if (isCorner) 16f else if (isTop || isBottom || isLeft || isRight) 12f else 0f
    val pushPx = pushOffsetDp * densityDp

    val shiftedRawX = rawX + pushPx * cos(fanCenterAngleRad)
    val shiftedRawY = rawY + pushPx * sin(fanCenterAngleRad)
    val marginPx = 32f * densityDp

    val menuCenterX = if (effectiveStyle == RadialMenuStyle.RADIAL) {
        rawX.coerceIn(totalRadialRadiusPx, screenWidthPx - totalRadialRadiusPx)
    } else {
        shiftedRawX.coerceIn(marginPx, screenWidthPx - marginPx)
    }

    val menuCenterY = if (effectiveStyle == RadialMenuStyle.RADIAL) {
        rawY.coerceIn(totalRadialRadiusPx, screenHeightPx - totalRadialRadiusPx)
    } else {
        shiftedRawY.coerceIn(marginPx, screenHeightPx - marginPx)
    }

    val dx = touchOffset.x - menuCenterX
    val dy = touchOffset.y - menuCenterY
    val dist = hypot(dx, dy)
    val deadZonePx = 16f * densityDp

    if (dist <= deadZonePx) return null

    if (effectiveStyle == RadialMenuStyle.LIST) {
        val itemHeightPx = 48f * densityDp
        val startY = menuCenterY - (numActions * itemHeightPx) / 2f
        val relativeY = touchOffset.y - startY
        val bestIndex = (relativeY / itemHeightPx).toInt().coerceIn(0, numActions - 1)
        return displayItems.getOrNull(bestIndex)
    } else {
        val touchAngle = atan2(dy, dx)
        var minDiff = Float.MAX_VALUE
        var bestIndex = 0

        for (i in 0 until numActions) {
            val itemAngle = getItemAngle(i, numActions, effectiveStyle, fanCenterAngleRad, arcSpanRad)
            val diff = shortestAngleDiff(itemAngle, touchAngle)
            if (diff < minDiff) {
                minDiff = diff
                bestIndex = i
            }
        }
        return displayItems.getOrNull(bestIndex)
    }
}

@Composable
fun RadialMenuOverlay(
    centerOffset: Offset,
    actions: List<GestureAction>,
    otherOptionKeys: List<String?> = emptyList(),
    dragOffset: Offset? = null,
    menuStyle: RadialMenuStyle = RadialMenuStyle.FAN,
    repeatMode: RepeatMode = RepeatMode.OFF,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    isPlaying: Boolean = false,
    onSelectedActionChanged: (GestureAction?) -> Unit = {},
    onSelectedIndexChanged: (Int?) -> Unit = {},
    onSelectAction: (GestureAction, Int, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val displayItems = remember(actions, otherOptionKeys) {
        actions.mapIndexed { idx, act -> RadialSlotItem(act, otherOptionKeys.getOrNull(idx), idx) }
            .filter { it.action != GestureAction.UNASSIGNED }
            .take(12)
    }

    if (displayItems.isEmpty()) {
        onDismiss()
        return
    }
    val numActions = displayItems.size
    val density = LocalDensity.current

    val itemSize = 42.dp
    val itemDiameterDp = itemSize.value
    val itemRadiusDp = itemDiameterDp / 2f
    val minPaddingDp = itemDiameterDp * 0.20f
    val minCenterDistanceDp = itemDiameterDp + minPaddingDp

    val centerDiskSize = 64.dp
    val minRadiusDp = (centerDiskSize.value / 2f) + itemRadiusDp + 4f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
    ) {
        val screenWidthPx = with(density) { this@BoxWithConstraints.maxWidth.toPx() }
        val screenHeightPx = with(density) { this@BoxWithConstraints.maxHeight.toPx() }

        val hasOffset = centerOffset.isSpecified && centerOffset != Offset.Unspecified && centerOffset != Offset.Zero
        val rawX = if (hasOffset) centerOffset.x else screenWidthPx / 2f
        val rawY = if (hasOffset) centerOffset.y else screenHeightPx / 2f

        val isTop = rawY < screenHeightPx * 0.28f
        val isBottom = rawY > screenHeightPx * 0.72f
        val isLeft = rawX < screenWidthPx * 0.28f
        val isRight = rawX > screenWidthPx * 0.72f
        val isCorner = (isTop || isBottom) && (isLeft || isRight)

        val fanCenterAngleRad: Float = when {
            isTop && isLeft -> (PI / 4).toFloat()
            isTop && isRight -> (3 * PI / 4).toFloat()
            isBottom && isLeft -> (-PI / 4).toFloat()
            isBottom && isRight -> (-3 * PI / 4).toFloat()
            isTop -> (PI / 2).toFloat()
            isBottom -> (-PI / 2).toFloat()
            isLeft -> 0f
            isRight -> PI.toFloat()
            else -> atan2(screenHeightPx / 2f - rawY, screenWidthPx / 2f - rawX)
        }

        val arcSpanRad: Float = when {
            isCorner -> (PI * 0.60f).toFloat()
            isTop || isBottom || isLeft || isRight -> (PI * 0.80f).toFloat()
            else -> PI.toFloat()
        }

        val radialRadiusDp = if (numActions <= 1) minRadiusDp.dp else {
            val sinHalfAngle = sin(PI / numActions).toFloat()
            val rCalc = minCenterDistanceDp / (2f * sinHalfAngle)
            maxOf(minRadiusDp, rCalc).dp
        }

        val radialRadiusPx = with(density) { radialRadiusDp.toPx() }
        val itemRadiusPx = with(density) { itemRadiusDp.dp.toPx() }
        val totalRadialRadiusPx = radialRadiusPx + itemRadiusPx + with(density) { 6.dp.toPx() }

        val fitsFullCircle = (rawX >= totalRadialRadiusPx) &&
                (rawX <= screenWidthPx - totalRadialRadiusPx) &&
                (rawY >= totalRadialRadiusPx) &&
                (rawY <= screenHeightPx - totalRadialRadiusPx)

        val effectiveStyle = when {
            menuStyle == RadialMenuStyle.LIST -> RadialMenuStyle.LIST
            menuStyle == RadialMenuStyle.RADIAL -> RadialMenuStyle.RADIAL
            fitsFullCircle -> RadialMenuStyle.RADIAL
            else -> RadialMenuStyle.FAN
        }

        val fanUncrowdedRadiusDp = if (numActions <= 1) minRadiusDp.dp else {
            val stepAngleRad = arcSpanRad / (numActions - 1)
            val sinHalfStep = sin(stepAngleRad / 2f).toFloat()
            val rCalc = if (sinHalfStep > 0f) minCenterDistanceDp / (2f * sinHalfStep) else minRadiusDp
            maxOf(minRadiusDp, rCalc).dp
        }

        val requiredRadiusDp = when (effectiveStyle) {
            RadialMenuStyle.LIST -> minRadiusDp.dp
            RadialMenuStyle.RADIAL -> radialRadiusDp
            RadialMenuStyle.FAN -> fanUncrowdedRadiusDp
        }

        val radiusPx = with(density) { requiredRadiusDp.toPx() }

        val pushOffsetDp = if (isCorner) 16.dp else if (isTop || isBottom || isLeft || isRight) 12.dp else 0.dp
        val pushPx = with(density) { pushOffsetDp.toPx() }

        val shiftedRawX = rawX + pushPx * cos(fanCenterAngleRad)
        val shiftedRawY = rawY + pushPx * sin(fanCenterAngleRad)

        val marginPx = with(density) { 32.dp.toPx() }

        val menuCenterX = if (effectiveStyle == RadialMenuStyle.RADIAL) {
            rawX.coerceIn(totalRadialRadiusPx, screenWidthPx - totalRadialRadiusPx)
        } else {
            shiftedRawX.coerceIn(marginPx, screenWidthPx - marginPx)
        }

        val menuCenterY = if (effectiveStyle == RadialMenuStyle.RADIAL) {
            rawY.coerceIn(totalRadialRadiusPx, screenHeightPx - totalRadialRadiusPx)
        } else {
            shiftedRawY.coerceIn(marginPx, screenHeightPx - marginPx)
        }

        var selectedDisplayIndex by remember { mutableStateOf<Int?>(null) }

        fun updateSelection(touchPx: Offset) {
            val selectedItem = calculateRadialSelection(
                centerOffset = centerOffset,
                touchOffset = touchPx,
                actions = actions,
                otherOptionKeys = otherOptionKeys,
                menuStyle = menuStyle,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                densityDp = density.density
            )
            selectedDisplayIndex = if (selectedItem != null) {
                displayItems.indexOfFirst { it.originalIndex == selectedItem.originalIndex }.takeIf { it >= 0 }
            } else null
        }

        LaunchedEffect(dragOffset) {
            val offset = dragOffset
            if (offset != null && offset.isSpecified && offset != Offset.Unspecified) {
                updateSelection(offset)
            }
        }

        LaunchedEffect(selectedDisplayIndex) {
            val item = selectedDisplayIndex?.let { displayItems.getOrNull(it) }
            onSelectedActionChanged(item?.action)
            onSelectedIndexChanged(item?.originalIndex)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startPos = firstDown.position
                        var maxDragDist = 0f

                        updateSelection(startPos)

                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.filter { it.pressed }

                            if (activePointers.isNotEmpty()) {
                                val currentPointer = activePointers.first()
                                val currentPos = currentPointer.position
                                val distFromStart = hypot(currentPos.x - startPos.x, currentPos.y - startPos.y)
                                if (distFromStart > maxDragDist) maxDragDist = distFromStart

                                updateSelection(currentPos)
                                currentPointer.consume()
                            } else {
                                val dragThresholdPx = with(density) { 18.dp.toPx() }
                                val selIdx = selectedDisplayIndex
                                val item = selIdx?.let { displayItems.getOrNull(it) }
                                if (maxDragDist > dragThresholdPx && item != null) {
                                    onSelectAction(item.action, item.originalIndex, item.optionKey)
                                }
                                break
                            }
                        }
                    }
                }
        ) {
            val selectedItem = selectedDisplayIndex?.let { displayItems.getOrNull(it) }
            val selectedAction = selectedItem?.action

            if (effectiveStyle == RadialMenuStyle.LIST) {
                val itemHeightDp = 48.dp
                val listWidthDp = 220.dp
                val startYPx = menuCenterY - with(density) { (numActions * itemHeightDp.toPx()) / 2f }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (menuCenterX - with(density) { (listWidthDp / 2).toPx() }).roundToInt(),
                                startYPx.roundToInt()
                            )
                        }
                        .width(listWidthDp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        displayItems.forEachIndexed { i, item ->
                            val action = item.action
                            val optionKey = item.optionKey
                            val isHighlighted = selectedDisplayIndex == i
                            val isRepeatActive = action == GestureAction.TOGGLE_REPEAT && repeatMode != RepeatMode.OFF
                            val isShuffleActive = action == GestureAction.TOGGLE_SHUFFLE && shuffleMode != ShuffleMode.OFF
                            val isActiveControl = isRepeatActive || isShuffleActive

                            val itemBg = when {
                                isHighlighted -> MaterialTheme.colorScheme.primaryContainer
                                isActiveControl -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val itemTextColor = when {
                                isHighlighted -> MaterialTheme.colorScheme.onPrimaryContainer
                                isActiveControl -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val itemTint = when {
                                isHighlighted -> MaterialTheme.colorScheme.primary
                                isActiveControl -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                modifier = Modifier
                                    .scale(if (isHighlighted) 1.05f else 1.0f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(
                                        width = if (isHighlighted) 2.5.dp else 1.dp,
                                        color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(24.dp)
                                    )
                                    .clickable {
                                        onSelectAction(action, item.originalIndex, optionKey)
                                    },
                                color = itemBg,
                                tonalElevation = if (isHighlighted) 8.dp else 2.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .fillMaxSize()
                                ) {
                                    ActionIcon(
                                        action = action,
                                        optionKey = optionKey,
                                        repeatMode = repeatMode,
                                        shuffleMode = shuffleMode,
                                        isPlaying = isPlaying,
                                        tint = itemTint,
                                        iconSize = 22.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    val itemTitle = if (action == GestureAction.OTHER_OPTION) {
                                        if (!optionKey.isNullOrBlank()) {
                                            ConfigOption.findByKey(optionKey)?.title ?: action.displayName
                                        } else action.displayName
                                    } else {
                                        action.displayName
                                    }
                                    Text(
                                        text = itemTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = itemTextColor,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (menuCenterX - with(density) { (centerDiskSize / 2).toPx() }).roundToInt(),
                                (menuCenterY - with(density) { (centerDiskSize / 2).toPx() }).roundToInt()
                            )
                        }
                        .size(centerDiskSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                        .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        val centerText = if (selectedItem != null && selectedAction == GestureAction.OTHER_OPTION) {
                            val optKey = selectedItem.optionKey
                            if (!optKey.isNullOrBlank()) {
                                ConfigOption.findByKey(optKey)?.title ?: "Other Option"
                            } else "Other Option"
                        } else {
                            selectedAction?.displayName ?: if (effectiveStyle == RadialMenuStyle.FAN) "Fan Menu" else "Radial Menu"
                        }
                        Text(
                            text = centerText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            fontSize = if (selectedAction != null) 11.sp else 10.sp
                        )
                    }
                }

                displayItems.forEachIndexed { i, item ->
                    val action = item.action
                    val optionKey = item.optionKey
                    val itemAngle = getItemAngle(i, numActions, effectiveStyle, fanCenterAngleRad, arcSpanRad)
                    val rawItemX = menuCenterX + radiusPx * cos(itemAngle)
                    val rawItemY = menuCenterY + radiusPx * sin(itemAngle)
                    val edgePaddingPx = with(density) { 28.dp.toPx() }
                    val itemX = rawItemX.coerceIn(edgePaddingPx, screenWidthPx - edgePaddingPx)
                    val itemY = rawItemY.coerceIn(edgePaddingPx, screenHeightPx - edgePaddingPx)

                    val isHighlighted = selectedDisplayIndex == i

                    val (scale, alpha) = if (selectedDisplayIndex == null) {
                        1.0f to 1.0f
                    } else {
                        val selAngle = getItemAngle(selectedDisplayIndex ?: 0, numActions, effectiveStyle, fanCenterAngleRad, arcSpanRad)
                        val rotDist = shortestAngleDiff(itemAngle, selAngle)
                        val normDist = (rotDist / PI.toFloat()).coerceIn(0f, 1f)

                        if (isHighlighted) {
                            1.45f to 1.0f
                        } else {
                            val calculatedScale = (1.0f - 0.35f * normDist).coerceIn(0.6f, 1.0f)
                            val calculatedAlpha = (1.0f - 0.65f * normDist).coerceIn(0.35f, 1.0f)
                            calculatedScale to calculatedAlpha
                        }
                    }

                    val itemSize = 46.dp

                    val isRepeatActive = action == GestureAction.TOGGLE_REPEAT && repeatMode != RepeatMode.OFF
                    val isShuffleActive = action == GestureAction.TOGGLE_SHUFFLE && shuffleMode != ShuffleMode.OFF
                    val isActiveControl = isRepeatActive || isShuffleActive

                    val itemBg = when {
                        isHighlighted -> MaterialTheme.colorScheme.primaryContainer
                        isActiveControl -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val itemTint = when {
                        isHighlighted -> MaterialTheme.colorScheme.primary
                        isActiveControl -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (itemX - with(density) { (itemSize / 2).toPx() }).roundToInt(),
                                    (itemY - with(density) { (itemSize / 2).toPx() }).roundToInt()
                                )
                            }
                            .scale(scale)
                            .alpha(alpha)
                            .size(itemSize)
                            .clip(CircleShape)
                            .background(itemBg)
                            .border(
                                width = if (isHighlighted || isActiveControl) 2.5.dp else 1.dp,
                                color = if (isHighlighted) MaterialTheme.colorScheme.primary else if (isActiveControl) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                            .clickable {
                                onSelectAction(action, item.originalIndex, optionKey)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ActionIcon(
                            action = action,
                            optionKey = optionKey,
                            repeatMode = repeatMode,
                            shuffleMode = shuffleMode,
                            isPlaying = isPlaying,
                            tint = itemTint,
                            iconSize = 24.dp
                        )
                    }
                }
            }
        }
    }
}
