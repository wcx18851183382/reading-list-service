package com.readinglist.client

import com.readinglist.shared.ErrorResponse

/**
 * Every way a command can fail once the arguments are valid.
 *
 * The three kinds are kept apart because they need different exit codes: a stopped service is not
 * the same kind of accident as a rejected request, and a script that drives this client has to be
 * able to tell them apart without parsing the message.
 */
sealed class ClientFailure(message: String) : Exception(message) {
    /** The service did not answer at all: wrong port, not started, network down. */
    class NotReachable(val baseUrl: String) : ClientFailure(
        "cannot reach the service at $baseUrl. Start the service jar, or pass --base-url with the address it listens on.",
    )

    /** The service answered with a status outside 2xx and the error body defined by the contract. */
    class Rejected(val status: Int, val error: ErrorResponse) : ClientFailure(
        rejectionMessage(status, error),
    )

    /** The service answered with a status outside 2xx and a body this client cannot read. */
    class Unreadable(val status: Int) : ClientFailure(
        "the service answered with status $status and a body this client cannot read",
    )

    /** Exit code for this failure: 3 when the service is not there, 2 when it refused the request. */
    val exitCode: Int
        get() =
            when (this) {
                is NotReachable -> 3
                is Rejected -> 2
                is Unreadable -> 1
            }
}

private fun rejectionMessage(
    status: Int,
    error: ErrorResponse,
): String {
    val head = "the service rejected the request (status $status, ${error.error})"
    if (error.details.isEmpty()) {
        return head
    }
    val details = error.details.joinToString(separator = "; ")
    return "$head: $details"
}
