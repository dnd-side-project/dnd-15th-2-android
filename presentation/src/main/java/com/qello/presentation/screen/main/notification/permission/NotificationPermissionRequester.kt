package com.qello.presentation.screen.main.notification.permission

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat

@Stable
class NotificationPermissionRequester internal constructor(
    private val activity: Activity,
    private val launchRequest: () -> Unit,
) {
    fun request() = launchRequest()

    /** 이 앱의 알림 설정 화면을 연다. 영구 거부 상태에서 알림을 켤 수 있는 유일한 경로다. */
    fun openNotificationSettings() {
        activity.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
        )
    }
}

/**
 * 알림 권한 요청과 "영구 거부" 판정을 담당하는 컴포즈 함수. (LoginPermissionRequester와 같은 방식)
 *
 * - API 33+: POST_NOTIFICATIONS를 요청한다. 거부됐고 shouldShowRequestPermissionRationale()가 false면
 *   OS가 더 이상 다이얼로그를 띄우지 않는 상태라 [NotificationPermissionResult.PermanentlyDenied]로 본다.
 *   한 번도 요청하지 않은 상태에서도 rationale은 false이므로, 요청한 "뒤"의 결과로만 판단한다.
 * - API 33 미만: 런타임 권한이 없다. 시스템 설정에서 알림을 꺼 두었다면 설정에서만 켤 수 있으므로
 *   [NotificationPermissionResult.PermanentlyDenied]로 본다.
 */
@Composable
fun rememberNotificationPermissionRequester(
    onResult: (NotificationPermissionResult) -> Unit,
): NotificationPermissionRequester {
    val activity = requireNotNull(LocalActivity.current) {
        "NotificationScreen must be hosted in an Activity"
    }
    val currentOnResult by rememberUpdatedState(onResult)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val result = when {
            granted -> NotificationPermissionResult.Granted
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
            ) -> NotificationPermissionResult.Denied
            else -> NotificationPermissionResult.PermanentlyDenied
        }
        currentOnResult(result)
    }

    return remember(activity) {
        NotificationPermissionRequester(
            activity = activity,
            launchRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val enabled = NotificationManagerCompat.from(activity).areNotificationsEnabled()
                    currentOnResult(
                        if (enabled) NotificationPermissionResult.Granted else NotificationPermissionResult.PermanentlyDenied,
                    )
                }
            },
        )
    }
}
