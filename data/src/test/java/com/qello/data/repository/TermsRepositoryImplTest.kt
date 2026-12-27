package com.qello.data.repository

import com.qello.data.remote.datasource.impl.AppDataSourceImpl
import com.qello.domain.model.Terms
import com.qello.domain.model.TermsType
import com.qello.domain.result.AppError
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TermsRepositoryImplTest {
    private var requestedUrl: String? = null

    private fun TestScope.repositoryRespondingWith(terms: String) = TermsRepositoryImpl(
        appDataSource = AppDataSourceImpl(
            HttpClient(
                MockEngine { request ->
                    requestedUrl = request.url.toString()
                    respond(
                        content = """{"status":"success","data":{"versionPolicy":null,"notices":[],"terms":$terms}}""",
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                },
            ) {
                defaultRequest { url("https://api.test/api/v1/") }
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            },
        ),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    @Test
    fun `버전과 주소를 그대로 받고 시행일은 한국 날짜로 바꾼다`() = runTest {
        val repository = repositoryRespondingWith(
            """{
                "SERVICE":{"version":"v2","effectiveAt":"2026-12-09T15:00:00Z","url":"https://terms.test/service"},
                "PRIVACY":{"version":"v1","effectiveAt":"2026-12-09T14:59:59Z","url":null},
                "LOCATION":{"version":"v3","effectiveAt":"2026-12-10T00:00:00Z","url":null}
            }""",
        )

        val terms = repository.getCurrentTerms().first()

        assertEquals("https://api.test/api/v1/app/bootstrap?platform=ANDROID", requestedUrl)
        assertEquals(
            listOf(
                Terms(TermsType.SERVICE, "v2", LocalDate.of(2026, 12, 10), "https://terms.test/service"),
                Terms(TermsType.PRIVACY, "v1", LocalDate.of(2026, 12, 9), null),
                Terms(TermsType.LOCATION, "v3", LocalDate.of(2026, 12, 10), null),
            ),
            terms,
        )
    }

    @Test
    fun `시행 중이 아닌 약관은 목록에서 뺀다`() = runTest {
        val repository = repositoryRespondingWith(
            """{"SERVICE":{"version":"v1","effectiveAt":"2026-12-09T15:00:00Z","url":null},"PRIVACY":null,"LOCATION":null}""",
        )

        assertEquals(listOf(TermsType.SERVICE), repository.getCurrentTerms().first().map { it.type })
    }

    @Test
    fun `시행 시각을 읽을 수 없으면 InvalidResponse로 바뀐다`() = runTest {
        val repository = repositoryRespondingWith(
            """{"SERVICE":{"version":"v1","effectiveAt":"내일","url":null},"PRIVACY":null,"LOCATION":null}""",
        )

        val error = runCatching { repository.getCurrentTerms().first() }.exceptionOrNull()

        assertTrue("실제 예외: $error", error is AppError.InvalidResponse)
    }
}
