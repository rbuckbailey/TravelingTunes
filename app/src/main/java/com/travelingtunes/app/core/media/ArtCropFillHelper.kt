package com.travelingtunes.app.core.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

enum class ArtAlignmentPosition(val displayName: String, val row: Int, val col: Int) {
    TOP_LEFT("Top Left", 0, 0),
    TOP_CENTER("Top Center", 0, 1),
    TOP_RIGHT("Top Right", 0, 2),
    CENTER_LEFT("Center Left", 1, 0),
    CENTER("Center", 1, 1),
    CENTER_RIGHT("Center Right", 1, 2),
    BOTTOM_LEFT("Bottom Left", 2, 0),
    BOTTOM_CENTER("Bottom Center", 2, 1),
    BOTTOM_RIGHT("Bottom Right", 2, 2);

    companion object {
        fun fromRowCol(row: Int, col: Int): ArtAlignmentPosition {
            return entries.find { it.row == row && it.col == col } ?: CENTER
        }
    }
}

enum class ArtCropFillMode(val displayName: String, val description: String) {
    CROP("Crop to Fit", "Crops image to a square using alignment anchor"),
    FILL("Solid Fill", "Pads space with solid theme background color"),
    STRETCH("Stretch Edges", "Fills margins by stretching art outer edge pixels"),
    ECHO("Echo Art", "Pads space with cascading echoing layers of artwork"),
    BLUR("Blurred Art", "Pads space with a blurred artwork background")
}

data class SurfaceContainer(
    val width: Int = 0,
    val height: Int = 0,
    val dpi: Int = 0
)

data class CarContext(
    val configuration: android.content.res.Configuration? = null,
    val surfaceContainer: SurfaceContainer? = null
)

enum class AutoPanelType {
    FULL_LANDSCAPE,
    SMALL_PORTRAIT,
    SMALL_PORTRAIT_MAPS
}

enum class Edge {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM
}

object ArtCropFillHelper {

    fun isNonSquare(bitmap: Bitmap?): Boolean {
        if (bitmap == null) return false
        return bitmap.width != bitmap.height
    }

    fun isNonSquare(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        return width != height
    }

    fun sampleEdgeColor(
        original: Bitmap,
        edge: Edge,
        insetPx: Int = 3
    ): Int {
        if (original.isRecycled || original.width <= 0 || original.height <= 0) {
            return Color.BLACK
        }
        val origW = original.width
        val origH = original.height
        val safeInset = insetPx.coerceIn(0, Math.min(origW - 1, origH - 1) / 2)

        val (x, y) = when (edge) {
            Edge.LEFT -> safeInset to origH / 2
            Edge.RIGHT -> (origW - 1 - safeInset) to origH / 2
            Edge.TOP -> origW / 2 to safeInset
            Edge.BOTTOM -> origW / 2 to (origH - 1 - safeInset)
        }

        return try {
            original.getPixel(x, y)
        } catch (_: Exception) {
            Color.BLACK
        }
    }

    /**
     * Extracts a 1-pixel wide/tall slice from the specified edge of [original] by averaging
     * colors inward across a narrow strip (perpendicular to the edge), bypassing extreme outer
     * edge compression artifacts while maintaining crisp color transitions along the edge.
     */
    fun extractSmoothedEdgeSlice(
        original: Bitmap,
        edge: Edge,
        insetPx: Int = 2,
        stripWidth: Int = 2
    ): Bitmap {
        if (original.isRecycled || original.width <= 0 || original.height <= 0) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }

        val origW = original.width
        val origH = original.height
        val isVertical = (edge == Edge.LEFT || edge == Edge.RIGHT)

        val maxDim = if (isVertical) origW else origH
        val safeInset = insetPx.coerceIn(0, (maxDim - 1) / 2)
        val safeStrip = stripWidth.coerceIn(1, maxDim - safeInset)

        val sliceWidth = if (isVertical) 1 else origW
        val sliceHeight = if (isVertical) origH else 1

        val rawSlice = Bitmap.createBitmap(sliceWidth, sliceHeight, Bitmap.Config.ARGB_8888)

        if (isVertical) {
            val xStart = if (edge == Edge.LEFT) {
                safeInset
            } else {
                (origW - safeInset - safeStrip).coerceAtLeast(0)
            }
            val pixels = IntArray(safeStrip)
            for (y in 0 until origH) {
                original.getPixels(pixels, 0, safeStrip, xStart, y, safeStrip, 1)
                var sumA = 0
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (i in 0 until safeStrip) {
                    val p = pixels[i]
                    sumA += (p ushr 24) and 0xFF
                    sumR += (p ushr 16) and 0xFF
                    sumG += (p ushr 8) and 0xFF
                    sumB += p and 0xFF
                }
                val avgColor = ((sumA / safeStrip) shl 24) or
                        ((sumR / safeStrip) shl 16) or
                        ((sumG / safeStrip) shl 8) or
                        (sumB / safeStrip)
                rawSlice.setPixel(0, y, avgColor)
            }
        } else {
            val yStart = if (edge == Edge.TOP) {
                safeInset
            } else {
                (origH - safeInset - safeStrip).coerceAtLeast(0)
            }
            val pixels = IntArray(safeStrip)
            for (x in 0 until origW) {
                original.getPixels(pixels, 0, 1, x, yStart, 1, safeStrip)
                var sumA = 0
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (i in 0 until safeStrip) {
                    val p = pixels[i]
                    sumA += (p ushr 24) and 0xFF
                    sumR += (p ushr 16) and 0xFF
                    sumG += (p ushr 8) and 0xFF
                    sumB += p and 0xFF
                }
                val avgColor = ((sumA / safeStrip) shl 24) or
                        ((sumR / safeStrip) shl 16) or
                        ((sumG / safeStrip) shl 8) or
                        (sumB / safeStrip)
                rawSlice.setPixel(x, 0, avgColor)
            }
        }

        return rawSlice
    }

    fun processNonDestructiveSquare(
        original: Bitmap,
        mode: ArtCropFillMode,
        alignment: ArtAlignmentPosition,
        targetSize: Int = 800
    ): Bitmap {
        val origW = original.width
        val origH = original.height

        if (origW == origH) {
            return if (origW == targetSize) original else Bitmap.createScaledBitmap(original, targetSize, targetSize, true)
        }

        return when (mode) {
            ArtCropFillMode.CROP -> {
                val squareDim = Math.min(origW, origH)
                val cropX = when (alignment.col) {
                    0 -> 0
                    1 -> (origW - squareDim) / 2
                    else -> origW - squareDim
                }.coerceIn(0, Math.max(0, origW - squareDim))

                val cropY = when (alignment.row) {
                    0 -> 0
                    1 -> (origH - squareDim) / 2
                    else -> origH - squareDim
                }.coerceIn(0, Math.max(0, origH - squareDim))

                val cropped = Bitmap.createBitmap(original, cropX, cropY, squareDim, squareDim)
                Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
            }
            ArtCropFillMode.FILL -> {
                val squareDim = Math.max(origW, origH)
                val filledBitmap = Bitmap.createBitmap(squareDim, squareDim, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(filledBitmap)

                // Sample dominant / corner color for natural filling
                val cornerColor = try { original.getPixel(0, 0) } catch (_: Exception) { Color.BLACK }
                canvas.drawColor(cornerColor)

                val dstX = when (alignment.col) {
                    0 -> 0
                    1 -> (squareDim - origW) / 2
                    else -> squareDim - origW
                }.toFloat()

                val dstY = when (alignment.row) {
                    0 -> 0
                    1 -> (squareDim - origH) / 2
                    else -> squareDim - origH
                }.toFloat()

                canvas.drawBitmap(original, dstX, dstY, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                Bitmap.createScaledBitmap(filledBitmap, targetSize, targetSize, true)
            }
            ArtCropFillMode.STRETCH -> {
                val squareDim = Math.max(origW, origH)
                val stretchedBitmap = Bitmap.createBitmap(squareDim, squareDim, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(stretchedBitmap)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                val dstX = when (alignment.col) {
                    0 -> 0
                    1 -> (squareDim - origW) / 2
                    else -> squareDim - origW
                }

                val dstY = when (alignment.row) {
                    0 -> 0
                    1 -> (squareDim - origH) / 2
                    else -> squareDim - origH
                }

                // 1. Draw main original image at dstX, dstY
                canvas.drawBitmap(original, dstX.toFloat(), dstY.toFloat(), paint)

                // 2. Stretch top margin if dstY > 0
                if (dstY > 0) {
                    val topSlice = extractSmoothedEdgeSlice(original, Edge.TOP)
                    val srcRect = android.graphics.Rect(0, 0, topSlice.width, topSlice.height)
                    val dstRect = android.graphics.Rect(dstX, 0, dstX + origW, dstY)
                    canvas.drawBitmap(topSlice, srcRect, dstRect, paint)
                    if (topSlice != original) topSlice.recycle()
                }

                // 3. Stretch bottom margin if dstY + origH < squareDim
                if (dstY + origH < squareDim) {
                    val bottomSlice = extractSmoothedEdgeSlice(original, Edge.BOTTOM)
                    val srcRect = android.graphics.Rect(0, 0, bottomSlice.width, bottomSlice.height)
                    val dstRect = android.graphics.Rect(dstX, dstY + origH, dstX + origW, squareDim)
                    canvas.drawBitmap(bottomSlice, srcRect, dstRect, paint)
                    if (bottomSlice != original) bottomSlice.recycle()
                }

                // 4. Stretch left margin if dstX > 0
                if (dstX > 0) {
                    val leftSlice = extractSmoothedEdgeSlice(original, Edge.LEFT)
                    val srcRect = android.graphics.Rect(0, 0, leftSlice.width, leftSlice.height)
                    val dstRect = android.graphics.Rect(0, dstY, dstX, dstY + origH)
                    canvas.drawBitmap(leftSlice, srcRect, dstRect, paint)
                    if (leftSlice != original) leftSlice.recycle()
                }

                // 5. Stretch right margin if dstX + origW < squareDim
                if (dstX + origW < squareDim) {
                    val rightSlice = extractSmoothedEdgeSlice(original, Edge.RIGHT)
                    val srcRect = android.graphics.Rect(0, 0, rightSlice.width, rightSlice.height)
                    val dstRect = android.graphics.Rect(dstX + origW, dstY, squareDim, dstY + origH)
                    canvas.drawBitmap(rightSlice, srcRect, dstRect, paint)
                    if (rightSlice != original) rightSlice.recycle()
                }

                // 6. Fill top-left, top-right, bottom-left, bottom-right corners if needed
                val cornerInsetX = 2.coerceIn(0, origW - 1)
                val cornerInsetY = 2.coerceIn(0, origH - 1)
                if (dstX > 0 && dstY > 0) {
                    val tlColor = try { original.getPixel(cornerInsetX, cornerInsetY) } catch (_: Exception) { Color.BLACK }
                    val p = Paint().apply { color = tlColor }
                    canvas.drawRect(0f, 0f, dstX.toFloat(), dstY.toFloat(), p)
                }
                if (dstX + origW < squareDim && dstY > 0) {
                    val trColor = try { original.getPixel(origW - 1 - cornerInsetX, cornerInsetY) } catch (_: Exception) { Color.BLACK }
                    val p = Paint().apply { color = trColor }
                    canvas.drawRect((dstX + origW).toFloat(), 0f, squareDim.toFloat(), dstY.toFloat(), p)
                }
                if (dstX > 0 && dstY + origH < squareDim) {
                    val blColor = try { original.getPixel(cornerInsetX, origH - 1 - cornerInsetY) } catch (_: Exception) { Color.BLACK }
                    val p = Paint().apply { color = blColor }
                    canvas.drawRect(0f, (dstY + origH).toFloat(), squareDim.toFloat(), squareDim.toFloat(), p)
                }
                if (dstX + origW < squareDim && dstY + origH < squareDim) {
                    val brColor = try { original.getPixel(origW - 1 - cornerInsetX, origH - 1 - cornerInsetY) } catch (_: Exception) { Color.BLACK }
                    val p = Paint().apply { color = brColor }
                    canvas.drawRect((dstX + origW).toFloat(), (dstY + origH).toFloat(), squareDim.toFloat(), squareDim.toFloat(), p)
                }

                Bitmap.createScaledBitmap(stretchedBitmap, targetSize, targetSize, true)
            }
            ArtCropFillMode.BLUR, ArtCropFillMode.ECHO -> {
                val squareDim = Math.max(origW, origH)
                val blurredBitmap = Bitmap.createBitmap(squareDim, squareDim, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(blurredBitmap)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                val mini = Bitmap.createScaledBitmap(original, 24, 24, true)
                canvas.drawBitmap(mini, android.graphics.Rect(0, 0, 24, 24), android.graphics.Rect(0, 0, squareDim, squareDim), paint)

                val dstX = when (alignment.col) {
                    0 -> 0
                    1 -> (squareDim - origW) / 2
                    else -> squareDim - origW
                }.toFloat()

                val dstY = when (alignment.row) {
                    0 -> 0
                    1 -> (squareDim - origH) / 2
                    else -> squareDim - origH
                }.toFloat()

                canvas.drawBitmap(original, dstX, dstY, paint)
                Bitmap.createScaledBitmap(blurredBitmap, targetSize, targetSize, true)
            }
        }
    }

    fun calculateDynamicAutoRatio(
        width: Int = 0,
        height: Int = 0,
        sizeHintPx: Int = -1,
        hasMapsSuggestions: Boolean = false,
        userSettingRatio: Float = 0.80f,
        userMapsSettingRatio: Float = 0.60f,
        autoAdaptiveScaling: Boolean = true
    ): Pair<Float, ArtAlignmentPosition> {
        if (!autoAdaptiveScaling) {
            return if (hasMapsSuggestions) {
                Pair(userMapsSettingRatio.coerceIn(0.20f, 1.00f), ArtAlignmentPosition.BOTTOM_CENTER)
            } else {
                Pair(userSettingRatio.coerceIn(0.20f, 1.00f), ArtAlignmentPosition.CENTER)
            }
        }

        if (sizeHintPx > 360) {
            return Pair(0.95f, ArtAlignmentPosition.CENTER)
        }

        if (width > 0 && height > 0) {
            val aspectRatio = width.toFloat() / height.toFloat()
            // 1. Dedicated Artwork Box (Widescreen display or side-by-side tile: AR >= 1.25 or width >= 500)
            if (aspectRatio >= 1.25f || width >= 500) {
                return Pair(0.95f, ArtAlignmentPosition.CENTER)
            }

            // 2. Overlaid / Travel Suggestions Tile (Controls/title overlay bottom & suggestions card top)
            if (hasMapsSuggestions) {
                return Pair(userMapsSettingRatio.coerceIn(0.20f, 1.00f), ArtAlignmentPosition.BOTTOM_CENTER)
            }

            return when {
                aspectRatio < 0.90f -> Pair(0.70f, ArtAlignmentPosition.TOP_CENTER) // Narrow vertical tile
                height in 1..340 -> Pair(0.75f, ArtAlignmentPosition.TOP_CENTER)   // Short tile (controls overlay bottom 25%)
                height in 341..480 -> Pair(0.82f, ArtAlignmentPosition.CENTER)      // Medium tile
                else -> Pair(userSettingRatio.coerceIn(0.20f, 1.00f), ArtAlignmentPosition.CENTER) // Standard split-screen tile
            }
        }

        return if (hasMapsSuggestions) {
            Pair(userMapsSettingRatio.coerceIn(0.20f, 1.00f), ArtAlignmentPosition.BOTTOM_CENTER)
        } else {
            Pair(userSettingRatio.coerceIn(0.20f, 1.00f), ArtAlignmentPosition.CENTER)
        }
    }

    fun determineAutoPanelType(
        surfaceContainer: SurfaceContainer? = null,
        configuration: android.content.res.Configuration? = null,
        extras: android.os.Bundle? = null,
        connectionHints: android.os.Bundle? = null,
        hasMapsSuggestions: Boolean = false,
        safeZoneRatio: Float = 0.60f,
        smallPanelHeightThresholdPx: Int = 400
    ): AutoPanelType {
        val sizeHintPx = when {
            extras?.containsKey("android.media.extras.MEDIA_ART_SIZE_PIXELS") == true -> extras.getInt("android.media.extras.MEDIA_ART_SIZE_PIXELS")
            extras?.containsKey("android.media.extras.MEDIA_ART_SIZE_HINT_PX") == true -> extras.getInt("android.media.extras.MEDIA_ART_SIZE_HINT_PX")
            extras?.containsKey("EXTRA_MEDIA_ART_SIZE_HINT_PX") == true -> extras.getInt("EXTRA_MEDIA_ART_SIZE_HINT_PX")
            connectionHints?.containsKey("android.media.extras.MEDIA_ART_SIZE_PIXELS") == true -> connectionHints.getInt("android.media.extras.MEDIA_ART_SIZE_PIXELS")
            connectionHints?.containsKey("android.media.extras.MEDIA_ART_SIZE_HINT_PX") == true -> connectionHints.getInt("android.media.extras.MEDIA_ART_SIZE_HINT_PX")
            connectionHints?.containsKey("EXTRA_MEDIA_ART_SIZE_HINT_PX") == true -> connectionHints.getInt("EXTRA_MEDIA_ART_SIZE_HINT_PX")
            else -> -1
        }

        if (sizeHintPx > 320) {
            return AutoPanelType.FULL_LANDSCAPE
        } else if (sizeHintPx in 1..320) {
            return if (hasMapsSuggestions) AutoPanelType.SMALL_PORTRAIT_MAPS else AutoPanelType.SMALL_PORTRAIT
        }

        if (surfaceContainer != null && surfaceContainer.width > 0 && surfaceContainer.height > 0) {
            val isLandscapeSurface = surfaceContainer.width >= surfaceContainer.height
            if (isLandscapeSurface) return AutoPanelType.FULL_LANDSCAPE

            val isMapsCutoff = hasMapsSuggestions || surfaceContainer.height < smallPanelHeightThresholdPx
            return if (isMapsCutoff) AutoPanelType.SMALL_PORTRAIT_MAPS else AutoPanelType.SMALL_PORTRAIT
        }

        if (configuration != null) {
            if (configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                return AutoPanelType.FULL_LANDSCAPE
            } else if (configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) {
                return if (hasMapsSuggestions) AutoPanelType.SMALL_PORTRAIT_MAPS else AutoPanelType.SMALL_PORTRAIT
            }
        }

        if (safeZoneRatio >= 0.95f) {
            return AutoPanelType.FULL_LANDSCAPE
        }

        return if (hasMapsSuggestions) AutoPanelType.SMALL_PORTRAIT_MAPS else AutoPanelType.SMALL_PORTRAIT
    }

    fun determineAutoPanelType(
        carContext: CarContext,
        hasMapsSuggestions: Boolean = false,
        smallPanelHeightThresholdPx: Int = 400
    ): AutoPanelType {
        return determineAutoPanelType(
            surfaceContainer = carContext.surfaceContainer,
            configuration = carContext.configuration,
            hasMapsSuggestions = hasMapsSuggestions,
            smallPanelHeightThresholdPx = smallPanelHeightThresholdPx
        )
    }

    fun determineAutoPanelType(
        width: Int,
        height: Int,
        orientation: Int = android.content.res.Configuration.ORIENTATION_UNDEFINED,
        hasMapsSuggestions: Boolean = false,
        smallPanelHeightThresholdPx: Int = 400
    ): AutoPanelType {
        val container = if (width > 0 && height > 0) SurfaceContainer(width, height) else null
        val config = if (orientation != android.content.res.Configuration.ORIENTATION_UNDEFINED) {
            android.content.res.Configuration().apply { this.orientation = orientation }
        } else null
        return determineAutoPanelType(
            surfaceContainer = container,
            configuration = config,
            hasMapsSuggestions = hasMapsSuggestions,
            smallPanelHeightThresholdPx = smallPanelHeightThresholdPx
        )
    }

    fun processAutoDashboardCanvas(
        original: Bitmap,
        mode: ArtCropFillMode = ArtCropFillMode.FILL,
        canvasDim: Int = 800,
        safeZoneRatio: Float = 0.60f,
        alignment: ArtAlignmentPosition = ArtAlignmentPosition.CENTER
    ): Bitmap {
        if (original.isRecycled || original.width <= 0 || original.height <= 0) {
            val fallback = Bitmap.createBitmap(canvasDim, canvasDim, Bitmap.Config.ARGB_8888)
            Canvas(fallback).drawColor(Color.BLACK)
            return fallback
        }
        return try {
            val origW = original.width
            val origH = original.height

            val canvasBitmap = Bitmap.createBitmap(canvasDim, canvasDim, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(canvasBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val effectiveRatio = safeZoneRatio.coerceIn(0.15f, 1.00f)
            val safeZoneDim = Math.round(canvasDim * effectiveRatio)

            val scale = safeZoneDim.toFloat() / Math.max(origW, origH)
            val scaledW = Math.round(origW * scale).coerceAtLeast(1)
            val scaledH = Math.round(origH * scale).coerceAtLeast(1)

            val dstX = when (alignment.col) {
                0 -> 0
                1 -> (canvasDim - scaledW) / 2
                else -> canvasDim - scaledW
            }

            val dstY = when (alignment.row) {
                0 -> 0
                1 -> (canvasDim - scaledH) / 2
                else -> canvasDim - scaledH
            }

            val scaledOriginal = Bitmap.createScaledBitmap(original, scaledW, scaledH, true)

            when (mode) {
                ArtCropFillMode.BLUR -> {
                    val mini = Bitmap.createScaledBitmap(original, 16, 16, true)
                    canvas.drawBitmap(mini, android.graphics.Rect(0, 0, 16, 16), android.graphics.Rect(0, 0, canvasDim, canvasDim), paint)
                    val tintPaint = Paint().apply { color = Color.argb(60, 0, 0, 0) }
                    canvas.drawRect(0f, 0f, canvasDim.toFloat(), canvasDim.toFloat(), tintPaint)
                    canvas.drawBitmap(scaledOriginal, dstX.toFloat(), dstY.toFloat(), paint)
                }
                ArtCropFillMode.STRETCH -> {
                    // 1. Draw main scaled image at dstX, dstY
                    canvas.drawBitmap(scaledOriginal, dstX.toFloat(), dstY.toFloat(), paint)

                    // 2. Stretch top margin if dstY > 0
                    if (dstY > 0) {
                        val topSlice = extractSmoothedEdgeSlice(original, Edge.TOP)
                        val srcRect = android.graphics.Rect(0, 0, topSlice.width, topSlice.height)
                        val dstRect = android.graphics.Rect(dstX, 0, dstX + scaledW, dstY)
                        canvas.drawBitmap(topSlice, srcRect, dstRect, paint)
                        if (topSlice != original) topSlice.recycle()
                    }

                    // 3. Stretch bottom margin if dstY + scaledH < canvasDim
                    if (dstY + scaledH < canvasDim) {
                        val bottomSlice = extractSmoothedEdgeSlice(original, Edge.BOTTOM)
                        val srcRect = android.graphics.Rect(0, 0, bottomSlice.width, bottomSlice.height)
                        val dstRect = android.graphics.Rect(dstX, dstY + scaledH, dstX + scaledW, canvasDim)
                        canvas.drawBitmap(bottomSlice, srcRect, dstRect, paint)
                        if (bottomSlice != original) bottomSlice.recycle()
                    }

                    // 4. Stretch left margin if dstX > 0
                    if (dstX > 0) {
                        val leftSlice = extractSmoothedEdgeSlice(original, Edge.LEFT)
                        val srcRect = android.graphics.Rect(0, 0, leftSlice.width, leftSlice.height)
                        val dstRect = android.graphics.Rect(0, dstY, dstX, dstY + scaledH)
                        canvas.drawBitmap(leftSlice, srcRect, dstRect, paint)
                        if (leftSlice != original) leftSlice.recycle()
                    }

                    // 5. Stretch right margin if dstX + scaledW < canvasDim
                    if (dstX + scaledW < canvasDim) {
                        val rightSlice = extractSmoothedEdgeSlice(original, Edge.RIGHT)
                        val srcRect = android.graphics.Rect(0, 0, rightSlice.width, rightSlice.height)
                        val dstRect = android.graphics.Rect(dstX + scaledW, dstY, canvasDim, dstY + scaledH)
                        canvas.drawBitmap(rightSlice, srcRect, dstRect, paint)
                        if (rightSlice != original) rightSlice.recycle()
                    }

                    // 6. Fill top-left, top-right, bottom-left, bottom-right corners if needed
                    val cornerInsetX = 2.coerceIn(0, origW - 1)
                    val cornerInsetY = 2.coerceIn(0, origH - 1)
                    if (dstX > 0 && dstY > 0) {
                        val tlColor = try { original.getPixel(cornerInsetX, cornerInsetY) } catch (_: Exception) { Color.BLACK }
                        val p = Paint().apply { color = tlColor }
                        canvas.drawRect(0f, 0f, dstX.toFloat(), dstY.toFloat(), p)
                    }
                    if (dstX + scaledW < canvasDim && dstY > 0) {
                        val trColor = try { original.getPixel(origW - 1 - cornerInsetX, cornerInsetY) } catch (_: Exception) { Color.BLACK }
                        val p = Paint().apply { color = trColor }
                        canvas.drawRect((dstX + scaledW).toFloat(), 0f, canvasDim.toFloat(), dstY.toFloat(), p)
                    }
                    if (dstX > 0 && dstY + scaledH < canvasDim) {
                        val blColor = try { original.getPixel(cornerInsetX, origH - 1 - cornerInsetY) } catch (_: Exception) { Color.BLACK }
                        val p = Paint().apply { color = blColor }
                        canvas.drawRect(0f, (dstY + scaledH).toFloat(), dstX.toFloat(), canvasDim.toFloat(), p)
                    }
                    if (dstX + scaledW < canvasDim && dstY + scaledH < canvasDim) {
                        val brColor = try { original.getPixel(origW - 1 - cornerInsetX, origH - 1 - cornerInsetY) } catch (_: Exception) { Color.BLACK }
                        val p = Paint().apply { color = brColor }
                        canvas.drawRect((dstX + scaledW).toFloat(), (dstY + scaledH).toFloat(), canvasDim.toFloat(), canvasDim.toFloat(), p)
                    }
                }
                ArtCropFillMode.ECHO -> {
                    val cornerColor = try {
                        original.getPixel(original.width / 2, 0)
                    } catch (_: Exception) { Color.BLACK }
                    canvas.drawColor(cornerColor)

                    val echoCount = 3
                    for (k in echoCount downTo 1) {
                        val fraction = k.toFloat() / (echoCount + 1.0f)
                        val echoDim = Math.round(canvasDim * (effectiveRatio + (1.0f - effectiveRatio) * fraction))
                        val echoX = when (alignment.col) {
                            0 -> 0f
                            1 -> (canvasDim - echoDim) / 2f
                            else -> (canvasDim - echoDim).toFloat()
                        }
                        val echoY = when (alignment.row) {
                            0 -> 0f
                            1 -> (canvasDim - echoDim) / 2f
                            else -> (canvasDim - echoDim).toFloat()
                        }
                        val echoScaled = Bitmap.createScaledBitmap(original, echoDim, echoDim, true)
                        val echoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                            alpha = ((1.0f - fraction) * 160).toInt().coerceIn(20, 220)
                        }
                        canvas.drawBitmap(echoScaled, echoX, echoY, echoPaint)
                    }
                    canvas.drawBitmap(scaledOriginal, dstX.toFloat(), dstY.toFloat(), paint)
                }
                else -> { // FILL / Solid Fill using sampled top-center edge color
                    val cornerColor = try {
                        original.getPixel(original.width / 2, 0)
                    } catch (_: Exception) { Color.BLACK }
                    canvas.drawColor(cornerColor)
                    canvas.drawBitmap(scaledOriginal, dstX.toFloat(), dstY.toFloat(), paint)
                }
            }

            canvasBitmap
        } catch (_: Exception) {
            val fallback = Bitmap.createBitmap(canvasDim, canvasDim, Bitmap.Config.ARGB_8888)
            Canvas(fallback).drawColor(Color.BLACK)
            fallback
        }
    }

    fun processAutoArtworkForPanel(
        original: Bitmap,
        panelType: AutoPanelType,
        mode: ArtCropFillMode = ArtCropFillMode.FILL,
        canvasDim: Int = 800,
        safeZoneRatio: Float = 0.80f,
        alignment: ArtAlignmentPosition = ArtAlignmentPosition.CENTER
    ): Bitmap {
        return when (panelType) {
            AutoPanelType.FULL_LANDSCAPE -> {
                if (safeZoneRatio >= 0.95f) {
                    if (original.width == canvasDim && original.height == canvasDim) {
                        original
                    } else {
                        Bitmap.createScaledBitmap(original, canvasDim, canvasDim, true)
                    }
                } else {
                    processAutoDashboardCanvas(
                        original = original,
                        mode = mode,
                        canvasDim = canvasDim,
                        safeZoneRatio = safeZoneRatio,
                        alignment = alignment
                    )
                }
            }
            AutoPanelType.SMALL_PORTRAIT -> {
                processAutoDashboardCanvas(
                    original = original,
                    mode = mode,
                    canvasDim = canvasDim,
                    safeZoneRatio = safeZoneRatio.coerceIn(0.55f, 1.00f),
                    alignment = alignment
                )
            }
            AutoPanelType.SMALL_PORTRAIT_MAPS -> {
                processAutoDashboardCanvas(
                    original = original,
                    mode = mode,
                    canvasDim = canvasDim,
                    safeZoneRatio = safeZoneRatio.coerceIn(0.55f, 0.65f),
                    alignment = ArtAlignmentPosition.BOTTOM_CENTER
                )
            }
        }
    }

    fun processAutoArtworkForPanel(
        original: Bitmap,
        surfaceContainer: SurfaceContainer? = null,
        configuration: android.content.res.Configuration? = null,
        hasMapsSuggestions: Boolean = false,
        mode: ArtCropFillMode = ArtCropFillMode.FILL,
        canvasDim: Int = 800,
        safeZoneRatio: Float = 0.60f
    ): Bitmap {
        val panelType = determineAutoPanelType(
            surfaceContainer = surfaceContainer,
            configuration = configuration,
            hasMapsSuggestions = hasMapsSuggestions
        )
        return processAutoArtworkForPanel(original, panelType, mode, canvasDim, safeZoneRatio)
    }

    fun processAutoArtworkForPanel(
        original: Bitmap,
        carContext: CarContext,
        hasMapsSuggestions: Boolean = false,
        mode: ArtCropFillMode = ArtCropFillMode.FILL,
        canvasDim: Int = 800,
        safeZoneRatio: Float = 0.60f
    ): Bitmap {
        val panelType = determineAutoPanelType(carContext, hasMapsSuggestions)
        return processAutoArtworkForPanel(original, panelType, mode, canvasDim, safeZoneRatio)
    }
}
