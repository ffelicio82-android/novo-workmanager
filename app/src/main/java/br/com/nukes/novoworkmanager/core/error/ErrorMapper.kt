package br.com.nukes.novoworkmanager.core.error

import br.com.nukes.novoworkmanager.core.error.NetworkException.ClientError
import br.com.nukes.novoworkmanager.core.error.NetworkException.NetworkUnavailable
import br.com.nukes.novoworkmanager.core.error.NetworkException.ServerError
import br.com.nukes.novoworkmanager.core.error.NetworkException.Timeout
import br.com.nukes.novoworkmanager.core.error.NetworkException.Unauthorized
import org.koin.core.annotation.Single
import retrofit2.HttpException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

@Single
class ErrorMapper {
    fun toError(throwable: Throwable): DomainException {
        return when (throwable) {
            is HttpException -> handleHttpException(throwable)
            is SocketTimeoutException -> Timeout(throwable.message, throwable)
            is UnknownHostException,
            is ConnectException,
            is SSLException -> NetworkUnavailable(throwable.message, throwable)
            else -> UnknownException(throwable.message, throwable)
        }
    }

    private fun handleHttpException(e: HttpException): DomainException {
        return when (val code = e.code()) {
            401 -> Unauthorized(e.message(), e)
            in 400..499 -> ClientError(code, e.message(), e)
            in 500..599 -> ServerError(code, e.message(), e)
            else -> ClientError(code, e.message(), e)
        }
    }
}