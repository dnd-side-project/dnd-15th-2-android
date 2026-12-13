package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.terms.ParsedTerms
import com.qello.data.local.terms.TermsFileReader
import com.qello.data.local.terms.TermsParser
import com.qello.data.local.terms.toRawResId
import com.qello.domain.model.TermsAgreement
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
        val terms = readTerms(type)
        emit(
            TermsDocument(
                type = type,
                effectiveDate = terms.effectiveDate,
                sections = terms.sections,
            ),
        )
    }.flowOn(ioDispatcher)

    override fun getAgreements(): Flow<List<TermsAgreement>> = flow {
        emit(TermsType.entries.map { type -> TermsAgreement(type = type, version = readTerms(type).version) })
    }.flowOn(ioDispatcher)

    private fun readTerms(type: TermsType): ParsedTerms = TermsParser.parse(termsFileReader.read(type.toRawResId()))
}
