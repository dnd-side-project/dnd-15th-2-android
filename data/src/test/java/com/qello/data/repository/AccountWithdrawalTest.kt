package com.qello.data.repository

import com.qello.data.di.mapResponseExceptions
import com.qello.data.di.validateApiResponse
import com.qello.data.local.datastore.InMemoryDataStore
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.remote.auth.TokenRefresher
import com.qello.data.remote.datasource.impl.AuthDataSourceImpl
import com.qello.data.remote.datasource.impl.PushDeviceDataSourceImpl
import com.qello.domain.model.Withdrawal
import com.qello.domain.result.AppError
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 실제 저장소와 토큰 재발급을 함께 써서 탈퇴 유예 상태가 어떻게 남는지 확인한다. */
class AccountWithdrawalTest {
    private val preferences = UserPreferencesDataSource(InMemoryDataStore())

    private var accountStatus = "ACTIVE"
    private var isAccessTokenExpired = false
    private var isCredentialRevoked = false
    private var isVersionRejected = false
    private var versionRejectedCount = 0
    private var withdrawalError: String? = null
    private val requests = mutableListOf<String>()

    private val client = HttpClient(
        MockEngine { request ->
            val path = request.url.encodedPath.trimStart('/')
            requests += "${request.method.value} $path"
            when {
                path == "auth/token" && isVersionRejected -> error(HttpStatusCode.UpgradeRequired, "APP-APP-001")

                path == "auth/token" && isCredentialRevoked -> error(HttpStatusCode.Unauthorized, "AUT-APP-002")

                path == "auth/token" -> {
                    isAccessTokenExpired = false
                    json("""{"accessToken":"new","expiresIn":1800,"accountStatus":"$accountStatus"}""")
                }

                isAccessTokenExpired -> error(HttpStatusCode.Unauthorized, "AUT-APP-001")

                path == "users/me/withdrawal" -> withdrawalError?.let { error(HttpStatusCode.Conflict, it) }
                    ?: if (request.method.value == "POST") {
                        json("""{"status":"WITHDRAWAL_PENDING","scheduledDeletionAt":"$DELETION_AT"}""")
                    } else {
                        json("""{"status":"ACTIVE","scheduledDeletionAt":null}""")
                    }

                else -> json("{}")
            }
        },
    ) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(Auth) {
            bearer {
                cacheTokens = false
                loadTokens { preferences.getAccessToken()?.let { BearerTokens(it, null) } }
                refreshTokens { TokenRefresher(preferences).refresh(this) }
            }
        }
        HttpResponseValidator {
            validateApiResponse(onVersionRejected = { versionRejectedCount++ })
            mapResponseExceptions()
        }
    }

    private fun MockRequestHandleScope.json(data: String): HttpResponseData = respond(
        content = """{"success":true,"data":$data}""",
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )

    private fun MockRequestHandleScope.error(status: HttpStatusCode, code: String): HttpResponseData = respond(
        content = """{"success":false,"message":"실패","errorDetail":{"code":"$code"}}""",
        status = status,
        headers = headersOf(
            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
            HttpHeaders.WWWAuthenticate to listOf("Bearer"),
        ),
    )

    private suspend fun signUp() {
        preferences.getOrCreateInstallationId()
        preferences.saveAccount(nickname = "켈로", userId = "1", deviceSecret = "secret")
        preferences.saveReissuedToken("old", isWithdrawalPending = false)
    }

    private fun TestScope.createRepository() = UserAccountRepositoryImpl(
        userPreferencesDataSource = preferences,
        authDataSource = AuthDataSourceImpl(client),
        deviceSettingsProvider = mockk(),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private fun TestScope.createPushRepository() = PushDeviceRepositoryImpl(
        userPreferencesDataSource = preferences,
        pushDeviceDataSource = PushDeviceDataSourceImpl(client),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private suspend fun withdrawal() = preferences.userAccount.first().withdrawal

    @Test
    fun `탈퇴를 요청하면 서버가 정한 삭제 예정 시각을 저장하고 기기 정보는 남긴다`() = runTest {
        signUp()

        createRepository().requestWithdrawal().first()

        assertEquals(Withdrawal(DELETION_AT), withdrawal())
        assertNotNull(preferences.getDeviceCredential())
    }

    @Test
    fun `탈퇴 요청에 실패하면 유예 상태로 바꾸지 않는다`() = runTest {
        signUp()
        withdrawalError = "ACC-APP-009"

        val error = runCatching { createRepository().requestWithdrawal().first() }.exceptionOrNull()

        assertTrue("$error", error is AppError.Server)
        assertNull(withdrawal())
    }

    @Test
    fun `철회하면 유예 상태를 지운다`() = runTest {
        signUp()
        val repository = createRepository()
        repository.requestWithdrawal().first()

        repository.cancelWithdrawal().first()

        assertEquals("DELETE users/me/withdrawal", requests.last())
        assertNull(withdrawal())
    }

    @Test
    fun `철회에 실패하면 유예 상태를 유지한다`() = runTest {
        signUp()
        val repository = createRepository()
        repository.requestWithdrawal().first()
        withdrawalError = "ACC-DOM-004"

        runCatching { repository.cancelWithdrawal().first() }

        assertEquals(Withdrawal(DELETION_AT), withdrawal())
    }

    @Test
    fun `탈퇴 응답을 받지 못했어도 토큰을 재발급하면 유예 상태를 안다`() = runTest {
        signUp()
        accountStatus = "WITHDRAWAL_PENDING"
        isAccessTokenExpired = true

        createPushRepository().onFidChanged("fid").first()

        assertEquals(Withdrawal(scheduledDeletionAt = null), withdrawal())
    }

    @Test
    fun `유예 중 토큰을 재발급해도 저장한 삭제 예정 시각을 유지한다`() = runTest {
        signUp()
        val repository = createRepository()
        repository.requestWithdrawal().first()
        accountStatus = "WITHDRAWAL_PENDING"
        isAccessTokenExpired = true
        withdrawalError = "ACC-APP-009"

        runCatching { repository.cancelWithdrawal().first() }

        assertTrue("POST auth/token" in requests)
        assertEquals(Withdrawal(DELETION_AT), withdrawal())
    }

    @Test
    fun `재발급한 계정 상태가 정상이면 남아 있던 유예 상태를 지운다`() = runTest {
        signUp()
        createRepository().requestWithdrawal().first()
        assertNotNull(withdrawal())
        isAccessTokenExpired = true
        withdrawalError = "ACC-APP-009"

        runCatching { createRepository().cancelWithdrawal().first() }

        assertNull(withdrawal())
    }

    @Test
    fun `삭제가 끝나 기기 인증이 폐기됐으면 401로 실패하고 계정 정보를 지운다`() = runTest {
        signUp()
        val repository = createRepository()
        repository.requestWithdrawal().first()
        isAccessTokenExpired = true
        isCredentialRevoked = true

        val error = runCatching { repository.cancelWithdrawal().first() }.exceptionOrNull()

        assertEquals(401, (error as? AppError.Server)?.status)
        assertNull(preferences.getDeviceCredential())
        assertNull(withdrawal())
    }

    @Test
    fun `토큰 재발급이 지원하지 않는 버전으로 거절되면 알리고 계정 정보는 남긴다`() = runTest {
        signUp()
        isAccessTokenExpired = true
        isVersionRejected = true

        val error = runCatching { createRepository().requestWithdrawal().first() }.exceptionOrNull()

        assertEquals(426, (error as? AppError.Server)?.status)
        assertEquals(1, versionRejectedCount)
        assertNotNull(preferences.getDeviceCredential())
    }

    @Test
    fun `유예 중에는 푸시 기기를 등록하지 않고 철회하면 다시 등록한다`() = runTest {
        signUp()
        val repository = createRepository()
        val pushRepository = createPushRepository()
        repository.requestWithdrawal().first()
        requests.clear()

        pushRepository.onFidChanged("fid").first()
        pushRepository.syncFid().first()
        assertEquals(emptyList<String>(), requests)

        repository.cancelWithdrawal().first()
        pushRepository.syncFid().first()
        assertEquals("fid", preferences.getRegisteredFid())
    }

    private companion object {
        const val DELETION_AT = "2027-01-30T00:00:00Z"
    }
}
