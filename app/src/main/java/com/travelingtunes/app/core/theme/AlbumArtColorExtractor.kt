package com.travelingtunes.app.core.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.travelingtunes.app.core.model.ArtColorPriority
import com.travelingtunes.app.core.model.ColorTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class InnerEdge {
    LEFT, RIGHT, TOP, BOTTOM
}

object AlbumArtColorExtractor {

    suspend fun extractThemeFromBitmap(
        bitmap: Bitmap,
        innerEdge: InnerEdge? = null,
        priority: ArtColorPriority = ArtColorPriority.CENTER
    ): ColorTheme = withContext(Dispatchers.Default) {
        val startTime = System.currentTimeMillis()
        val safeBmp = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
        val rawBmp = safeBmp ?: bitmap
        val targetBmp = if (rawBmp.width > 128 || rawBmp.height > 128) {
            Bitmap.createScaledBitmap(rawBmp, 128, 128, true)
        } else {
            rawBmp
        }
        val palette = Palette.from(targetBmp).generate()

        // Favor edge colors for letterboxing / background extraction according to priority
        val edgeSwatches = extractEdgeSwatches(targetBmp, innerEdge, priority)

        val allSwatches = palette.swatches.sortedByDescending { it.population }
        if (allSwatches.isEmpty() && edgeSwatches.isEmpty()) {
            return@withContext ColorTheme.MATCH_ALBUM_ART
        }

        // Strictly detect monochrome / grayscale album artwork (saturation < 0.04f or RGB max delta < 10)
        val topSwatches = (allSwatches.ifEmpty { edgeSwatches }).take(8)
        val isMonochrome = topSwatches.isNotEmpty() && topSwatches.all { swatch ->
            val hsl = FloatArray(3)
            rgbToHsl(swatch.rgb, hsl)
            val r = (swatch.rgb shr 16) and 0xFF
            val g = (swatch.rgb shr 8) and 0xFF
            val b = swatch.rgb and 0xFF
            val maxDelta = maxOf(r, maxOf(g, b)) - minOf(r, minOf(g, b))
            hsl[1] < 0.04f || maxDelta < 10
        }

        // Unified Theme Background Selection: Prefer edge & highest population swatches over accent text swatches
        val maxPopSwatch = allSwatches.maxByOrNull { it.population }
        val topEdgeSwatch = edgeSwatches.firstOrNull()
        val domSwatch = palette.dominantSwatch

        val primaryBgSwatch = when {
            topEdgeSwatch != null && maxPopSwatch != null && topEdgeSwatch.rgb == maxPopSwatch.rgb -> topEdgeSwatch
            topEdgeSwatch != null && (maxPopSwatch == null || topEdgeSwatch.population >= maxPopSwatch.population * 0.3f) -> topEdgeSwatch
            maxPopSwatch != null -> maxPopSwatch
            domSwatch != null -> domSwatch
            else -> allSwatches.firstOrNull() ?: edgeSwatches.firstOrNull()
        }
        val rawBgInt = (primaryBgSwatch?.rgb ?: android.graphics.Color.BLACK) or 0xFF000000.toInt()

        // Force background color to pure neutral grayscale if artwork is monochrome
        val bgInt = if (isMonochrome) {
            val bgLum = calculateLuminancePure(rawBgInt)
            val grayComponent = (bgLum * 255.0).toInt().coerceIn(0, 255)
            android.graphics.Color.rgb(grayComponent, grayComponent, grayComponent) or 0xFF000000.toInt()
        } else {
            rawBgInt
        }

        val bgHsl = FloatArray(3)
        rgbToHsl(bgInt, bgHsl)
        val isBgSaturated = bgHsl[1] >= 0.12f

        // Ordered text candidates from palette swatches
        val preferredTextSwatches = listOfNotNull(
            palette.vibrantSwatch,
            palette.lightVibrantSwatch,
            palette.darkVibrantSwatch,
            palette.mutedSwatch,
            palette.lightMutedSwatch,
            palette.darkMutedSwatch
        )
        val textCandidates = (preferredTextSwatches + allSwatches + edgeSwatches)
            .distinctBy { it.rgb }
            .filter { (it.rgb or 0xFF000000.toInt()) != bgInt }

        val matchedSwatchesInts = (preferredTextSwatches + allSwatches + edgeSwatches).map { it.rgb }.distinct()

        // Score text candidates favoring complementary hue, color saturation, and high contrast/distance
        val scoredCandidates = textCandidates.map { swatch ->
            val candInt = swatch.rgb or 0xFF000000.toInt()
            val candHsl = FloatArray(3)
            rgbToHsl(candInt, candHsl)

            val contrast = calculateContrastSafe(candInt, bgInt)
            val distance = colorDistance(candInt, bgInt)
            val isCandSaturated = candHsl[1] >= 0.10f

            val hueDiff = calculateHueDifference(bgHsl[0], candHsl[0])
            val complementaryFactor = if (isBgSaturated && isCandSaturated) {
                1.0 + (hueDiff / 180.0)
            } else {
                1.0
            }

            val colorPreferenceBoost = if (isCandSaturated) 2.5 else 1.0

            val score = contrast * (distance + 10.0) * complementaryFactor * colorPreferenceBoost
            Triple(swatch, contrast, score)
        }.sortedByDescending { it.third }

        // Find primary text color: PREFER a colorful candidate meeting contrast rules (>= 4.5)
        val bestStrictColor = scoredCandidates.firstOrNull { candidate ->
            val candHsl = FloatArray(3)
            rgbToHsl(candidate.first.rgb or 0xFF000000.toInt(), candHsl)
            candidate.second >= 4.5 && candHsl[1] >= 0.10f
        }

        val primaryTextInt = if (bestStrictColor != null) {
            bestStrictColor.first.rgb or 0xFF000000.toInt()
        } else {
            val bestStrict = scoredCandidates.firstOrNull { it.second >= 4.5 }
            if (bestStrict != null) {
                bestStrict.first.rgb or 0xFF000000.toInt()
            } else {
                // Try improving contrast of top colorful candidate before falling back to black/white
                val topColorCandidate = scoredCandidates.firstOrNull { candidate ->
                    val candHsl = FloatArray(3)
                    rgbToHsl(candidate.first.rgb or 0xFF000000.toInt(), candHsl)
                    candHsl[1] >= 0.10f
                }
                if (topColorCandidate != null) {
                    val candidateColor = topColorCandidate.first.rgb or 0xFF000000.toInt()
                    val improved = improveContrastHsl(candidateColor, bgInt, targetContrast = 4.5)
                    if (calculateContrastSafe(improved, bgInt) >= 4.5) {
                        improved
                    } else {
                        val bestFallback = scoredCandidates.firstOrNull()
                        if (bestFallback != null) {
                            improveContrastHsl(bestFallback.first.rgb or 0xFF000000.toInt(), bgInt, targetContrast = 4.5)
                        } else {
                            if (calculateLuminancePure(bgInt) > 0.45) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                        }
                    }
                } else {
                    val bestFallback = scoredCandidates.firstOrNull()
                    if (bestFallback != null) {
                        improveContrastHsl(bestFallback.first.rgb or 0xFF000000.toInt(), bgInt, targetContrast = 4.5)
                    } else {
                        if (calculateLuminancePure(bgInt) > 0.45) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    }
                }
            }
        }

        val secondaryTextInt = findSecondaryTextColor(bgInt, primaryTextInt, textCandidates)

        val elapsed = System.currentTimeMillis() - startTime
        android.util.Log.d("AlbumArtColorExtractor", "Theme extraction took ${elapsed}ms for ${targetBmp.width}x${targetBmp.height} bitmap")

        ColorTheme(
            name = "Album Art Dynamic",
            backgroundColor = Color(bgInt),
            textColor = Color(primaryTextInt),
            secondaryTextColor = Color(secondaryTextInt),
            matchedSwatches = matchedSwatchesInts
        )
    }

    fun improveContrastHsl(
        foregroundInt: Int,
        backgroundInt: Int,
        targetContrast: Double = 4.5
    ): Int {
        val fgInt = foregroundInt or 0xFF000000.toInt()
        val bgInt = backgroundInt or 0xFF000000.toInt()

        val currentContrast = calculateContrastSafe(fgInt, bgInt)
        if (currentContrast >= targetContrast) return fgInt

        val fgHsl = FloatArray(3)
        rgbToHsl(fgInt, fgHsl)
        val initialHue = fgHsl[0]
        val initialSat = fgHsl[1]

        val bgLum = calculateLuminancePure(bgInt)
        val isBgDark = bgLum < 0.5

        var bestInt = fgInt
        var bestContrast = currentContrast

        for (step in 1..20) {
            val delta = 0.035f * step
            val candidateHsl = FloatArray(3)
            candidateHsl[0] = initialHue
            candidateHsl[1] = if (initialSat > 0.05f) initialSat.coerceIn(0.25f, 1.0f) else initialSat

            if (isBgDark) {
                candidateHsl[2] = (fgHsl[2] + delta).coerceIn(0.40f, 0.88f)
            } else {
                candidateHsl[2] = (fgHsl[2] - delta).coerceIn(0.12f, 0.50f)
            }

            val adjInt = (hslToRgb(candidateHsl) and 0x00FFFFFF) or 0xFF000000.toInt()
            val c = calculateContrastSafe(adjInt, bgInt)
            if (c > bestContrast) {
                bestContrast = c
                bestInt = adjInt
            }

            if (c >= targetContrast) {
                return adjInt
            }
        }

        return bestInt
    }

    private fun extractEdgeSwatches(
        bitmap: Bitmap,
        innerEdge: InnerEdge? = null,
        priority: ArtColorPriority = ArtColorPriority.CENTER
    ): List<Palette.Swatch> {
        return try {
            val width = bitmap.width
            val height = bitmap.height
            if (width <= 0 || height <= 0) return emptyList()

            val borderX = (width * 0.03f).toInt().coerceIn(2, 16)
            val borderY = (height * 0.03f).toInt().coerceIn(2, 16)
            val stepX = (width / 100).coerceAtLeast(1)
            val stepY = (height / 100).coerceAtLeast(1)

            // OPTIMIZATION: Bulk fetch pixel array in 1 native call instead of thousands of individual getPixel JNI calls
            val pixelsArray: IntArray? = try {
                val array = IntArray(width * height)
                bitmap.getPixels(array, 0, width, 0, 0, width, height)
                if (array.all { it == 0 }) null else array
            } catch (_: Throwable) {
                null
            }

            // Collect edge pixels classified into primary (prioritized) vs secondary regions based on normalized position t
            val primaryPixels = mutableListOf<Int>()
            val secondaryPixels = mutableListOf<Int>()

            fun addPixel(x: Int, y: Int, isVerticalEdge: Boolean) {
                // Use bulk pixel array lookup if available, falling back gracefully to getPixel for test mocks
                val pixelVal = if (pixelsArray != null) {
                    val idx = y * width + x
                    if (idx in pixelsArray.indices) pixelsArray[idx] else bitmap.getPixel(x, y)
                } else {
                    bitmap.getPixel(x, y)
                }
                val pixel = (if (pixelVal == 0 && pixelsArray != null) bitmap.getPixel(x, y) else pixelVal) or 0xFF000000.toInt()
                val t = if (isVerticalEdge) y.toFloat() / height.coerceAtLeast(1) else x.toFloat() / width.coerceAtLeast(1)
                val isCenter = t in 0.25f..0.75f

                when (priority) {
                    ArtColorPriority.CENTER -> {
                        if (isCenter) primaryPixels.add(pixel) else secondaryPixels.add(pixel)
                    }
                    ArtColorPriority.OUTER_EDGE -> {
                        if (!isCenter) primaryPixels.add(pixel) else secondaryPixels.add(pixel)
                    }
                    ArtColorPriority.WHOLE -> {
                        primaryPixels.add(pixel)
                    }
                }
            }

            if (priority == ArtColorPriority.WHOLE) {
                val stepWholeX = (width / 25).coerceAtLeast(1)
                val stepWholeY = (height / 25).coerceAtLeast(1)
                for (y in 0 until height step stepWholeY) {
                    for (x in 0 until width step stepWholeX) {
                        addPixel(x, y, isVerticalEdge = false)
                    }
                }
            } else if (innerEdge != null) {
                when (innerEdge) {
                    InnerEdge.RIGHT -> {
                        for (y in 0 until height step stepY) {
                            for (x in (width - borderX) until width) {
                                addPixel(x, y, isVerticalEdge = true)
                            }
                        }
                    }
                    InnerEdge.LEFT -> {
                        for (y in 0 until height step stepY) {
                            for (x in 0 until borderX) {
                                addPixel(x, y, isVerticalEdge = true)
                            }
                        }
                    }
                    InnerEdge.BOTTOM -> {
                        for (y in (height - borderY) until height) {
                            for (x in 0 until width step stepX) {
                                addPixel(x, y, isVerticalEdge = false)
                            }
                        }
                    }
                    InnerEdge.TOP -> {
                        for (y in 0 until borderY) {
                            for (x in 0 until width step stepX) {
                                addPixel(x, y, isVerticalEdge = false)
                            }
                        }
                    }
                }
            } else {
                // All 4 borders
                for (y in 0 until borderY) {
                    for (x in 0 until width step stepX) {
                        addPixel(x, y, isVerticalEdge = false)
                    }
                }
                for (y in (height - borderY) until height) {
                    for (x in 0 until width step stepX) {
                        addPixel(x, y, isVerticalEdge = false)
                    }
                }
                for (y in borderY until (height - borderY) step stepY) {
                    for (x in 0 until borderX) {
                        addPixel(x, y, isVerticalEdge = true)
                    }
                    for (x in (width - borderX) until width) {
                        addPixel(x, y, isVerticalEdge = true)
                    }
                }
            }

            fun clusterPixels(pixels: List<Int>): List<Palette.Swatch> {
                if (pixels.isEmpty()) return emptyList()

                val exactCounts = HashMap<Int, Int>()
                for (pixel in pixels) {
                    exactCounts[pixel] = (exactCounts[pixel] ?: 0) + 1
                }

                val sortedExact = exactCounts.entries.sortedByDescending { it.value }
                val clusters = mutableListOf<Palette.Swatch>()
                val visited = HashSet<Int>()

                for (entry in sortedExact) {
                    val exactColor = entry.key
                    if (exactColor in visited) continue

                    var totalPopulation = 0

                    for (otherEntry in sortedExact) {
                        val otherColor = otherEntry.key
                        if (otherColor in visited) continue

                        if (colorDistance(exactColor, otherColor) <= 15.0) {
                            totalPopulation += otherEntry.value
                            visited.add(otherColor)
                        }
                    }

                    clusters.add(Palette.Swatch(exactColor, totalPopulation))
                }

                return clusters.sortedByDescending { it.population }
            }

            val primarySwatches = clusterPixels(primaryPixels)

            if (priority == ArtColorPriority.WHOLE) {
                val totalPop = primarySwatches.sumOf { it.population }
                val topSwatch = primarySwatches.firstOrNull()
                val secondSwatch = primarySwatches.getOrNull(1)

                val hasClearWinner = when {
                    topSwatch == null -> false
                    secondSwatch == null -> true
                    totalPop > 0 && (topSwatch.population.toFloat() / totalPop) >= 0.40f -> true
                    secondSwatch.population > 0 && (topSwatch.population.toFloat() / secondSwatch.population) >= 1.8f -> true
                    else -> false
                }

                if (hasClearWinner || primarySwatches.size <= 1) {
                    primarySwatches.distinctBy { it.rgb }
                } else {
                    // Only blend top swatches if they are color-similar (LAB distance <= 25.0)
                    val topSwatches = primarySwatches.take(3)
                    val firstLab = DoubleArray(3)
                    val otherLab = DoubleArray(3)
                    topSwatch?.rgb?.let { ColorUtils.colorToLAB(it, firstLab) }
                    val similarSwatches = topSwatches.filter { s ->
                        ColorUtils.colorToLAB(s.rgb, otherLab)
                        ColorUtils.distanceEuclidean(firstLab, otherLab) <= 25.0
                    }
                    if (similarSwatches.size > 1) {
                        val blendedRgb = blendColors(similarSwatches)
                        val blendedSwatch = Palette.Swatch(blendedRgb, totalPop)
                        (listOf(blendedSwatch) + primarySwatches).distinctBy { it.rgb }
                    } else {
                        primarySwatches.distinctBy { it.rgb }
                    }
                }
            } else {
                val secondarySwatches = clusterPixels(secondaryPixels)
                (primarySwatches + secondarySwatches).distinctBy { it.rgb }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun blendColors(swatches: List<Palette.Swatch>): Int {
        if (swatches.isEmpty()) return android.graphics.Color.DKGRAY
        if (swatches.size == 1) return swatches[0].rgb

        var totalPop = 0L
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0

        for (s in swatches) {
            val pop = s.population.toLong().coerceAtLeast(1L)
            totalPop += pop
            rSum += ((s.rgb shr 16) and 0xFF) * pop
            gSum += ((s.rgb shr 8) and 0xFF) * pop
            bSum += (s.rgb and 0xFF) * pop
        }

        if (totalPop == 0L) return swatches[0].rgb

        val r = (rSum / totalPop).toInt().coerceIn(0, 255)
        val g = (gSum / totalPop).toInt().coerceIn(0, 255)
        val b = (bSum / totalPop).toInt().coerceIn(0, 255)

        return android.graphics.Color.rgb(r, g, b)
    }

    private fun findSecondaryTextColor(
        bgInt: Int,
        primaryTextInt: Int,
        candidates: List<Palette.Swatch>
    ): Int {
        val primaryHsl = FloatArray(3)
        rgbToHsl(primaryTextInt, primaryHsl)

        val bgHsl = FloatArray(3)
        rgbToHsl(bgInt, bgHsl)

        // Pass 1: Strict pass requiring bg contrast >= 3.0, LAB dist to primary >= 28.0, and hue diff >= 25 degrees (if saturated)
        for (swatch in candidates) {
            val candInt = swatch.rgb or 0xFF000000.toInt()
            if (candInt == primaryTextInt) continue

            val improvedInt = improveContrastHsl(candInt, bgInt, targetContrast = 3.5)
            val contrastToBg = calculateContrastSafe(improvedInt, bgInt)
            if (contrastToBg < 3.0) continue

            val distToBg = colorDistance(improvedInt, bgInt)
            if (distToBg < 18.0) continue

            val distToPrimary = colorDistance(improvedInt, primaryTextInt)
            if (distToPrimary < 28.0) continue

            val candHsl = FloatArray(3)
            rgbToHsl(improvedInt, candHsl)

            if (primaryHsl[1] >= 0.10f && candHsl[1] >= 0.10f) {
                val hueDiff = calculateHueDifference(primaryHsl[0], candHsl[0])
                if (hueDiff < 25f) continue
            }

            return improvedInt
        }

        // Pass 2: Pass requiring bg contrast >= 3.0, LAB dist to primary >= 20.0
        for (swatch in candidates) {
            val candInt = swatch.rgb or 0xFF000000.toInt()
            if (candInt == primaryTextInt) continue

            val improvedInt = improveContrastHsl(candInt, bgInt, targetContrast = 3.5)
            val contrastToBg = calculateContrastSafe(improvedInt, bgInt)
            if (contrastToBg < 3.0) continue

            val distToPrimary = colorDistance(improvedInt, primaryTextInt)
            if (distToPrimary < 20.0) continue

            return improvedInt
        }

        // Pass 3: Maximize score among valid candidates with bg contrast >= 3.0
        val validCandidates = candidates.map { swatch ->
            val candInt = swatch.rgb or 0xFF000000.toInt()
            improveContrastHsl(candInt, bgInt, targetContrast = 3.5)
        }.filter { it != primaryTextInt && calculateContrastSafe(it, bgInt) >= 3.0 }

        val bestCandidate = validCandidates.maxByOrNull { candInt ->
            val candHsl = FloatArray(3)
            rgbToHsl(candInt, candHsl)
            val hueDiff = calculateHueDifference(primaryHsl[0], candHsl[0])
            val distToPrimary = colorDistance(candInt, primaryTextInt)
            val contrastToBg = calculateContrastSafe(candInt, bgInt)
            contrastToBg * (hueDiff.toDouble() + distToPrimary + if (candHsl[1] >= 0.10f) 50.0 else 0.0)
        }

        if (bestCandidate != null) {
            return bestCandidate
        }

        return synthesizeSecondaryColor(bgInt, primaryTextInt, candidates)
    }

    private fun calculateHueDifference(h1: Float, h2: Float): Float {
        val diff = kotlin.math.abs(h1 - h2)
        return minOf(diff, 360f - diff)
    }

    fun hslToRgb(hsl: FloatArray): Int {
        val h = (hsl[0] % 360f + 360f) % 360f
        val s = hsl[1].coerceIn(0f, 1f)
        val l = hsl[2].coerceIn(0f, 1f)

        val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)

        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun synthesizeSecondaryColor(
        bgInt: Int,
        primaryTextInt: Int,
        candidates: List<Palette.Swatch> = emptyList()
    ): Int {
        val bgLum = calculateLuminancePure(bgInt)
        val isBgLight = bgLum > 0.45

        val primaryHsl = FloatArray(3)
        rgbToHsl(primaryTextInt, primaryHsl)

        val bgHsl = FloatArray(3)
        rgbToHsl(bgInt, bgHsl)

        val isPrimaryColored = primaryHsl[1] >= 0.10f

        if (isPrimaryColored) {
            // Shift hue by 180 degrees for complementary color contrast
            val secHsl = FloatArray(3)
            secHsl[0] = (primaryHsl[0] + 180f) % 360f
            secHsl[1] = primaryHsl[1].coerceIn(0.40f, 0.90f)
            secHsl[2] = if (isBgLight) 0.28f else 0.72f

            val synthInt = (hslToRgb(secHsl) and 0x00FFFFFF) or 0xFF000000.toInt()
            val contrast = calculateContrastSafe(synthInt, bgInt)
            val dist = colorDistance(synthInt, primaryTextInt)

            if (contrast >= 3.0 && dist >= 28.0) {
                return synthInt
            }
        }

        // Primary is uncolored (white/black). Try picking a colorful swatch from artwork candidates!
        val colorfulCandidate = candidates.map { it.rgb or 0xFF000000.toInt() }.firstOrNull { candInt ->
            val candHsl = FloatArray(3)
            rgbToHsl(candInt, candHsl)
            candHsl[1] >= 0.10f
        }

        if (colorfulCandidate != null) {
            val candHsl = FloatArray(3)
            rgbToHsl(colorfulCandidate, candHsl)
            val secHsl = FloatArray(3)
            secHsl[0] = candHsl[0]
            secHsl[1] = candHsl[1].coerceIn(0.40f, 0.90f)
            secHsl[2] = if (isBgLight) 0.28f else 0.72f

            val synthInt = improveContrastHsl((hslToRgb(secHsl) and 0x00FFFFFF) or 0xFF000000.toInt(), bgInt, targetContrast = 3.5)
            val dist = colorDistance(synthInt, primaryTextInt)
            if (dist >= 18.0) {
                return synthInt
            }
        }

        // Try artwork background hue if background is colored
        if (bgHsl[1] >= 0.10f) {
            val secHsl = FloatArray(3)
            secHsl[0] = (bgHsl[0] + 120f) % 360f
            secHsl[1] = bgHsl[1].coerceIn(0.35f, 0.85f)
            secHsl[2] = if (isBgLight) 0.28f else 0.72f

            val synthInt = improveContrastHsl((hslToRgb(secHsl) and 0x00FFFFFF) or 0xFF000000.toInt(), bgInt, targetContrast = 3.5)
            val dist = colorDistance(synthInt, primaryTextInt)
            if (dist >= 18.0) {
                return synthInt
            }
        }

        // Fallback if primary is monochrome or artwork is completely grayscale
        val blendTarget = if (isBgLight) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        val secondaryInt = ColorUtils.blendARGB(primaryTextInt, blendTarget, 0.35f)

        if (calculateContrastSafe(secondaryInt, bgInt) >= 3.0) {
            return secondaryInt
        }

        return if (isBgLight) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }

    private fun calculateContrastSafe(foreground: Int, background: Int): Double {
        val fgOpaque = foreground or 0xFF000000.toInt()
        val bgOpaque = background or 0xFF000000.toInt()
        val l1 = calculateLuminancePure(fgOpaque)
        val l2 = calculateLuminancePure(bgOpaque)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun calculateLuminancePure(colorInt: Int): Double {
        val r = ((colorInt shr 16) and 0xFF) / 255.0
        val g = ((colorInt shr 8) and 0xFF) / 255.0
        val b = (colorInt and 0xFF) / 255.0

        val rL = if (r <= 0.03928) r / 12.92 else Math.pow((r + 0.055) / 1.055, 2.4)
        val gL = if (g <= 0.03928) g / 12.92 else Math.pow((g + 0.055) / 1.055, 2.4)
        val bL = if (b <= 0.03928) b / 12.92 else Math.pow((b + 0.055) / 1.055, 2.4)

        return 0.2126 * rL + 0.7152 * gL + 0.0722 * bL
    }

    private fun colorDistance(c1: Int, c2: Int): Double {
        val r1 = (c1 shr 16) and 0xFF
        val g1 = (c1 shr 8) and 0xFF
        val b1 = c1 and 0xFF

        val r2 = (c2 shr 16) and 0xFF
        val g2 = (c2 shr 8) and 0xFF
        val b2 = c2 and 0xFF

        val dR = (r1 - r2).toDouble()
        val dG = (g1 - g2).toDouble()
        val dB = (b1 - b2).toDouble()
        return kotlin.math.sqrt(dR * dR + dG * dG + dB * dB)
    }
}
