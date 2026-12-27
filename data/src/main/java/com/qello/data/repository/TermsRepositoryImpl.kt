package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.mapper.toDomain
import com.qello.data.remote.datasource.AppDataSource
import com.qello.domain.model.Terms
import com.qello.domain.repository.TermsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class TermsRepositoryImpl @Inject constructor(
    private val appDataSource: AppDataSource,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : TermsRepository {
    override fun getCurrentTerms(): Flow<List<Terms>> = flow {
        emit(appDataSource.getBootstrap().terms.toDomain())
    }.flowOn(ioDispatcher)
}
