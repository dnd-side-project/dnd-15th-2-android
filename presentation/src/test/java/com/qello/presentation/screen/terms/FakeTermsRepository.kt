package com.qello.presentation.screen.terms

import com.qello.domain.model.Terms
import com.qello.domain.model.TermsType
import com.qello.domain.repository.TermsRepository
import com.qello.domain.result.AppError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDate

class FakeTermsRepository : TermsRepository {
    var terms: List<Terms> = termsOf("v1")
    var error: AppError? = null
    var loadCount = 0

    override fun getCurrentTerms(): Flow<List<Terms>> = flow {
        loadCount++
        error?.let { throw it }
        emit(terms)
    }
}

fun termsOf(version: String): List<Terms> = TermsType.entries.map { type ->
    Terms(type = type, version = version, effectiveDate = LocalDate.of(2026, 12, 10), url = null)
}
