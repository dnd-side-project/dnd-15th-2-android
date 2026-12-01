package com.qello.app.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.qello.presentation.push.QelloPushNotifier
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class QelloMessagingService : FirebaseMessagingService() {
    @Inject
    lateinit var pushRegistrationSynchronizer: PushRegistrationSynchronizer

    @Inject
    lateinit var pushNotifier: QelloPushNotifier

    override fun onRegistered(installationId: String) {
        pushRegistrationSynchronizer.onFidRegistered(installationId)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        pushNotifier.show(message.data)
    }
}
