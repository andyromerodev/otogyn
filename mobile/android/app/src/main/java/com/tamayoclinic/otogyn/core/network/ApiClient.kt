package com.tamayoclinic.otogyn.core.network

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.session.TokenStorage
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

enum class HttpMethod { GET, POST, PUT, PATCH, DELETE }

data class ApiRequest(
    val method: HttpMethod,
    val path: String,
    val query: Map<String, String> = emptyMap(),
    val body: String? = null,
    val requiresAuth: Boolean = true,
    /** Keeps the answer as raw bytes, for files. */
    val binary: Boolean = false,
)

/** Header names are lowercase. A binary request fills [bytes] and leaves [body] empty. */
class ApiResponse(val body: String, val headers: Map<String, String>, val bytes: ByteArray = ByteArray(0))

private const val TIMEOUT_SECONDS = 20L

/** [onSessionExpired] is called from a background thread. */
class ApiClient internal constructor(
    baseUrl: String,
    private val tokenStorage: TokenStorage,
    private val onSessionExpired: () -> Unit,
    callTimeoutMillis: Long,
) {
    constructor(baseUrl: String, tokenStorage: TokenStorage, onSessionExpired: () -> Unit) :
        this(baseUrl, tokenStorage, onSessionExpired, TimeUnit.SECONDS.toMillis(TIMEOUT_SECONDS))

    private val baseUrl = baseUrl.toHttpUrl()

    // OkHttp defaults to no cookie jar and no cache; the API relies on both staying off.
    private val httpClient = OkHttpClient.Builder()
        // Limit for the whole call; the per-operation timeouts below never extend it.
        .callTimeout(callTimeoutMillis, TimeUnit.MILLISECONDS)
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        // The API never redirects; following one could send the request somewhere else.
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun send(request: ApiRequest): ApiResponse = withContext(Dispatchers.IO) {
        val token = if (request.requiresAuth) tokenStorage.read() else null
        val result = execute(httpClient.newCall(request.toHttpRequest(token)), request.binary)

        if (result.code in 200..299) {
            ApiResponse(result.body, result.headers, result.bytes)
        } else {
            if (result.code == 401 && request.requiresAuth) expireSession(token)
            throw errorFor(result.code, result.body)
        }
    }

    private fun ApiRequest.toHttpRequest(token: String?): Request {
        val url = baseUrl.newBuilder()
            .addPathSegments(path.removePrefix("/"))
            .apply { query.forEach { (name, value) -> addQueryParameter(name, value) } }
            .build()
        return Request.Builder()
            .url(url)
            .method(method.name, requestBody())
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .build()
    }

    private fun ApiRequest.requestBody(): RequestBody? = when {
        body != null -> body.toByteArray().toRequestBody("application/json".toMediaType())
        method == HttpMethod.GET || method == HttpMethod.DELETE -> null
        else -> ByteArray(0).toRequestBody()
    }

    private class RawResponse(val code: Int, val body: String, val headers: Map<String, String>, val bytes: ByteArray)

    private suspend fun execute(call: Call, binary: Boolean): RawResponse = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(
            object : Callback {
                // After a cancellation the continuation ignores this failure.
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(AppError.Network)
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        val raw = response.use {
                            // An error answer is always read as text, for its message.
                            val keepsBytes = binary && it.isSuccessful
                            RawResponse(
                                code = it.code,
                                body = if (keepsBytes) "" else it.body.string(),
                                bytes = if (keepsBytes) it.body.bytes() else ByteArray(0),
                                headers = it.headers.names().associate { name ->
                                    name.lowercase() to it.headers.values(name).joinToString(", ")
                                },
                            )
                        }
                        continuation.resume(raw)
                    } catch (_: IOException) {
                        continuation.resumeWithException(AppError.Network)
                    }
                }
            },
        )
    }

    /**
     * A late 401 for a previous token must not sign out the current session.
     * [sentToken] is null when the stored token was lost; the UI still has to hear about it.
     */
    private fun expireSession(sentToken: String?) {
        // Same monitor as the storage operations, so no save() fits between read and clear.
        synchronized(tokenStorage) {
            if (tokenStorage.read() != sentToken) return
            tokenStorage.clear()
        }
        onSessionExpired()
    }

    private fun errorFor(code: Int, body: String): AppError = when (code) {
        401 -> AppError.Unauthorized
        403 -> AppError.Forbidden
        404 -> AppError.NotFound
        in 400..499 -> messageFrom(body)?.let(AppError::Validation) ?: AppError.Server
        else -> AppError.Server
    }

    private fun messageFrom(body: String): String? {
        val json = try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (_: SerializationException) {
            null
        } ?: return null
        // `message` keeps the accents that `statusMessage` loses in the HTTP status line.
        val (message, statusMessage) = listOf("message", "statusMessage").map { key ->
            (json[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
        }
        return message?.takeUnless { it == GENERIC_MESSAGE } ?: statusMessage
    }

    private companion object {
        /** What the backend puts in `message` when only `statusMessage` explains the error. */
        const val GENERIC_MESSAGE = "Server Error"
    }
}
