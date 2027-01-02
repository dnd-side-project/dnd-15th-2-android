package com.qello.domain.network

import kotlinx.coroutines.flow.Flow

interface AppVersionMonitor {
    /** 서버가 지원이 끝난 앱 버전이라며 요청을 거절할 때마다 알린다. 구독하기 전의 거절은 알리지 않는다. */
    val versionRejected: Flow<Unit>
}
