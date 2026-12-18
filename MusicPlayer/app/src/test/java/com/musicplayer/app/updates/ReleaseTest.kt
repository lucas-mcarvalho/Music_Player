package com.musicplayer.app.updates

import org.junit.Assert.*
import org.junit.Test

class ReleaseTest {
    @Test fun usesSystemAbiOrder() {
        assertEquals("Musica.apk", apkName(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("Musica-32bits.apk", apkName(listOf("armeabi-v7a")))
        assertEquals("Musica-x86_64.apk", apkName(listOf("x86_64", "arm64-v8a")))
        assertNull(apkName(listOf("x86")))
    }

    @Test fun comparesNumbersInsteadOfText() {
        assertTrue(newer("v0.10", "0.9"))
        assertTrue(newer("0.3.1", "0.3"))
        assertTrue(newer("v1.0", "0.9.9"))
        assertFalse(newer("v0.3.0", "0.3"))
        assertFalse(newer("v0.2", "0.3"))
    }

    @Test fun acceptsOnlyStableTags() {
        for (tag in listOf("v0.4-rc1", "../", "", "v3", "0.3.0/other")) {
            assertTrue(runCatching { newer(tag, "0.3") }.isFailure)
        }
    }

    @Test fun constructsTheDownloadOnlyForThisProject() {
        val r = Release("v0.4", "Musica.apk", 100, "sha256:" + "0".repeat(64))
        assertEquals("https://github.com/lucas-mcarvalho/Music_Player/releases/download/v0.4/Musica.apk", r.url)
        assertTrue(runCatching { r.copy(file = "../foreign.apk") }.isFailure)
        assertTrue(runCatching { r.copy(bytes = 0) }.isFailure)
        assertTrue(runCatching { r.copy(bytes = Long.MAX_VALUE) }.isFailure)
        assertTrue(runCatching { r.copy(digest = "sha256:fake") }.isFailure)
    }
}
