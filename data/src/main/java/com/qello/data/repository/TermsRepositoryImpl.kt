package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.terms.TermsFileReader
import com.qello.data.local.terms.TermsParser
import com.qello.data.local.terms.toSource
import com.qello.domain.model.TermsDocument
import com.qello.domain.model.TermsType
import com.qello.domain.repository.TermsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class TermsRepositoryImpl @Inject constructor(
    private val termsFileReader: TermsFileReader,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : TermsRepository {
    override fun getDocument(type: TermsType): Flow<TermsDocument> = flow {
        val source = type.toSource()
        emit(
            TermsDocument(
                type = type,
                effectiveDate = source.effectiveDate,
                sections = TermsParser.parse(termsFileReader.read(source.rawResId)),
            ),
        )
    }.flowOn(ioDispatcher)
}
