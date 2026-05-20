package br.com.nukes.novoworkmanager.core.execution

import br.com.nukes.novoworkmanager.core.error.ErrorMapper
import br.com.nukes.novoworkmanager.core.result.DomainResult
import org.koin.core.annotation.Single
import kotlin.coroutines.cancellation.CancellationException

@Single
class SafeCall(val errorMapper: ErrorMapper) {
    suspend inline fun <T> execute(
        crossinline block: suspend () -> T
    ): DomainResult<T> {
        return try {
            DomainResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DomainResult.Failure(errorMapper.toError(e))
        }
    }
}