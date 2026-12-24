package com.qello.domain.repository

import com.qello.domain.model.Terms
import kotlinx.coroutines.flow.Flow

interface TermsRepository {
    /** 지금 시행 중인 약관을 서버에서 조회한다. 시행 중인 버전이 없는 약관은 빠진다. */
    fun getCurrentTerms(): Flow<List<Terms>>
}
