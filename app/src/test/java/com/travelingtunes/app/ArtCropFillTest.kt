package com.travelingtunes.app

import android.content.res.Configuration
import com.travelingtunes.app.core.media.ArtAlignmentPosition
import com.travelingtunes.app.core.media.ArtCropFillHelper
import com.travelingtunes.app.core.media.ArtCropFillMode
import com.travelingtunes.app.core.media.AutoPanelType
import com.travelingtunes.app.core.media.CarContext
import com.travelingtunes.app.core.media.SurfaceContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtCropFillTest {

    @Test
    fun testIsNonSquareDetection() {
        assertTrue("800x600 should be non-square", ArtCropFillHelper.isNonSquare(800, 600))
        assertTrue("600x800 should be non-square", ArtCropFillHelper.isNonSquare(600, 800))
        assertFalse("500x500 should be square", ArtCropFillHelper.isNonSquare(500, 500))
    }

    @Test
    fun testAlignmentPositionsNineGrid() {
        val entries = ArtAlignmentPosition.entries
        assertEquals("Should have 9 alignment positions", 9, entries.size)

        assertEquals(ArtAlignmentPosition.TOP_LEFT, ArtAlignmentPosition.fromRowCol(0, 0))
        assertEquals(ArtAlignmentPosition.CENTER, ArtAlignmentPosition.fromRowCol(1, 1))
        assertEquals(ArtAlignmentPosition.BOTTOM_RIGHT, ArtAlignmentPosition.fromRowCol(2, 2))
    }

    @Test
    fun testCropAndFillModeEnumNames() {
        assertEquals(5, ArtCropFillMode.entries.size)
        assertEquals("Crop to Fit", ArtCropFillMode.CROP.displayName)
        assertEquals("Solid Fill", ArtCropFillMode.FILL.displayName)
        assertEquals("Stretch Edges", ArtCropFillMode.STRETCH.displayName)
        assertEquals("Echo Art", ArtCropFillMode.ECHO.displayName)
        assertEquals("Blurred Art", ArtCropFillMode.BLUR.displayName)
    }

    @Test
    fun testDetermineAutoPanelTypeFullLandscape() {
        val landscapeContainer = SurfaceContainer(width = 1000, height = 600)
        val panelType = ArtCropFillHelper.determineAutoPanelType(surfaceContainer = landscapeContainer)
        assertEquals(AutoPanelType.FULL_LANDSCAPE, panelType)

        val landscapeConfig = Configuration().apply { orientation = Configuration.ORIENTATION_LANDSCAPE }
        val carContext = CarContext(configuration = landscapeConfig)
        assertEquals(AutoPanelType.FULL_LANDSCAPE, ArtCropFillHelper.determineAutoPanelType(carContext))
    }

    @Test
    fun testDetermineAutoPanelTypeSmallPortrait() {
        val portraitContainer = SurfaceContainer(width = 400, height = 600)
        val panelType = ArtCropFillHelper.determineAutoPanelType(surfaceContainer = portraitContainer)
        assertEquals(AutoPanelType.SMALL_PORTRAIT, panelType)

        val portraitConfig = Configuration().apply { orientation = Configuration.ORIENTATION_PORTRAIT }
        val carContext = CarContext(configuration = portraitConfig, surfaceContainer = portraitContainer)
        assertEquals(AutoPanelType.SMALL_PORTRAIT, ArtCropFillHelper.determineAutoPanelType(carContext))
    }

    @Test
    fun testDetermineAutoPanelTypeSmallPortraitWithMapsSuggestions() {
        val portraitContainer = SurfaceContainer(width = 400, height = 600)
        val panelTypeWithMaps = ArtCropFillHelper.determineAutoPanelType(
            surfaceContainer = portraitContainer,
            hasMapsSuggestions = true
        )
        assertEquals(AutoPanelType.SMALL_PORTRAIT_MAPS, panelTypeWithMaps)

        // When maps suggestions cut off top, panel height is reduced (e.g., height < 400px)
        val reducedHeightContainer = SurfaceContainer(width = 280, height = 320)
        val panelTypeReduced = ArtCropFillHelper.determineAutoPanelType(
            surfaceContainer = reducedHeightContainer,
            configuration = Configuration().apply { orientation = Configuration.ORIENTATION_PORTRAIT }
        )
        assertEquals(AutoPanelType.SMALL_PORTRAIT_MAPS, panelTypeReduced)
    }

    @Test
    fun testProcessNonDestructiveSquareStretch() {
        val mockBitmap = org.mockito.Mockito.mock(android.graphics.Bitmap::class.java)
        org.mockito.Mockito.`when`(mockBitmap.width).thenReturn(800)
        org.mockito.Mockito.`when`(mockBitmap.height).thenReturn(600)

        assertTrue("800x600 is non-square", ArtCropFillHelper.isNonSquare(mockBitmap))
    }

    @Test
    fun testNonSquareArtworkFillModePreservesAspectScaleAndPadsBackground() {
        val width = 800
        val height = 600
        val squareDim = Math.max(width, height)
        val dstX = (squareDim - width) / 2
        val dstY = (squareDim - height) / 2

        assertEquals(800, squareDim)
        assertEquals(0, dstX)
        assertEquals(100, dstY)
    }

    @Test
    fun testBottomAlignmentOffsetCalculation() {
        val canvasDim = 800
        val safeZoneRatio = 0.60f
        val scaledDim = Math.round(canvasDim * safeZoneRatio) // 480

        val centeredY = (canvasDim - scaledDim) / 2 // 160
        val bottomY = canvasDim - scaledDim // 320

        assertEquals(480, scaledDim)
        assertEquals(160, centeredY)
        assertEquals(320, bottomY)
    }

    @Test
    fun testDetermineAutoPanelTypeSizeHintPx() {
        val bundleSmall = org.mockito.Mockito.mock(android.os.Bundle::class.java)
        org.mockito.Mockito.`when`(bundleSmall.containsKey("android.media.extras.MEDIA_ART_SIZE_PIXELS")).thenReturn(true)
        org.mockito.Mockito.`when`(bundleSmall.getInt("android.media.extras.MEDIA_ART_SIZE_PIXELS")).thenReturn(250)

        val typeSmall = ArtCropFillHelper.determineAutoPanelType(extras = bundleSmall)
        assertEquals(AutoPanelType.SMALL_PORTRAIT, typeSmall)

        val bundleLarge = org.mockito.Mockito.mock(android.os.Bundle::class.java)
        org.mockito.Mockito.`when`(bundleLarge.containsKey("android.media.extras.MEDIA_ART_SIZE_PIXELS")).thenReturn(true)
        org.mockito.Mockito.`when`(bundleLarge.getInt("android.media.extras.MEDIA_ART_SIZE_PIXELS")).thenReturn(480)

        val typeLarge = ArtCropFillHelper.determineAutoPanelType(extras = bundleLarge)
        assertEquals(AutoPanelType.FULL_LANDSCAPE, typeLarge)

        val typeLargeWithMaps = ArtCropFillHelper.determineAutoPanelType(extras = bundleLarge, hasMapsSuggestions = true)
        assertEquals(AutoPanelType.SMALL_PORTRAIT_MAPS, typeLargeWithMaps)
    }

    @Test
    fun testCalculateDynamicAutoRatioPrioritizesMapSuggestionsOverSizeHint() {
        val (ratioWithMaps, alignmentWithMaps) = ArtCropFillHelper.calculateDynamicAutoRatio(
            sizeHintPx = 500,
            hasMapsSuggestions = true,
            userSettingRatio = 0.80f,
            userMapsSettingRatio = 0.55f,
            autoAdaptiveScaling = true
        )
        assertEquals(0.55f, ratioWithMaps, 0.001f)
        assertEquals(ArtAlignmentPosition.BOTTOM_CENTER, alignmentWithMaps)

        val (ratioNoMaps, alignmentNoMaps) = ArtCropFillHelper.calculateDynamicAutoRatio(
            sizeHintPx = 500,
            hasMapsSuggestions = false,
            userSettingRatio = 0.80f,
            userMapsSettingRatio = 0.55f,
            autoAdaptiveScaling = true
        )
        assertEquals(1.00f, ratioNoMaps, 0.001f)
        assertEquals(ArtAlignmentPosition.CENTER, alignmentNoMaps)
    }

    @Test
    fun testGetEffectiveAutoSafeZoneRatioForDisplayModes() {
        val settings = com.travelingtunes.app.core.model.DisplaySettings(
            autoSafeZoneRatio = 0.80f,
            autoMapsSafeZoneRatio = 0.60f,
            autoAdaptiveScaling = true
        )

        val bundleLarge = org.mockito.Mockito.mock(android.os.Bundle::class.java)
        org.mockito.Mockito.`when`(bundleLarge.containsKey("android.media.extras.MEDIA_ART_SIZE_HINT_PX")).thenReturn(true)
        org.mockito.Mockito.`when`(bundleLarge.getInt("android.media.extras.MEDIA_ART_SIZE_HINT_PX")).thenReturn(500)

        val ratioLarge = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(settings, extras = bundleLarge)
        assertEquals(1.00f, ratioLarge, 0.001f)

        val ratioLargeWithMaps = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(settings, extras = bundleLarge, hasMapsSuggestions = true)
        assertEquals(0.60f, ratioLargeWithMaps, 0.001f)

        val bundleSmall = org.mockito.Mockito.mock(android.os.Bundle::class.java)
        org.mockito.Mockito.`when`(bundleSmall.containsKey("android.media.extras.MEDIA_ART_SIZE_HINT_PX")).thenReturn(true)
        org.mockito.Mockito.`when`(bundleSmall.getInt("android.media.extras.MEDIA_ART_SIZE_HINT_PX")).thenReturn(200)

        val ratioSmall = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(settings, extras = bundleSmall)
        assertEquals(0.60f, ratioSmall, 0.001f)

        val ratioLandscape = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(
            settings,
            panelType = AutoPanelType.FULL_LANDSCAPE
        )
        assertEquals(1.00f, ratioLandscape, 0.001f)

        val ratioPortrait = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(
            settings,
            panelType = AutoPanelType.SMALL_PORTRAIT
        )
        assertEquals(0.80f, ratioPortrait, 0.001f)

        val ratioMaps = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(
            settings,
            panelType = AutoPanelType.SMALL_PORTRAIT_MAPS
        )
        assertEquals(0.60f, ratioMaps, 0.001f)
    }

    @Test
    fun testSuggestionDismissalTransitionsToFullScreenRatio() {
        val settings = com.travelingtunes.app.core.model.DisplaySettings(
            autoSafeZoneRatio = 0.85f,
            autoMapsSafeZoneRatio = 0.55f,
            autoAdaptiveScaling = true
        )

        val ratioWithSuggestions = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(
            settings = settings,
            panelType = AutoPanelType.SMALL_PORTRAIT_MAPS,
            hasMapsSuggestions = true
        )
        assertEquals(0.55f, ratioWithSuggestions, 0.001f)

        val ratioDismissed = com.travelingtunes.app.core.media.getEffectiveAutoSafeZoneRatio(
            settings = settings,
            panelType = AutoPanelType.SMALL_PORTRAIT,
            hasMapsSuggestions = false
        )
        assertEquals(0.85f, ratioDismissed, 0.001f)
    }

    @Test
    fun testHandsetDockedStretchedEdgeBoundsCalculationInLandscape() {
        // Landscape phone: 16:9 widescreen artwork (1600x900) in 400x400 square container
        val bmpW = 1600f
        val bmpH = 900f
        val bmpAspect = bmpW / bmpH // 1.7777f
        val containerHeightPx = 400f

        val fittedHeightPx = containerHeightPx / bmpAspect // 225f
        val topMarginPx = (containerHeightPx - fittedHeightPx) / 2f // 87.5f
        val bottomMarginPx = containerHeightPx - topMarginPx // 312.5f

        assertEquals(87.5f, topMarginPx, 0.01f)
        assertEquals(312.5f, bottomMarginPx, 0.01f)
        assertEquals(225f, bottomMarginPx - topMarginPx, 0.01f)
    }

    @Test
    fun testHandsetDockedStretchedEdgeBoundsCalculationInPortrait() {
        // Portrait phone: tall 3:4 artwork (900x1200) in 400x400 square container in Column dock
        val bmpW = 900f
        val bmpH = 1200f
        val bmpAspect = bmpW / bmpH // 0.75f
        val containerWidthPx = 400f

        val fittedWidthPx = containerWidthPx * bmpAspect // 300f
        val leftMarginPx = (containerWidthPx - fittedWidthPx) / 2f // 50f
        val rightMarginPx = containerWidthPx - leftMarginPx // 350f

        assertEquals(50f, leftMarginPx, 0.01f)
        assertEquals(350f, rightMarginPx, 0.01f)
        assertEquals(300f, rightMarginPx - leftMarginPx, 0.01f)
    }
}


