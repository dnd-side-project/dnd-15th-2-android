package com.qello.data.repository

import com.qello.data.remote.datasource.impl.DirectionDataSourceImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DirectionRepositoryImplTest {
    private val notified = mutableListOf<Long>()

    private fun TestScope.createRepository(onRequest: suspend () -> Unit) = DirectionRepositoryImpl(
        DirectionDataSourceImpl(
            HttpClient(
                MockEngine {
                    onRequest()
                    respond("")
                },
            ),
        ),
    ).also { repository ->
        repository.answersReadPostIds
            .onEach { notified += it }
            .launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
    }

    @Test
    fun `읽음 처리에 성공하면 질문글을 알린다`() = runTest {
        createRepository(onRequest = {}).markAnswersRead(1)

        assertEquals(listOf(1L), notified)
    }

    @Test
    fun `읽음 처리에 실패하면 알리지 않는다`() = runTest {
        createRepository(onRequest = { throw IOException() }).markAnswersRead(1)

        assertEquals(emptyList<Long>(), notified)
    }

    @Test
    fun `요청 중에 화면을 떠나도 읽음 처리를 끝내고 알린다`() = runTest {
        val requested = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        val repository = createRepository(
            onRequest = {
                requested.complete(Unit)
                gate.await()
            },
        )
        val job = launch { repository.markAnswersRead(1) }
        requested.await()

        job.cancel()
        gate.complete(Unit)
        job.join()

        assertEquals(listOf(1L), notified)
    }

    @Test
    fun `탈퇴한 작성자의 답변이 섞여 있어도 목록을 모두 불러온다`() = runTest {
        val repository = DirectionRepositoryImpl(
            DirectionDataSourceImpl(
                HttpClient(
                    MockEngine {
                        respond(
                            content = ANSWERS_WITH_WITHDRAWN_AUTHOR,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    },
                ) {
                    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
                },
            ),
        )

        val answers = repository.getAnswers(postId = 1, limit = 20)

        assertEquals(listOf("켈로", null), answers.map { it.authorNickname })
    }

    private companion object {
        val ANSWERS_WITH_WITHDRAWN_AUTHOR = """
            {"success":true,"data":{"answers":[
              {"answerId":1,"authorNickname":"켈로","authorWithdrawn":false,"bodyText":"비가 와요","media":[],
               "bearingFromSenderDegrees":90.0,"publishedAt":"2026-12-31T00:00:00Z","reactedByMe":false,"reactionCount":0},
              {"answerId":2,"authorNickname":null,"authorWithdrawn":true,"bodyText":"눈이 와요","media":[],
               "bearingFromSenderDegrees":90.0,"publishedAt":"2026-12-31T00:00:00Z","reactedByMe":false,"reactionCount":0}
            ]}}
        """.trimIndent()
    }
}
