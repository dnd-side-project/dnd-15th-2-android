package com.qello.domain.model

/**
 * 스플래시에서 안내할 업데이트.
 *
 * @property isRequired true면 업데이트하기 전에는 앱을 쓸 수 없고, false면 나중에 해도 된다.
 */
data class AppUpdate(
    val currentVersion: AppVersion,
    val latestVersion: AppVersion,
    val storeUrl: String,
    val isRequired: Boolean,
)
