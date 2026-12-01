package org.hogwarts.android.feature.assignments.data.repository

import java.io.IOException

/** Why a hand-in did not go through, in terms the screen can word. */
enum class SubmitError { Offline, NotOpen, AlreadyGraded, Stale, NotInClass, Invalid, TooLarge, Unsupported, Server }

class SubmitException(val kind: SubmitError, cause: Throwable? = null) : Exception(kind.name, cause)

/** The server's stable codes (`REFUSALS` in the submissions route) and status classes. */
internal fun submitErrorFor(httpCode: Int, errorCode: String?): SubmitError = when (errorCode) {
    "NOT_OPEN" -> SubmitError.NotOpen
    "ALREADY_GRADED" -> SubmitError.AlreadyGraded
    "STALE" -> SubmitError.Stale
    "NOT_IN_CLASS", "NOT_STUDENT" -> SubmitError.NotInClass
    else -> when (httpCode) {
        400 -> SubmitError.Invalid
        else -> SubmitError.Server
    }
}

/** A failure to reach the server at all is "offline"; everything else keeps its own kind. */
internal fun submitErrorFor(error: Throwable): SubmitError = when (error) {
    is SubmitException -> error.kind
    is IOException -> SubmitError.Offline
    else -> SubmitError.Server
}
