package br.com.nukes.novoworkmanager.core.error

abstract class DomainException(
    message: String? = null,
    cause: Throwable? = null,
    open val isRetryable: Boolean = false,
) : Exception(message, cause)