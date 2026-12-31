package com.qello.data.repository

import com.qello.data.remote.datasource.impl.DirectionDataSourceImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
}
