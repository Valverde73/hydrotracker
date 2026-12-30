package com.hydrotrack.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun `compares semantic versions in ascending order ignoring v prefix`() {
        assertTrue(VersionComparator.isNewer("1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewer("1.2.0", "1.0.1"))
        assertTrue(VersionComparator.isNewer("1.10.0", "1.2.0"))
        assertTrue(VersionComparator.isNewer("2.0.0", "1.99.99"))

        assertTrue(VersionComparator.isNewer("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewer("V1.2.0", "v1.0.9"))
        assertEquals(0, VersionComparator.compare("v1.2.0", "1.2.0"))
    }

    @Test
    fun `returns false for equal or older versions`() {
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.1"))
        assertFalse(VersionComparator.isNewer("v1.1.9", "1.2.0"))
    }

    @Test
    fun `handles varying segment lengths and pre-releases`() {
        assertEquals(0, VersionComparator.compare("1.2", "1.2.0"))
        assertTrue(VersionComparator.isNewer("1.2.0.1", "1.2.0"))
        assertTrue(VersionComparator.isNewer("1.2.0", "1.2.0-beta.1"))
        assertTrue(VersionComparator.isNewer("1.2.0-beta.2", "1.2.0-beta.1"))
        assertFalse(VersionComparator.isNewer("1.2.0-rc.1", "1.2.0"))
        assertEquals(0, VersionComparator.compare("v1.2.0+build.12", "1.2.0"))
    }

    @Test
    fun `parseReleaseJson extracts tag notes and first apk asset`() {
        val sampleJson = """
            {
              "tag_name": "v1.2.0",
              "name": "HydroTrack v1.2.0",
              "body": "Personalización del widget y mejoras.",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt",
                  "size": 128
                },
                {
                  "name": "HydroTrack-debug.apk",
                  "browser_download_url": "https://github.com/Valverde73/hydrotracker/releases/download/v1.2.0/HydroTrack-debug.apk",
                  "size": 12345678
                }
              ]
            }
        """.trimIndent()

        val release = GitHubReleaseClient().parseReleaseJson(sampleJson)
        assertNotNull(release)
        assertEquals("v1.2.0", release!!.tagName)
        assertEquals("HydroTrack v1.2.0", release.releaseName)
        assertEquals("Personalización del widget y mejoras.", release.releaseNotes)
        assertEquals("HydroTrack-debug.apk", release.apkFileName)
        assertEquals(
            "https://github.com/Valverde73/hydrotracker/releases/download/v1.2.0/HydroTrack-debug.apk",
            release.apkDownloadUrl
        )
        assertEquals(12345678L, release.apkSizeBytes)
    }

    @Test
    fun `parseReleaseJson returns null when release has no apk asset`() {
        val noApkJson = """
            {
              "tag_name": "v1.2.0",
              "body": "Solo notas",
              "assets": [
                {
                  "name": "source.zip",
                  "browser_download_url": "https://example.com/source.zip",
                  "size": 4096
                }
              ]
            }
        """.trimIndent()

        assertNull(GitHubReleaseClient().parseReleaseJson(noApkJson))
    }
}
