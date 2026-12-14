package com.porter.tvremote

import com.porter.tvremote.AdbController.ConnectResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettledConnectResultTest {

    private fun settled(closed: Boolean = false, authTimedOut: Boolean = false, connected: Boolean = false) =
        AdbController.settledConnectResult(closed, authTimedOut, connected)

    @Test
    fun `opens a socket when nothing is settled yet`() {
        assertNull(settled())
    }

    @Test
    fun `puts up no second prompt after one ran out of time`() {
        // The web remote's connect timed out while the service's own connect waited for the lock.
        assertEquals(ConnectResult.NOT_AUTHORIZED, settled(authTimedOut = true))
    }

    @Test
    fun `reuses a connection another caller made while this one waited`() {
        assertEquals(ConnectResult.CONNECTED, settled(connected = true))
    }

    @Test
    fun `a stopped controller connects to nothing`() {
        assertEquals(ConnectResult.FAILED, settled(closed = true))
        assertEquals(ConnectResult.FAILED, settled(closed = true, authTimedOut = true, connected = true))
    }
}
