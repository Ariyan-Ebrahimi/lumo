package com.lumo.video.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun categorize() {
        assertEquals(Category.Downloads, categorize("Some Movie", "Download", 2 * 3600_000L))
        assertEquals(Category.Shows, categorize("Ted Lasso S02E05 1080p", "Movies", 30 * 60_000L))
        assertEquals(Category.Shows, categorize("Abyssal Lights Ep.02", "Camera", 18 * 60_000L))
        assertEquals(Category.Movies, categorize("Interstellar", "Movies", 2 * 3600_000L))
        assertEquals(Category.Other, categorize("VID_20260101", "Camera", 40_000L))
        // "Step" contains "ep" but is not an episode marker.
        assertEquals(Category.Other, categorize("Step 3 tutorial", "Camera", 60_000L))
    }

    @Test
    fun formatTime() {
        assertEquals("0:42", formatTime(42_000))
        assertEquals("45:10", formatTime(45 * 60_000L + 10_000))
        assertEquals("2:14:18", formatTime(2 * 3600_000L + 14 * 60_000L + 18_000))
        assertEquals("0:00", formatTime(-5))
    }

    @Test
    fun relativeAge() {
        val day = 86_400_000L
        assertEquals("Added today", relativeAge(0, day - 1))
        assertEquals("Added yesterday", relativeAge(0, day))
        assertEquals("3 days ago", relativeAge(0, 3 * day))
        assertEquals("1 week ago", relativeAge(0, 8 * day))
        assertEquals("2 months ago", relativeAge(0, 61 * day))
    }

    @Test
    fun resolution() {
        assertEquals("4K", resolutionLabel(3840, 2160))
        assertEquals("1080P", resolutionLabel(1080, 1920))
        assertEquals(null, resolutionLabel(0, 0))
    }

    @Test
    fun finished() {
        assertEquals(true, Progress(14_000, 15_400, 0).finished) // short clip, 1.4 s left
        assertEquals(true, Progress(96_000, 100_000, 0).finished)
        assertEquals(false, Progress(60_000, 114_000, 0).finished)
        assertEquals(false, Progress(0, 0, 0).finished)
    }
}
