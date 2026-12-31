package com.otaku.lyriway.core.data

import com.otaku.lyriway.core.domain.DataError.Network
import com.otaku.lyriway.core.domain.Error
import com.otaku.lyriway.core.domain.Result
import io.ktor.client.HttpClient
import io.ktor.client.call.*
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import org.koin.dsl.onClose
import java.io.IOException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException

internal object HttpClientFactory {
    fun create(engine: HttpClientEngine) = HttpClient(engine) {
        expectSuccess = false
        followRedirects = false
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 5_000
            socketTimeoutMillis = 10_000
        }
    }
}

internal val coreDataModule = module {
    single<HttpClientEngine> { OkHttp.create() } onClose { it?.close() }
    single { HttpClientFactory.create(get()) } onClose { it?.close() }
}

internal sealed interface HttpFailure : Error {
    data object Missing : HttpFailure
    data class Failure(val cause: Network, val retryAfterMs: Long? = null) : HttpFailure
}

internal suspend inline fun <reified T : Any> safeGet(
    request: () -> HttpResponse
): Result<T, HttpFailure> {
    try {
        val response = request()
        return when (response.status.value) {
            204, 404 -> Result.Failure(HttpFailure.Missing)
            in 200..299 -> Result.Success(response.body<T>())
            408 -> Result.Failure(HttpFailure.Failure(Network.TIMEOUT))
            429 -> {
                val seconds = response.headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull()
                    ?.takeIf { it in 0..Long.MAX_VALUE / 1000 }
                Result.Failure(HttpFailure.Failure(Network.RATE_LIMITED, seconds?.times(1000)))
            }
            in 500..599 -> Result.Failure(HttpFailure.Failure(Network.SERVER))
            else -> Result.Failure(HttpFailure.Failure(Network.UNKNOWN))
        }
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        currentCoroutineContext().ensureActive()
        val cause = when (e) {
            is HttpRequestTimeoutException, is ConnectTimeoutException,
            is SocketTimeoutException, is java.net.SocketTimeoutException -> Network.TIMEOUT
            is UnknownHostException, is UnresolvedAddressException,
            is java.net.ConnectException, is java.net.NoRouteToHostException -> Network.NO_INTERNET
            is SerializationException, is ContentConvertException,
            is NoTransformationFoundException -> Network.SERIALIZATION
            is IOException -> Network.UNKNOWN
            else -> throw e
        }
        return Result.Failure(HttpFailure.Failure(cause))
    }
}
