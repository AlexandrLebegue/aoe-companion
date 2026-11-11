package dev.proxboss.aoe.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloaderTest {
    @Test
    fun receivedSizeMatchingExpectedIsAccepted() {
        assertTrue(UpdateDownloader.sizeMatches(expectedBytes = 4_096, actualBytes = 4_096))
    }

    @Test
    fun receivedSizeDifferentFromExpectedIsRejected() {
        assertFalse(UpdateDownloader.sizeMatches(expectedBytes = 4_096, actualBytes = 4_095))
        assertFalse(UpdateDownloader.sizeMatches(expectedBytes = 4_096, actualBytes = 4_097))
    }

    @Test
    fun unknownExpectedSizeIsRejected() {
        assertFalse(UpdateDownloader.sizeMatches(expectedBytes = 0, actualBytes = 0))
        assertFalse(UpdateDownloader.sizeMatches(expectedBytes = -1, actualBytes = 4_096))
    }
}
