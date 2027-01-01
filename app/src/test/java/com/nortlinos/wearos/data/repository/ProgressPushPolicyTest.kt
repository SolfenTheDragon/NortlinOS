package com.nortlinos.wearos.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressPushPolicyTest {
    @Test
    fun itemRefusalsDoNotStopTheSync() {
        for (code in listOf(400, 403, 404)) assertTrue("$code", ProgressPushPolicy.isItemRefusal(code))
    }

    @Test
    fun sessionAndServerFailuresStopTheSync() {
        for (code in listOf(200, 401, 429, 500, 502)) {
            assertFalse("$code", ProgressPushPolicy.isItemRefusal(code))
        }
    }
}
