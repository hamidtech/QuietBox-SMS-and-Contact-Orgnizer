package com.example

import org.junit.Assert.*
import com.example.data.updates.QuietBoxUpdates
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONArray
import org.json.JSONObject
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietBoxUpdatesTest {
    @Test
    fun updateComparisonHandlesNumericVersionsAndRejectsPrereleases() {
        assertTrue(QuietBoxUpdates.isNewer("v2.10", "2.2"))
        assertTrue(QuietBoxUpdates.isNewer("v2.9.0", "2.9.0-rc.1"))
        assertFalse(QuietBoxUpdates.isNewer("v2.8.1", "2.9.0-rc.1"))
        assertFalse(QuietBoxUpdates.isNewer("v2.9.0-rc.2", "2.9.0-rc.1"))
        assertTrue(QuietBoxUpdates.isNewer("v2.2.1", "2.2"))
        assertFalse(QuietBoxUpdates.isNewer("v2.2.0", "2.2"))
        assertFalse(QuietBoxUpdates.isNewer("v2.1", "2.2"))
        assertFalse(QuietBoxUpdates.isNewer("v3.0-beta", "2.2"))
    }

    @Test
    fun newerStableReleaseOpensItsPageRatherThanItsAsset() {
        val release = release("v2.10.0")
        assertEquals(
            "${QuietBoxUpdates.REPOSITORY}/releases/tag/v2.10.0",
            QuietBoxUpdates.releasePage(release, "2.8.1")
        )
        assertNull(QuietBoxUpdates.releasePage(release, "2.10.0"))
        assertNull(QuietBoxUpdates.releasePage(release.put("prerelease", true), "2.8.1"))
        assertNull(QuietBoxUpdates.releasePage(release.put("prerelease", false).put("draft", true), "2.8.1"))
        assertNull(QuietBoxUpdates.releasePage(release("v2.10.0/elsewhere"), "2.8.1"))
    }

    @Test
    fun updateRejectsAnAssetFromAnUnexpectedHost() {
        val release = release("v2.10.0")
        release.getJSONArray("assets").getJSONObject(0)
            .put("browser_download_url", "https://example.invalid/QuietBox.apk")
        assertThrows(IOException::class.java) { QuietBoxUpdates.releasePage(release, "2.8.1") }
    }

    private fun release(tag: String): JSONObject = JSONObject()
        .put("tag_name", tag)
        .put("html_url", "https://example.invalid")
        .put("assets", JSONArray().put(JSONObject()
            .put("name", "QuietBox.apk")
            .put("digest", "sha256:" + "a".repeat(64))
            .put("size", 1024)
            .put("browser_download_url", "${QuietBoxUpdates.REPOSITORY}/releases/download/$tag/QuietBox.apk")))
}
