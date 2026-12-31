package com.qello.domain.network

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    /** 인터넷에 연결돼 있는지. 구독하면 현재 상태를 먼저 주고, 바뀔 때마다 새 값을 준다. */
    val isOnline: Flow<Boolean>
}
