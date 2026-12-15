package org.crosswire.common.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RunSuspendCatchingTest {
    @Test
    fun returnsTheValue() = runTest {
        assertEquals(3, runSuspendCatching { 3 }.getOrNull())
    }

    @Test
    fun turnsAFailureIntoAResult() = runTest {
        val result = runSuspendCatching { error("no network") }

        assertEquals("no network", result.exceptionOrNull()?.message)
    }

    @Test
    fun passesACancelOn() = runTest {
        assertFailsWith<CancellationException> {
            runSuspendCatching { throw CancellationException("caller went away") }
        }
    }
}
