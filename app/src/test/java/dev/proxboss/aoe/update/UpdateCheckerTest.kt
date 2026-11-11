package dev.proxboss.aoe.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun remoteVersionCodeGreaterIsAnUpdate() {
        assertTrue(isUpdateAvailable(localVersionCode = 13, remoteVersionCode = 14))
    }

    @Test
    fun equalVersionCodeIsUpToDate() {
        assertFalse(isUpdateAvailable(localVersionCode = 13, remoteVersionCode = 13))
    }

    @Test
    fun remoteVersionCodeLowerIsUpToDate() {
        assertFalse(isUpdateAvailable(localVersionCode = 13, remoteVersionCode = 12))
    }
}
