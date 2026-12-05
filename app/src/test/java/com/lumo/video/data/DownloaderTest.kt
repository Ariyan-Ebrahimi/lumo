package com.lumo.video.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloaderTest {

    @Test
    fun extractsLinkFromSharedText() {
        assertEquals("https://www.instagram.com/reel/abc123/", extractUrl("Check this out! https://www.instagram.com/reel/abc123/"))
        assertEquals("https://vm.tiktok.com/ZM123/", extractUrl("https://vm.tiktok.com/ZM123/."))
        assertNull(extractUrl("no link here"))
    }

    @Test
    fun detectsSource() {
        assertEquals(Source.Instagram, sourceOf("https://www.instagram.com/p/xyz/"))
        assertEquals(Source.TikTok, sourceOf("https://www.tiktok.com/@a/video/1"))
        assertEquals(Source.YouTube, sourceOf("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(Source.Other, sourceOf("https://example.com/v.mp4"))
    }
}
