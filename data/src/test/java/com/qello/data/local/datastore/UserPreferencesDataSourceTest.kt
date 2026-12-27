package com.qello.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.qello.domain.result.AppError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UserPreferencesDataSourceTest {
    private val dataSource = UserPreferencesDataSource(FailingDataStore())

    @Test
    fun `읽기에 실패하면 AppError Local을 던진다`() = runTest {
        assertLocalError { dataSource.getDeviceCredential() }
    }

    @Test
    fun `쓰기에 실패하면 AppError Local을 던진다`() = runTest {
        assertLocalError { dataSource.addHiddenNoticeId(1L) }
    }

    @Test
    fun `계정 정보를 구독하다 실패하면 AppError Local을 던진다`() = runTest {
        assertLocalError { dataSource.userAccount.first() }
    }

    private suspend fun assertLocalError(block: suspend () -> Unit) {
        val error = runCatching { block() }.exceptionOrNull()
        assertTrue("AppError.Local이어야 하지만 $error", error is AppError.Local)
    }

    private class FailingDataStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("disk") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw IOException("disk")
    }
}
