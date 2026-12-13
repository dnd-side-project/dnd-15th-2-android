package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.license.OpenSourceLicenseReader
import com.qello.data.mapper.toDomain
import com.qello.domain.model.OpenSourceLibrary
import com.qello.domain.repository.OpenSourceLicenseRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class OpenSourceLicenseRepositoryImpl @Inject constructor(
    private val openSourceLicenseReader: OpenSourceLicenseReader,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : OpenSourceLicenseRepository {
    override fun getLibraries(): Flow<List<OpenSourceLibrary>> = flow {
        emit(
            openSourceLicenseReader.read()
                .map { it.toDomain() }
                .distinctBy { Triple(it.name, it.licenseName, it.url) }
                .sortedBy { it.name.lowercase() },
        )
    }.flowOn(ioDispatcher)
}
