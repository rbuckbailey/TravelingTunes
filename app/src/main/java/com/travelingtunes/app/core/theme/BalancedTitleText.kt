package com.travelingtunes.app.core.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A title text composable that enforces two rules:
 * 1. When a title splits across multiple rows (e.g. 2 lines), lines are balanced to be even in length,
 *    without breaking up words across lines (using [LineBreak.Heading]).
 * 2. Never break up a word; if a single word won't fit without breaking it up on a line, font size
 *    is reduced just enough so that every single word (and the full title) fits cleanly without breaking up words.
 * 3. 5% single-row reduction rule: If reducing font size by up to 5% allows a title to fit on 1 row,
 *    do so to preserve vertical space for adjacent title rows.
 */
private data class SizeAndLines(
    val fontSize: TextUnit,
    val maxLines: Int
)

@Composable
fun BalancedTitleText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign = TextAlign.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = 2,
    minFontSize: TextUnit = 10.sp,
    enableMarquee: Boolean = false,
    allowFivePercentOneRowFit: Boolean = true,
    dropShadow: Boolean = false,
    shadowBlur: Float = 6.0f,
    shadowAlpha: Float = 0.60f,
    shadowColorInt: Int = 0, // 0 = Auto
    solidShadow: Boolean = false,
    solidShadowBlur: Float = 10.0f,
    solidShadowAlpha: Float = 0.50f,
    solidShadowColorInt: Int = 0, // 0 = Auto
    solidShadowSize: Float = 10.0f,
    strokeText: Boolean = false,
    strokeThickness: Float = 3.0f,
    strokeColorInt: Int = 0, // 0 = Auto
    strokePlacement: String = "OUTER", // "INNER", "MIDDLE", "OUTER"
    strokeCorner: String = "ROUNDED", // "ROUNDED", "HARD"
    style: TextStyle = LocalTextStyle.current,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()

        val mainTextColor = if (color != Color.Unspecified) color else style.color
        val textLum = 0.2126f * mainTextColor.red + 0.7152f * mainTextColor.green + 0.0722f * mainTextColor.blue
        val autoAccentColor = if (textLum < 0.5f) Color.White else Color.Black

        val resolvedShadowColor = if (shadowColorInt == 0) autoAccentColor else Color(shadowColorInt)
        val resolvedSolidColor = if (solidShadowColorInt == 0) autoAccentColor else Color(solidShadowColorInt)
        val resolvedStrokeColor = if (strokeColorInt == 0) autoAccentColor else Color(strokeColorInt)

        val textShadow = if (dropShadow) {
            val blurPx = with(density) { shadowBlur.coerceAtLeast(0f).dp.toPx() }
            androidx.compose.ui.graphics.Shadow(
                color = resolvedShadowColor.copy(alpha = shadowAlpha.coerceIn(0f, 1f)),
                offset = androidx.compose.ui.geometry.Offset.Zero,
                blurRadius = blurPx
            )
        } else null

        val availableWidthPx = if (this.constraints.hasBoundedWidth) this.constraints.maxWidth.toFloat() else with(density) { this@BoxWithConstraints.maxWidth.toPx() }
        val availableHeightPx = if (this.constraints.hasBoundedHeight) this.constraints.maxHeight.toFloat() else with(density) { this@BoxWithConstraints.maxHeight.toPx() }

        // Determine initial base font size
        val baseFontSize = if (fontSize.isSp && (fontSize.value > 0f)) {
            fontSize
        } else if (style.fontSize.isSp && (style.fontSize.value > 0f)) {
            style.fontSize
        } else {
            18.sp
        }

        val minFontSp = if (minFontSize.isSp && (minFontSize.value > 0f)) minFontSize.value else 8f

        val effectiveTextStyle = style.merge(
            TextStyle(
                color = color,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                textDecoration = textDecoration,
                textAlign = textAlign,
                lineBreak = LineBreak.Heading,
                shadow = textShadow,
            )
        )

        val actualMaxLines = if (enableMarquee) 1 else maxLines

        val availableWidthInt = (availableWidthPx).toInt()
        val availableHeightInt = (availableHeightPx).toInt()

        // Calculate auto-scaled font size and line count using low-latency binary search fitting
        val sizeAndLines = remember(
            text,
            availableWidthInt,
            availableHeightInt,
            baseFontSize,
            minFontSp,
            actualMaxLines,
            allowFivePercentOneRowFit,
            effectiveTextStyle,
        ) {
            if ((availableWidthPx <= 0f) || text.isBlank()) {
                SizeAndLines(baseFontSize, actualMaxLines)
            } else {
                var currentSp = baseFontSize.value
                val words = text.split(' ').filter { it.isNotEmpty() }

                // Step 1: Ensure no individual word is wider than available line width.
                if (words.isNotEmpty()) {
                    val longestWord = words.maxByOrNull { it.length }
                    if (longestWord != null) {
                        val wordStyle = effectiveTextStyle.copy(fontSize = currentSp.sp)
                        val measuredWord = textMeasurer.measure(
                            text = longestWord,
                            style = wordStyle,
                            maxLines = 1,
                            softWrap = false,
                        )
                        val maxWordWidthPx = measuredWord.size.width.toFloat()
                        if (maxWordWidthPx > availableWidthPx) {
                            val scale = availableWidthPx / maxWordWidthPx
                            currentSp = (currentSp * scale).coerceAtLeast(minFontSp)
                        }
                    }
                }

                // Step 2: Check 5% single-row reduction fit rule.
                // If text can fit on 1 row by reducing font size by up to 5% (>= 95% of requested font size), do that.
                var solvedOneRow = false
                var finalSp = currentSp
                var finalLines = actualMaxLines

                if (actualMaxLines > 1 && allowFivePercentOneRowFit) {
                    val minFivePercentSp = (currentSp * 0.95f).coerceAtLeast(minFontSp)
                    // Test 1-row fit at minFivePercentSp
                    val testStyleOneRow = effectiveTextStyle.copy(
                        fontSize = minFivePercentSp.sp,
                        lineHeight = if (lineHeight.isSp && (lineHeight.value > 0f)) {
                            (lineHeight.value * (minFivePercentSp / baseFontSize.value)).sp
                        } else {
                            (minFivePercentSp * 1.35f).sp
                        },
                    )
                    val measuredOneRow = textMeasurer.measure(
                        text = text,
                        style = testStyleOneRow,
                        constraints = Constraints(maxWidth = availableWidthPx.toInt().coerceAtLeast(1)),
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (measuredOneRow.lineCount == 1 && !measuredOneRow.hasVisualOverflow && measuredOneRow.size.width <= availableWidthPx) {
                        // Binary search between 0.95*currentSp and currentSp to find largest font size that fits 1 row
                        var low = minFivePercentSp
                        var high = currentSp
                        var bestOneRowSp = minFivePercentSp
                        for (i in 0..4) {
                            val mid = (low + high) / 2f
                            val midStyle = effectiveTextStyle.copy(
                                fontSize = mid.sp,
                                lineHeight = if (lineHeight.isSp && (lineHeight.value > 0f)) {
                                    (lineHeight.value * (mid / baseFontSize.value)).sp
                                } else {
                                    (mid * 1.35f).sp
                                },
                            )
                            val m = textMeasurer.measure(
                                text = text,
                                style = midStyle,
                                constraints = Constraints(maxWidth = availableWidthPx.toInt().coerceAtLeast(1)),
                                maxLines = 1,
                                softWrap = false,
                            )
                            if (m.lineCount == 1 && !m.hasVisualOverflow && m.size.width <= availableWidthPx) {
                                bestOneRowSp = mid
                                low = mid + 0.1f
                            } else {
                                high = mid - 0.1f
                            }
                        }
                        finalSp = bestOneRowSp
                        finalLines = 1
                        solvedOneRow = true
                    }
                }

                // Step 3: Fast binary search fitting for multiline / height constraints if 1-row fit was not used.
                if (!solvedOneRow) {
                    fun checkFits(sp: Float): Boolean {
                        val testStyle = effectiveTextStyle.copy(
                            fontSize = sp.sp,
                            lineHeight = if (lineHeight.isSp && (lineHeight.value > 0f)) {
                                (lineHeight.value * (sp / baseFontSize.value)).sp
                            } else {
                                (sp * 1.35f).sp
                            },
                        )
                        val measuredText = textMeasurer.measure(
                            text = text,
                            style = testStyle,
                            constraints = Constraints(maxWidth = availableWidthPx.toInt().coerceAtLeast(1)),
                            maxLines = actualMaxLines,
                            softWrap = true,
                        )
                        return !measuredText.hasVisualOverflow &&
                                (measuredText.lineCount <= actualMaxLines) &&
                                ((availableHeightPx >= Float.MAX_VALUE) || (availableHeightPx <= 0f) || (measuredText.size.height <= availableHeightPx))
                    }

                    if (checkFits(currentSp)) {
                        finalSp = currentSp
                    } else {
                        var low = minFontSp
                        var high = currentSp
                        var bestSp = minFontSp
                        for (i in 0..5) {
                            val mid = (low + high) / 2f
                            if (checkFits(mid)) {
                                bestSp = mid
                                low = mid + 0.1f
                            } else {
                                high = mid - 0.1f
                            }
                        }
                        finalSp = bestSp
                    }
                }

                SizeAndLines(finalSp.sp, finalLines)
            }
        }

        val calculatedFontSize = sizeAndLines.fontSize
        val targetMaxLines = sizeAndLines.maxLines

        val finalLineHeight = if (lineHeight.isSp && (lineHeight.value > 0f)) {
            (lineHeight.value * (calculatedFontSize.value / baseFontSize.value)).sp
        } else {
            (calculatedFontSize.value * 1.35f).sp
        }

        val finalStyle = effectiveTextStyle.copy(
            fontSize = calculatedFontSize,
            lineHeight = finalLineHeight
        )

        val textLayoutResult = remember(
            text,
            calculatedFontSize,
            finalLineHeight,
            targetMaxLines,
            availableWidthInt,
            finalStyle,
            enableMarquee
        ) {
            val maxConstraintWidth = if (enableMarquee) Constraints.Infinity else availableWidthInt.coerceAtLeast(1)
            textMeasurer.measure(
                text = text,
                style = finalStyle,
                constraints = Constraints(
                    minWidth = availableWidthInt.coerceAtLeast(1),
                    maxWidth = maxConstraintWidth
                ),
                maxLines = targetMaxLines,
                softWrap = !enableMarquee
            )
        }

        var actualTextLayout by remember(text, calculatedFontSize, textAlign) { mutableStateOf<TextLayoutResult?>(null) }

        val solidShadowModifier = if (solidShadow && text.isNotBlank()) {
            val blurPx = with(density) { solidShadowBlur.coerceAtLeast(0f).dp.toPx() }
            val alphaColor = resolvedSolidColor.copy(alpha = solidShadowAlpha.coerceIn(0f, 1f))
            val padX = with(density) { solidShadowSize.coerceAtLeast(2f).dp.toPx() }
            val padY = with(density) { (solidShadowSize * 0.40f).coerceAtLeast(2f).dp.toPx() }

            Modifier.drawBehind {
                val layoutToUse = actualTextLayout ?: textLayoutResult
                if (layoutToUse != null && layoutToUse.lineCount > 0) {
                    val lineCount = layoutToUse.lineCount
                    for (i in 0 until lineCount) {
                        val lineLeft = layoutToUse.getLineLeft(i)
                        val lineRight = layoutToUse.getLineRight(i)
                        val lineTop = layoutToUse.getLineTop(i)
                        val lineBottom = layoutToUse.getLineBottom(i)

                        if (lineRight > lineLeft) {
                            val rectLeft = (lineLeft - padX).coerceAtLeast(0f)
                            val rectRight = (lineRight + padX).coerceAtMost(size.width)
                            val rectTop = lineTop - padY
                            val rectBottom = lineBottom + padY
                            val rectWidth = rectRight - rectLeft
                            val rectHeight = rectBottom - rectTop

                            if (rectWidth > 0f && rectHeight > 0f) {
                                val cornerRadiusPx = (rectHeight * 0.45f).coerceIn(
                                    with(density) { 14.dp.toPx() },
                                    with(density) { 28.dp.toPx() }
                                )

                                if (blurPx > 0f) {
                                    val frameworkPaint = androidx.compose.ui.graphics.Paint().asFrameworkPaint().apply {
                                        isAntiAlias = true
                                        this.color = alphaColor.toArgb()
                                        maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
                                    }
                                    drawIntoCanvas { canvas ->
                                        canvas.nativeCanvas.drawRoundRect(
                                            rectLeft,
                                            rectTop,
                                            rectRight,
                                            rectBottom,
                                            cornerRadiusPx,
                                            cornerRadiusPx,
                                            frameworkPaint
                                        )
                                    }
                                } else {
                                    drawRoundRect(
                                        color = alphaColor,
                                        topLeft = androidx.compose.ui.geometry.Offset(rectLeft, rectTop),
                                        size = androidx.compose.ui.geometry.Size(rectWidth, rectHeight),
                                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else Modifier

        val strokeWidthPx = with(density) { strokeThickness.coerceAtLeast(1f).dp.toPx() }

        val isStrokeActive = strokeText && strokeWidthPx > 0f

        val marqueeModifier = if (enableMarquee) Modifier.basicMarquee() else Modifier
        val combinedModifier = Modifier
            .fillMaxWidth()
            .then(solidShadowModifier)
            .then(marqueeModifier)

        if (isStrokeActive) {
            val placement = strokePlacement.uppercase()
            val fontFamilyResolver = LocalFontFamilyResolver.current

            LaunchedEffect(textLayoutResult) {
                actualTextLayout = textLayoutResult
            }

            val typeface = remember(fontFamilyResolver, fontFamily, fontWeight, fontStyle) {
                try {
                    fontFamilyResolver.resolve(
                        fontFamily = fontFamily,
                        fontWeight = fontWeight ?: FontWeight.Normal,
                        fontStyle = fontStyle ?: FontStyle.Normal,
                        fontSynthesis = FontSynthesis.All
                    ).value as? android.graphics.Typeface
                } catch (_: Exception) {
                    null
                } ?: android.graphics.Typeface.DEFAULT
            }

            val unifiedPath = remember(
                text,
                calculatedFontSize,
                typeface,
                textLayoutResult,
                density
            ) {
                val path = android.graphics.Path()
                if (text.isNotBlank() && textLayoutResult.lineCount > 0) {
                    val nativePaint = android.text.TextPaint().apply {
                        isAntiAlias = true
                        this.textSize = with(density) { calculatedFontSize.toPx() }
                        this.typeface = typeface
                    }

                    for (i in 0 until textLayoutResult.lineCount) {
                        val lineStart = textLayoutResult.getLineStart(i)
                        val lineEnd = textLayoutResult.getLineEnd(i)
                        if (lineStart < lineEnd) {
                            val lineLeft = textLayoutResult.getLineLeft(i)
                            val lineBaseline = textLayoutResult.getLineBaseline(i)
                            val lineText = text.substring(lineStart, lineEnd)

                            val linePath = android.graphics.Path()
                            nativePaint.getTextPath(lineText, 0, lineText.length, lineLeft, lineBaseline, linePath)
                            path.op(linePath, android.graphics.Path.Op.UNION)
                        }
                    }
                }
                path
            }

            val layoutHeightDp = with(density) { textLayoutResult.size.height.toDp() }

            Canvas(
                modifier = combinedModifier.height(layoutHeightDp)
            ) {
                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas

                    val fillPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        this.style = android.graphics.Paint.Style.FILL
                        this.color = mainTextColor.toArgb()
                    }

                    val strokePaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        this.style = android.graphics.Paint.Style.STROKE
                        this.color = resolvedStrokeColor.toArgb()
                        strokeJoin = if (strokeCorner.equals("HARD", ignoreCase = true)) {
                            android.graphics.Paint.Join.MITER
                        } else {
                            android.graphics.Paint.Join.ROUND
                        }
                        strokeCap = if (strokeCorner.equals("HARD", ignoreCase = true)) {
                            android.graphics.Paint.Cap.SQUARE
                        } else {
                            android.graphics.Paint.Cap.ROUND
                        }
                    }

                    when (placement) {
                        "INNER" -> {
                            nativeCanvas.drawPath(unifiedPath, fillPaint)
                            nativeCanvas.save()
                            nativeCanvas.clipPath(unifiedPath)
                            strokePaint.strokeWidth = strokeWidthPx * 2f
                            nativeCanvas.drawPath(unifiedPath, strokePaint)
                            nativeCanvas.restore()
                        }
                        "MIDDLE" -> {
                            strokePaint.strokeWidth = strokeWidthPx
                            nativeCanvas.drawPath(unifiedPath, fillPaint)
                            nativeCanvas.drawPath(unifiedPath, strokePaint)
                        }
                        else -> { // "OUTER"
                            strokePaint.strokeWidth = strokeWidthPx * 2f
                            nativeCanvas.drawPath(unifiedPath, strokePaint)
                            nativeCanvas.drawPath(unifiedPath, fillPaint)
                        }
                    }
                }
            }
        } else {
            Text(
                text = text,
                fontSize = calculatedFontSize,
                lineHeight = finalLineHeight,
                fontFamily = fontFamily,
                color = color,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                textDecoration = textDecoration,
                textAlign = textAlign,
                maxLines = targetMaxLines,
                overflow = TextOverflow.Clip,
                onTextLayout = { actualTextLayout = it },
                style = effectiveTextStyle,
                modifier = combinedModifier
            )
        }
    }
}
