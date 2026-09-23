package com.nemanja.watchlog.domain.model

/** What went wrong, in terms a user can act on. The UI turns each kind into a message in their language. */
enum class ErrorKind {
    /** No connection, DNS failure, connection reset: the request never got an answer. */
    NETWORK,
    TIMEOUT,
    RATE_LIMITED,
    SERVER,
    NOT_FOUND,
    UNAUTHORIZED,
    UNKNOWN
}

/** A failed data-source call, classified. The original exception is kept as [cause] for debugging. */
class AppException(val kind: ErrorKind, cause: Throwable? = null) : Exception(kind.name, cause)

fun Throwable.errorKind(): ErrorKind = (this as? AppException)?.kind ?: ErrorKind.UNKNOWN
