package com.nemanja.watchlog.data.remote

import okhttp3.Interceptor
import okhttp3.Response

private const val MAX_RETRIES = 2
private const val MAX_WAIT_MS = 5_000L

/**
 * How long to wait before retry number [attempt] (1-based) of a throttled request, or null to give up.
 * TMDB says how long to back off in `Retry-After` (seconds); without it, wait a growing second or two.
 * The wait is capped so a screen never hangs for long on a request the user is watching.
 */
fun retryDelayMillis(retryAfterSeconds: String?, attempt: Int): Long? {
    if (attempt > MAX_RETRIES) return null
    val requested = retryAfterSeconds?.trim()?.toLongOrNull()?.takeIf { it >= 0 }?.times(1_000L)
    return (requested ?: (1_000L * attempt)).coerceAtMost(MAX_WAIT_MS)
}

/** Waits and retries when TMDB answers 429 (rate limited) or 503 (temporarily unavailable). */
class RetryInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var attempt = 0
        while (response.code == 429 || response.code == 503) {
            attempt++
            val delay = retryDelayMillis(response.header("Retry-After"), attempt) ?: break
            response.close()
            try {
                Thread.sleep(delay)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw java.io.InterruptedIOException("Interrupted while waiting to retry")
            }
            response = chain.proceed(chain.request())
        }
        return response
    }
}
