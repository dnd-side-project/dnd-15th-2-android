package com.qello.data.di

import com.qello.domain.result.AppError
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** NetworkModule의 API 클라이언트와 같은 에러 처리 설정에서 예외가 어떤 [AppError]로 바뀌는지 확인한다. */
class NetworkErrorMappingTest {
    @Serializable
    private data class SampleResponse(val id: Long, val name: String)

    private fun clientRespondingWith(handler: MockRequestHandler) = HttpClient(MockEngine(handler)) {
        expectSuccess = false
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        HttpResponseValidator {
            validateApiResponse()
            mapResponseExceptions()
        }
    }

    private suspend fun HttpClient.requestError(): Throwable {
        try {
            get("https://api.test/sample").body<SampleResponse>()
        } catch (e: Throwable) {
            return e
        }
        fail("예외가 나야 하는데 성공했다")
        error("unreachable")
    }

    @Test
    fun `필수 필드가 빠진 응답은 InvalidResponse로 바뀐다`() = runTest {
        val client = clientRespondingWith {
            respond(
                content = """{ "name": "질문" }""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }

        val error = client.requestError()

        assertTrue("실제 예외: $error", error is AppError.InvalidResponse)
    }

    @Test
    fun `성공 응답인데 본문이 JSON이 아니면 InvalidResponse로 바뀐다`() = runTest {
        val client = clientRespondingWith {
            respond(
                content = "<html>gateway</html>",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
            )
        }

        val error = client.requestError()

        assertTrue("실제 예외: $error", error is AppError.InvalidResponse)
    }

    @Test
    fun `본문이 없는 204 응답은 그대로 성공한다`() = runTest {
        val client = clientRespondingWith { respond(content = "", status = HttpStatusCode.NoContent) }

        val response = client.get("https://api.test/devices")

        assertEquals(HttpStatusCode.NoContent, response.status)
    }

    @Test
    fun `연결에 실패하면 Network로 바뀐다`() = runTest {
        val client = clientRespondingWith { throw IOException("connection reset") }

        val error = client.requestError()

        assertTrue("실제 예외: $error", error is AppError.Network)
    }

    @Test
    fun `서버 오류 응답은 공통 에러 JSON을 담은 Server로 바뀐다`() = runTest {
        val client = clientRespondingWith {
            respond(
                content = """{ "message": "서버 오류", "errorDetail": { "code": "INTERNAL" } }""",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }

        val error = client.requestError()

        assertTrue("실제 예외: $error", error is AppError.Server)
        error as AppError.Server
        assertEquals(500, error.status)
        assertEquals("INTERNAL", error.code)
    }
}
