package br.com.nukes.novoworkmanager.core.error

class UnknownException(
    override val message: String? = null,
    override val cause: Throwable? = null
) : DomainException(message, cause, false)