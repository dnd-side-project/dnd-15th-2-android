package com.qello.data.local.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.qello.domain.model.AppVersion
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AppVersionReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun read(): AppVersion? {
        val packageManager = context.packageManager
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, 0)
        }
        return packageInfo.versionName?.let(AppVersion::parseOrNull)
    }
}
