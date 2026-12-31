package com.qello.data.remote.datasource

import com.qello.data.remote.datasource.impl.InboxDataSourceImpl
import com.qello.data.repository.InboxRepositoryImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class InboxDataSourceImplTest {
    private val requests = mutableListOf<Parameters>()

    private val repository = InboxRepositoryImpl(
        InboxDataSourceImpl(
            HttpClient(
                MockEngine { request ->
                    requests += request.url.parameters
                    respond(
                        content = """{"success":true,"data":{"cards":[],"chips":[]}}""",
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                },
            ) {
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            },
        ),
    )

    @Test
    fun `방향을 고르지 않으면 쿼리 없이 전체 목록을 조회한다`() = runTest {
        repository.getInbox()

        assertEquals(emptySet<String>(), requests.single().names())
    }

    @Test
    fun `방향을 고르면 방향 쿼리만 보낸다`() = runTest {
        repository.getInbox(directionSegmentKey = "E")

        assertEquals(setOf("directionSegmentKey"), requests.single().names())
        assertEquals("E", requests.single()["directionSegmentKey"])
    }
}
