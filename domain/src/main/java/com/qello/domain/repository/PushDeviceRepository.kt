package com.qello.domain.repository

import kotlinx.coroutines.flow.Flow

interface PushDeviceRepository {
    /** 저장해 둔 FID가 아직 서버에 등록되지 않았으면 등록한다. 로그인 전이거나 FID가 없으면 아무것도 하지 않는다. */
    fun syncFid(): Flow<Unit>

    /** Firebase가 새 FID를 줬을 때 저장하고, 로그인 상태면 서버에 등록한다. */
    fun onFidChanged(fid: String): Flow<Unit>

    /** 이 기기의 FID를 서버에서 해지한다. */
    fun revokeFid(): Flow<Unit>
}
