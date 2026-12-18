package com.slouka.app.ui.adaptive

import androidx.window.core.layout.WindowSizeClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppWindowInfoTest {
    @Test
    fun narrowWindowsKeepBottomNavigation() {
        assertFalse(AppWindowInfo.fromSize(599.9f, 920f).useNavigationRail)
        assertFalse(AppWindowInfo.fromSize(390f, 350f).useNavigationRail)
    }

    @Test
    fun mediumWidthWindowsUseTheRail() {
        val window = AppWindowInfo.fromSize(600f, 480f)
        assertTrue(window.useNavigationRail)
        assertTrue(window.useFloatingActions)
        assertFalse(window.compactHeight)
    }

    @Test
    fun editorsFloatOnlyWithEnoughWidthAndHeight() {
        assertFalse(AppWindowInfo.fromSize(599f, 1000f).useFloatingDialogs)
        assertFalse(AppWindowInfo.fromSize(945f, 479f).useFloatingDialogs)
        assertTrue(AppWindowInfo.fromSize(600f, 480f).useFloatingDialogs)
        assertTrue(AppWindowInfo.fromSize(1344f, 806f).useFloatingDialogs)
    }

    @Test
    fun decksAndCardsShareWideWindowsInBothOrientations() {
        assertFalse(AppWindowInfo.fromSize(599f, 920f).useDeckPanes)
        assertTrue(AppWindowInfo.fromSize(600f, 390f).useDeckPanes)
        assertTrue(AppWindowInfo.fromSize(806f, 1344f).useDeckPanes)
        assertTrue(AppWindowInfo.fromSize(1344f, 806f).useDeckPanes)
    }

    @Test
    fun authKeepsTheHeaderBesideTheFormOnLandscapePhonesAndTablets() {
        assertFalse(AppWindowInfo.fromSize(436f, 945f).useAuthPanes)
        assertFalse(AppWindowInfo.fromSize(599f, 400f).useAuthPanes)
        assertTrue(AppWindowInfo.fromSize(600f, 820f).useAuthPanes)
        assertTrue(AppWindowInfo.fromSize(945f, 436f).useAuthPanes)
        assertTrue(AppWindowInfo.fromSize(806f, 1344f).useAuthPanes)
        assertTrue(AppWindowInfo.fromSize(1344f, 806f).useAuthPanes)
    }

    @Test
    fun accountKeepsTheSectionListBesideDetailsFromMediumWidth() {
        assertFalse(AppWindowInfo.fromSize(436f, 945f).useAccountPanes)
        assertFalse(AppWindowInfo.fromSize(599f, 720f).useAccountPanes)
        assertTrue(AppWindowInfo.fromSize(600f, 800f).useAccountPanes)
        assertTrue(AppWindowInfo.fromSize(945f, 436f).useAccountPanes)
        assertTrue(AppWindowInfo.fromSize(806f, 1344f).useAccountPanes)
        assertTrue(AppWindowInfo.fromSize(1344f, 806f).useAccountPanes)
    }

    @Test
    fun practiceUsesSideBySideControlsOnLandscapePhonesAndTablets() {
        assertFalse(AppWindowInfo.fromSize(436f, 945f).usePracticePanes)
        assertFalse(AppWindowInfo.fromSize(599f, 720f).usePracticePanes)
        assertTrue(AppWindowInfo.fromSize(600f, 800f).usePracticePanes)
        assertTrue(AppWindowInfo.fromSize(945f, 436f).usePracticePanes)
        assertTrue(AppWindowInfo.fromSize(806f, 1344f).usePracticePanes)
        assertTrue(AppWindowInfo.fromSize(1344f, 806f).usePracticePanes)
    }

    @Test
    fun deckCreationMovesFromFabToListOrHeader() {
        assertEquals(DeckCreationPlacement.FAB, AppWindowInfo.fromSize(436f, 945f).deckCreation)
        assertEquals(DeckCreationPlacement.LIST, AppWindowInfo.fromSize(945f, 436f).deckCreation)
        assertEquals(DeckCreationPlacement.HEADER, AppWindowInfo.fromSize(806f, 1344f).deckCreation)
        assertEquals(DeckCreationPlacement.HEADER, AppWindowInfo.fromSize(1344f, 806f).deckCreation)
    }

    @Test
    fun onlyAnInlineActionOffsetsExistingDeckIndices() {
        for (placement in DeckCreationPlacement.entries) {
            assertEquals(-1, placement.listIndex(-1))
            val offset = if (placement == DeckCreationPlacement.LIST) 1 else 0
            assertEquals(offset, placement.listIndex(0))
            assertEquals(7 + offset, placement.listIndex(7))
        }
    }

    @Test
    fun editorActionsFloatOnlyInWideFullScreenEditors() {
        assertFalse(AppWindowInfo.fromSize(599f, 390f).useFloatingEditorActions)
        assertTrue(AppWindowInfo.fromSize(600f, 479f).useFloatingEditorActions)
        assertFalse(AppWindowInfo.fromSize(600f, 480f).useFloatingEditorActions)
        assertFalse(AppWindowInfo.fromSize(806f, 1344f).useFloatingEditorActions)
        assertFalse(AppWindowInfo.fromSize(1344f, 806f).useFloatingEditorActions)
    }

    @Test
    fun landscapePhoneUsesCompactRail() {
        val window = AppWindowInfo.fromSize(945f, 436f)
        assertTrue(window.useNavigationRail)
        assertTrue(window.useFloatingActions)
        assertTrue(window.compactHeight)
        assertFalse(window.useFloatingDialogs)
    }

    @Test
    fun tabletKeepsLabelsAcrossRotation() {
        val portrait = AppWindowInfo.fromSize(806f, 1344f)
        val landscape = AppWindowInfo.fromSize(1344f, 806f)
        for (window in listOf(portrait, landscape)) {
            assertTrue(window.useNavigationRail)
            assertTrue(window.useFloatingActions)
            assertFalse(window.compactHeight)
        }
        assertTrue(landscape.sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND))
    }
}
