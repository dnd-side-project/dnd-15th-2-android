package com.qello.data.di

import com.qello.data.network.AndroidNetworkMonitor
import com.qello.data.network.AppVersionRejectionNotifier
import com.qello.domain.network.AppVersionMonitor
import com.qello.domain.network.NetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface NetworkMonitorModule {

    @Binds
    @Singleton
    fun bindsNetworkMonitor(
        impl: AndroidNetworkMonitor,
    ): NetworkMonitor

    @Binds
    fun bindsAppVersionMonitor(
        impl: AppVersionRejectionNotifier,
    ): AppVersionMonitor
}
