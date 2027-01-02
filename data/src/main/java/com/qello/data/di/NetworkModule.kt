package com.qello.data.di

import com.qello.data.BuildConfig
import com.qello.data.local.app.AppVersionReader
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.network.AppVersionRejectionNotifier
import com.qello.data.remote.auth.TokenRefresher
import com.qello.data.remote.model.common.ErrorResponse
import com.qello.domain.model.AppVersion
import com.qello.domain.result.AppError
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpCallValidatorConfig
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMessageBuilder
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.IOException
import javax.inject.Qualifier
import javax.inject.Singleton

private const val HEADER_APP_PLATFORM = "X-App-Platform"
private const val HEADER_APP_VERSION = "X-App-Version"
private const val PLATFORM_ANDROID = "ANDROID"
private const val CODE_UNSUPPORTED_APP_VERSION = "APP-APP-001"

/** 우리 API 서버가 아니라, 발급받은 업로드 주소(presigned URL) 등 외부 주소로 직접 요청할 때 쓰는 클라이언트 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class RawHttpClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    internal fun providesNetworkJson(): Json = Json {
        ignoreUnknownKeys = true
    }

    @Provides
    @Singleton
    internal fun providesHttpClient(
        json: Json,
        userPreferencesDataSource: UserPreferencesDataSource,
        tokenRefresher: TokenRefresher,
        appVersionReader: AppVersionReader,
        appVersionRejectionNotifier: AppVersionRejectionNotifier,
    ): HttpClient = HttpClient(OkHttp) {
        val appVersion = appVersionReader.read()

        expectSuccess = false

        defaultRequest {
            url(BuildConfig.BASE_URL)
            appVersionHeaders(appVersion)
        }

        install(ContentNegotiation) {
            json(json)
        }

        install(HttpTimeout) {
            connectTimeoutMillis = 10_000L
            requestTimeoutMillis = 15_000L
            socketTimeoutMillis = 15_000L
        }

        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    Timber.tag("Ktor").d(message)
                }
            }
            level = if (BuildConfig.DEBUG) LogLevel.ALL else LogLevel.NONE
            sanitizeHeader { header -> header == HttpHeaders.Authorization }
        }

        install(Auth) {
            bearer {
                cacheTokens = false

                nonCancellableRefresh = true

                loadTokens {
                    userPreferencesDataSource.getAccessToken()?.let { token ->
                        BearerTokens(accessToken = token, refreshToken = null)
                    }
                }

                refreshTokens {
                    tokenRefresher.refresh(this)
                }

                sendWithoutRequest { request ->
                    val path = request.url.encodedPath
                    !path.contains("/auth/") && !path.endsWith("/app/bootstrap")
                }
            }
        }

        HttpResponseValidator {
            validateApiResponse(onVersionRejected = appVersionRejectionNotifier::notifyRejected)
            mapResponseExceptions()
        }
    }

    @Provides
    @Singleton
    @RawHttpClient
    internal fun providesRawHttpClient(): HttpClient = HttpClient(OkHttp) {
        expectSuccess = false

        install(HttpTimeout) {
            connectTimeoutMillis = 10_000L
            requestTimeoutMillis = 30_000L
            socketTimeoutMillis = 30_000L
        }

        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    Timber.tag("Ktor-Raw").d(message)
                }
            }
            level = if (BuildConfig.DEBUG) LogLevel.HEADERS else LogLevel.NONE
        }

        HttpResponseValidator {
            validateResponse { response ->
                if (!response.status.isSuccess()) {
                    throw AppError.Server(
                        status = response.status.value,
                        code = null,
                        field = null,
                        reason = null,
                        message = null,
                    )
                }
            }

            mapResponseExceptions()
        }
    }
}

/** 서버가 지원하는 앱인지 판단할 수 있게 플랫폼과 버전을 알린다. 둘 중 하나라도 없으면 서버가 요청을 거절한다. */
internal fun HttpMessageBuilder.appVersionHeaders(version: AppVersion?) {
    headers[HEADER_APP_PLATFORM] = PLATFORM_ANDROID
    version?.let { headers[HEADER_APP_VERSION] = it.toString() }
}

/**
 * 우리 API 서버의 응답을 확인한다.
 * - 실패 응답은 공통 에러 JSON을 담은 [AppError.Server]로 바꾼다.
 * - 성공 응답인데 본문이 JSON이 아니면 [AppError.InvalidResponse]로 바꾼다. (공용 와이파이 로그인 페이지 등)
 *   이 경우 Ktor는 body()에서 응답 처리 과정 밖의 예외를 던져 [mapResponseExceptions]로 잡히지 않는다.
 *
 * @param onVersionRejected 지원이 끝난 앱 버전이라 거절된 응답일 때, 예외를 던지기 전에 부른다.
 */
internal fun HttpCallValidatorConfig.validateApiResponse(onVersionRejected: () -> Unit = {}) {
    validateResponse { response ->
        if (response.status.isSuccess()) {
            val contentType = response.contentType()
            val isNonJsonBody = response.status != HttpStatusCode.NoContent &&
                contentType != null &&
                !contentType.match(ContentType.Application.Json)
            if (isNonJsonBody) {
                throw AppError.InvalidResponse(IllegalStateException("JSON이 아닌 성공 응답: $contentType"))
            }
            return@validateResponse
        }

        val body = try {
            response.body<ErrorResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (body?.errorDetail?.code == CODE_UNSUPPORTED_APP_VERSION) onVersionRejected()
        throw AppError.Server(
            status = response.status.value,
            code = body?.errorDetail?.code,
            field = body?.errorDetail?.field,
            reason = body?.errorDetail?.reason,
            message = body?.message,
        )
    }
}

internal fun HttpCallValidatorConfig.mapResponseExceptions() {
    handleResponseExceptionWithRequest { cause, _ ->
        when (cause) {
            is IOException -> throw AppError.Network(cause)

            is ContentConvertException,
            is SerializationException,
            -> throw AppError.InvalidResponse(cause)
        }
    }
}
