package com.qello.data.di

import com.qello.data.network.AndroidNetworkMonitor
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
}
