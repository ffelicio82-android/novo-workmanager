package br.com.nukes.novoworkmanager.core.result

import br.com.nukes.novoworkmanager.core.error.DomainException

sealed class DomainResult<out T> {
    data class Success<T>(val data: T) : DomainResult<T>()
    data class Failure(val error: DomainException) : DomainResult<Nothing>()
}