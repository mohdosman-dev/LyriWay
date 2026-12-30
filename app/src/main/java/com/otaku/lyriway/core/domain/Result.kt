package com.otaku.lyriway.core.domain

interface Error

sealed interface DataError : Error {
    enum class Network : DataError {
        NO_INTERNET, TIMEOUT, RATE_LIMITED, SERVER, SERIALIZATION, UNKNOWN
    }
}

sealed interface Result<out T, out E : Error> {
    data class Success<T>(val data: T) : Result<T, Nothing>
    data class Failure<E : com.otaku.lyriway.core.domain.Error>(val error: E) : Result<Nothing, E>
}

typealias EmptyResult<E> = Result<Unit, E>

inline fun <T, E : Error, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> =
    when (this) {
        is Result.Success -> Result.Success(transform(data))
        is Result.Failure -> this
    }

inline fun <T, E : Error> Result<T, E>.onSuccess(block: (T) -> Unit) =
    apply { if (this is Result.Success) block(data) }

inline fun <T, E : Error> Result<T, E>.onFailure(block: (E) -> Unit) =
    apply { if (this is Result.Failure) block(error) }

fun <T, E : Error> Result<T, E>.asEmptyResult(): EmptyResult<E> = map { Unit }
