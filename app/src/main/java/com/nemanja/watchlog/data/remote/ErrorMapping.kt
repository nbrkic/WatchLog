package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.domain.model.AppException
import com.nemanja.watchlog.domain.model.ErrorKind
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import kotlin.coroutines.cancellation.CancellationException

fun httpErrorKind(code: Int): ErrorKind = when (code) {
    401, 403 -> ErrorKind.UNAUTHORIZED
    404 -> ErrorKind.NOT_FOUND
    429 -> ErrorKind.RATE_LIMITED
    in 500..599 -> ErrorKind.SERVER
    else -> ErrorKind.UNKNOWN
}

/** Sorts any exception a TMDB call can throw into an [AppException] the UI can explain. */
fun Throwable.toAppException(): AppException = when (this) {
    is AppException -> this
    is HttpException -> AppException(httpErrorKind(code()), this)
    // SocketTimeoutException is an InterruptedIOException, so this must come before the generic IOException.
    is InterruptedIOException -> AppException(ErrorKind.TIMEOUT, this)
    is IOException -> AppException(ErrorKind.NETWORK, this)
    else -> AppException(ErrorKind.UNKNOWN, this)
}

/**
 * Runs a network call and returns its result, or a failure carrying an [AppException]. Cancellation is
 * rethrown: a search that was superseded by a newer one must not show up as an error.
 */
suspend inline fun <T> apiCall(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toAppException())
    }
