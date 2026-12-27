package com.qello.domain.repository

import com.qello.domain.model.AppBootstrap
import kotlinx.coroutines.flow.Flow

interface AppBootstrapRepository {
    /** 앱을 시작할 때 안내할 업데이트와 팝업 공지를 서버에서 조회한다. 숨긴 공지는 빠진다. */
    fun getBootstrap(): Flow<AppBootstrap>

    /** 공지를 이 기기에서 다시 보이지 않도록 숨긴다. */
    fun hideNotice(noticeId: Long): Flow<Unit>
}
