package com.qello.domain.repository

import com.qello.domain.model.OpenSourceLibrary
import kotlinx.coroutines.flow.Flow

interface OpenSourceLicenseRepository {
    /** 앱에 포함된 오픈소스 라이브러리를 이름순으로 가져온다. 이름, 라이선스, 주소가 모두 같은 항목은 하나만 남긴다. */
    fun getLibraries(): Flow<List<OpenSourceLibrary>>
}
