package com.qello.data.repository

import com.qello.data.mapper.toDomain
import com.qello.data.remote.datasource.AppDataSource
import com.qello.domain.model.Terms
import com.qello.domain.repository.TermsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class TermsRepositoryImpl @Inject constructor(
    private val appDataSource: AppDataSource,
) : TermsRepository {
    override fun getCurrentTerms(): Flow<List<Terms>> = flow {
        emit(appDataSource.getBootstrap().terms.toDomain())
    }
}
