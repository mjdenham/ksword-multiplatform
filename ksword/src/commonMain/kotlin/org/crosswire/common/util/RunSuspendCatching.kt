package org.crosswire.common.util

import kotlinx.coroutines.CancellationException

/** Like [runCatching], but a cancel is passed on, not turned into a failure. */
inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
