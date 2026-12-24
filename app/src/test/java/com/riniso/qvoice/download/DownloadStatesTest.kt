package com.riniso.qvoice.download

import android.app.DownloadManager
import org.junit.Assert.assertEquals
import org.junit.Test

/** What a failed DownloadManager download tells the user (slice 50). */
class DownloadStatesTest {

    @Test
    fun theDownloadServiceFailingIsNotCalledANetworkProblem() {
        // Seen on a phone where QVoice ran in a second (dual-app) profile:
        // Android's download service failed before any network traffic.
        assertEquals(Problem.DOWNLOAD_SERVICE, DownloadStates.problemOf(DownloadManager.ERROR_UNKNOWN))
        assertEquals(Problem.NETWORK, DownloadStates.problemOf(DownloadManager.ERROR_HTTP_DATA_ERROR))
        assertEquals(Problem.NETWORK, DownloadStates.problemOf(403))
        assertEquals(Problem.GONE, DownloadStates.problemOf(404))
        assertEquals(Problem.NO_SPACE, DownloadStates.problemOf(DownloadManager.ERROR_INSUFFICIENT_SPACE))
        assertEquals(Problem.NO_STORAGE, DownloadStates.problemOf(DownloadManager.ERROR_FILE_ERROR))
    }
}
