package com.qello.data.network

import com.qello.domain.network.AppVersionMonitor
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppVersionRejectionNotifier @Inject constructor() : AppVersionMonitor {
    private val _versionRejected = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val versionRejected: Flow<Unit> = _versionRejected.asSharedFlow()

    fun notifyRejected() {
        _versionRejected.tryEmit(Unit)
    }
}
