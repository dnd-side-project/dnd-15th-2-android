package com.qello.domain.repository

import com.qello.domain.model.AppBootstrap
import com.qello.domain.model.AppUpdate
import kotlinx.coroutines.flow.Flow

interface AppBootstrapRepository {
    /** 앱을 시작할 때 안내할 업데이트와 팝업 공지를 서버에서 조회한다. 숨긴 공지는 빠진다. */
    fun getBootstrap(): Flow<AppBootstrap>

    /**
     * 마지막으로 받은 버전 정책을 지금 설치된 버전과 비교해, 업데이트가 필수면 그 안내를 준다.
     * 저장된 정책이 없거나 필수가 아니면 null이다. 서버에서 조회하지 못했을 때 쓴다.
     */
    fun getSavedRequiredUpdate(): Flow<AppUpdate?>

    /** 공지를 이 기기에서 다시 보이지 않도록 숨긴다. */
    fun hideNotice(noticeId: Long): Flow<Unit>
}
