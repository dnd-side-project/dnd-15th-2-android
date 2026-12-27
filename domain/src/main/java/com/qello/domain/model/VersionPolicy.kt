package com.qello.domain.model

/**
 * 서버가 정한 앱 버전 정책.
 *
 * @property minimumSupported 이보다 낮으면 업데이트해야 앱을 쓸 수 있다.
 * @property latest 스토어에 올라간 최신 버전
 * @property storeUrl 업데이트할 때 여는 스토어 주소
 */
data class VersionPolicy(
    val minimumSupported: AppVersion,
    val latest: AppVersion,
    val storeUrl: String,
) {
    fun updateFor(current: AppVersion): AppUpdate? {
        if (current >= minimumSupported && current >= latest) return null
        return AppUpdate(
            currentVersion = current,
            latestVersion = latest,
            storeUrl = storeUrl,
            isRequired = current < minimumSupported,
        )
    }
}
