package com.qello.data.repository

import com.qello.data.di.mapResponseExceptions
import com.qello.data.di.validateApiResponse
import com.qello.data.local.app.AppVersionReader
import com.qello.data.local.datastore.InMemoryDataStore
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.remote.datasource.impl.AppDataSourceImpl
import com.qello.domain.model.AppUpdate
import com.qello.domain.model.AppVersion
import com.qello.domain.model.Notice
import com.qello.domain.result.AppError
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AppBootstrapRepositoryImplTest {
    private var requestCount = 0
    private val appVersionReader = mockk<AppVersionReader>()
    private val userPreferencesDataSource = UserPreferencesDataSource(InMemoryDataStore())

    init {
        every { appVersionReader.read() } returns AppVersion(1, 0, 0)
    }

    private fun TestScope.repository(
        vararg responses: MockRequestHandleScope.() -> HttpResponseData,
    ) = AppBootstrapRepositoryImpl(
        appDataSource = AppDataSourceImpl(
            HttpClient(
                MockEngine {
                    val response = responses[minOf(requestCount, responses.lastIndex)]
                    requestCount++
                    response()
                },
            ) {
                expectSuccess = false
                defaultRequest { url("https://api.test/api/v1/") }
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
                HttpResponseValidator {
                    validateApiResponse()
                    mapResponseExceptions()
                }
            },
        ),
        appVersionReader = appVersionReader,
        userPreferencesDataSource = userPreferencesDataSource,
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private fun bootstrap(
        versionPolicy: String = "null",
        notices: String = "[]",
    ): MockRequestHandleScope.() -> HttpResponseData = {
        respond(
            content = """{"status":"success","data":{"versionPolicy":$versionPolicy,"notices":$notices,"terms":{}}}""",
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }

    private fun status(code: HttpStatusCode): MockRequestHandleScope.() -> HttpResponseData = {
        respond(content = "", status = code)
    }

    private val networkError: MockRequestHandleScope.() -> HttpResponseData = { throw IOException("connection reset") }

    private fun policy(
        minimum: String,
        latest: String,
    ) = """{"platform":"ANDROID","minimumSupportedVersion":"$minimum","latestVersion":"$latest","storeUrl":"$STORE_URL"}"""

    private fun notice(id: Long) = """{"id":$id,"category":"GENERAL","title":"공지 $id","body":"본문 $id","linkUrl":null}"""

    @Test
    fun `버전 정책이 없으면 업데이트를 안내하지 않는다`() = runTest {
        assertNull(repository(bootstrap()).getBootstrap().first().update)
    }

    @Test
    fun `최소 버전보다 낮으면 강제 업데이트다`() = runTest {
        val update = repository(bootstrap(versionPolicy = policy("1.1.0", "1.2.0"))).getBootstrap().first().update

        assertEquals(AppUpdate(AppVersion(1, 0, 0), AppVersion(1, 2, 0), STORE_URL, isRequired = true), update)
    }

    @Test
    fun `최소 이상이고 최신보다 낮으면 권장 업데이트다`() = runTest {
        val update = repository(bootstrap(versionPolicy = policy("1.0.0", "1.1.0"))).getBootstrap().first().update

        assertEquals(AppUpdate(AppVersion(1, 0, 0), AppVersion(1, 1, 0), STORE_URL, isRequired = false), update)
    }

    @Test
    fun `이미 최신 버전이면 업데이트를 안내하지 않는다`() = runTest {
        assertNull(repository(bootstrap(versionPolicy = policy("1.0.0", "1.0.0"))).getBootstrap().first().update)
    }

    @Test
    fun `현재 버전을 읽지 못하면 업데이트를 안내하지 않는다`() = runTest {
        every { appVersionReader.read() } returns null

        assertNull(repository(bootstrap(versionPolicy = policy("1.1.0", "1.2.0"))).getBootstrap().first().update)
    }

    @Test
    fun `서버 버전 형식이 잘못되면 업데이트만 빼고 공지는 그대로 준다`() = runTest {
        val bootstrap = repository(bootstrap(versionPolicy = policy("1.1", "1.2.0"), notices = "[${notice(1)}]"))
            .getBootstrap()
            .first()

        assertNull(bootstrap.update)
        assertEquals(listOf(Notice(1, "공지 1", "본문 1", null)), bootstrap.notices)
    }

    @Test
    fun `숨긴 공지는 빼고 서버 순서를 유지한다`() = runTest {
        userPreferencesDataSource.addHiddenNoticeId(2L)

        val notices = repository(bootstrap(notices = "[${notice(3)},${notice(2)},${notice(1)}]"))
            .getBootstrap()
            .first()
            .notices

        assertEquals(listOf(3L, 1L), notices.map { it.id })
    }

    @Test
    fun `503이 두 번 나도 세 번째에 성공하면 결과를 준다`() = runTest {
        val repository = repository(
            status(HttpStatusCode.ServiceUnavailable),
            status(HttpStatusCode.ServiceUnavailable),
            bootstrap(notices = "[${notice(1)}]"),
        )

        assertEquals(1, repository.getBootstrap().first().notices.size)
        assertEquals(3, requestCount)
    }

    @Test
    fun `503이 세 번 나면 실패한다`() = runTest {
        val repository = repository(status(HttpStatusCode.ServiceUnavailable))

        val error = runCatching { repository.getBootstrap().first() }.exceptionOrNull()

        assertTrue("실제 예외: $error", error is AppError.Server && error.status == 503)
        assertEquals(3, requestCount)
    }

    @Test
    fun `400은 재시도하지 않는다`() = runTest {
        val repository = repository(status(HttpStatusCode.BadRequest))

        val error = runCatching { repository.getBootstrap().first() }.exceptionOrNull()

        assertTrue("실제 예외: $error", error is AppError.Server && error.status == 400)
        assertEquals(1, requestCount)
    }

    @Test
    fun `연결에 실패해도 재시도한다`() = runTest {
        val repository = repository(networkError, bootstrap())

        repository.getBootstrap().first()

        assertEquals(2, requestCount)
    }

    @Test
    fun `받아 둔 정책이 없으면 저장된 필수 업데이트가 없다`() = runTest {
        assertNull(repository(networkError).getSavedRequiredUpdate().first())
    }

    @Test
    fun `필수 업데이트였다면 조회하지 못해도 저장된 정책으로 알 수 있다`() = runTest {
        repository(bootstrap(versionPolicy = policy("1.0.1", "1.2.0"))).getBootstrap().first()

        assertEquals(
            AppUpdate(AppVersion(1, 0, 0), AppVersion(1, 2, 0), STORE_URL, isRequired = true),
            repository(networkError).getSavedRequiredUpdate().first(),
        )
    }

    @Test
    fun `앱을 최소 버전으로 업데이트하면 저장된 정책으로 막지 않는다`() = runTest {
        repository(bootstrap(versionPolicy = policy("1.0.1", "1.2.0"))).getBootstrap().first()
        every { appVersionReader.read() } returns AppVersion(1, 0, 1)

        assertNull(repository(networkError).getSavedRequiredUpdate().first())
    }

    @Test
    fun `권장 업데이트는 저장된 필수 업데이트가 아니다`() = runTest {
        repository(bootstrap(versionPolicy = policy("1.0.0", "1.2.0"))).getBootstrap().first()

        assertNull(repository(networkError).getSavedRequiredUpdate().first())
    }

    @Test
    fun `서버가 정책을 완화하거나 없애면 저장된 정책도 바뀐다`() = runTest {
        for (relaxed in listOf(policy("1.0.0", "1.2.0"), "null")) {
            requestCount = 0
            val repository = repository(bootstrap(versionPolicy = policy("1.0.1", "1.2.0")), bootstrap(versionPolicy = relaxed))
            repository.getBootstrap().first()
            assertEquals(true, repository.getSavedRequiredUpdate().first()?.isRequired)

            repository.getBootstrap().first()

            assertNull("완화한 정책: $relaxed", repository.getSavedRequiredUpdate().first())
        }
    }

    @Test
    fun `잘못된 형식의 정책을 받으면 저장된 정책을 그대로 둔다`() = runTest {
        val repository = repository(
            bootstrap(versionPolicy = policy("1.0.1", "1.2.0")),
            bootstrap(versionPolicy = policy("1.1", "1.2.0")),
        )
        repeat(2) { repository.getBootstrap().first() }

        assertEquals(true, repository.getSavedRequiredUpdate().first()?.isRequired)
    }

    @Test
    fun `계정을 지워도 저장된 정책은 남는다`() = runTest {
        val repository = repository(bootstrap(versionPolicy = policy("1.0.1", "1.2.0")))
        repository.getBootstrap().first()

        userPreferencesDataSource.clearAccount()

        assertEquals(true, repository.getSavedRequiredUpdate().first()?.isRequired)
    }

    private companion object {
        const val STORE_URL = "https://github.com/dnd-side-project/dnd-15th-2-android"
    }
}
