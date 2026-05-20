package br.com.nukes.novoworkmanager.core.error

sealed class NetworkException(
    open val code: Int? = null,
    override val isRetryable: Boolean = false,
    message: String? = null,
    cause: Throwable? = null
) : DomainException(message, cause) {
    // 4xx
    data class ClientError(
        override val code: Int,
        override val message: String? = null,
        override val cause: Throwable? = null
    ) : NetworkException(code, false, message, cause)

    data class Unauthorized(
        override val message: String? = null,
        override val cause: Throwable? = null
    ) : NetworkException(401, false, message, cause)

    // 5xx
    data class ServerError(
        override val code: Int,
        override val message: String? = null,
        override val cause: Throwable? = null
    ) : NetworkException(code, true, message, cause)

    // Rede
    data class NetworkUnavailable(
        override val message: String? = null,
        override val cause: Throwable? = null
    ) : NetworkException(null, true, message, cause)

    data class Timeout(
        override val message: String? = null,
        override val cause: Throwable? = null
    ) : NetworkException(null, true, message, cause)
}