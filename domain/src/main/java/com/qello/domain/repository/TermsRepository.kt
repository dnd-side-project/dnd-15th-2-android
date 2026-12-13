package com.qello.domain.repository

import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.TermsDocument
import com.qello.domain.model.TermsType
import kotlinx.coroutines.flow.Flow

interface TermsRepository {
    fun getDocument(type: TermsType): Flow<TermsDocument>

    fun getAgreements(): Flow<List<TermsAgreement>>
}
