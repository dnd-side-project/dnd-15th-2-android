package com.qello.data.di

import com.qello.data.remote.datasource.AuthDataSource
import com.qello.data.remote.datasource.DirectionDataSource
import com.qello.data.remote.datasource.InboxDataSource
import com.qello.data.remote.datasource.LocationConsentDataSource
import com.qello.data.remote.datasource.MediaDataSource
import com.qello.data.remote.datasource.NotificationDataSource
import com.qello.data.remote.datasource.ProfileDataSource
import com.qello.data.remote.datasource.PushDeviceDataSource
import com.qello.data.remote.datasource.QuestionDataSource
import com.qello.data.remote.datasource.ReportDataSource
import com.qello.data.remote.datasource.SentPostDataSource
import com.qello.data.remote.datasource.impl.AuthDataSourceImpl
import com.qello.data.remote.datasource.impl.DirectionDataSourceImpl
import com.qello.data.remote.datasource.impl.InboxDataSourceImpl
import com.qello.data.remote.datasource.impl.LocationConsentDataSourceImpl
import com.qello.data.remote.datasource.impl.MediaDataSourceImpl
import com.qello.data.remote.datasource.impl.NotificationDataSourceImpl
import com.qello.data.remote.datasource.impl.ProfileDataSourceImpl
import com.qello.data.remote.datasource.impl.PushDeviceDataSourceImpl
import com.qello.data.remote.datasource.impl.QuestionDataSourceImpl
import com.qello.data.remote.datasource.impl.ReportDataSourceImpl
import com.qello.data.remote.datasource.impl.SentPostDataSourceImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface DataSourceModule {

    @Binds
    fun bindsAuthDataSource(
        impl: AuthDataSourceImpl,
    ): AuthDataSource

    @Binds
    fun bindsQuestionDataSource(
        impl: QuestionDataSourceImpl,
    ): QuestionDataSource

    @Binds
    fun bindsMediaDataSource(
        impl: MediaDataSourceImpl,
    ): MediaDataSource

    @Binds
    fun bindsDirectionDataSource(
        impl: DirectionDataSourceImpl,
    ): DirectionDataSource

    @Binds
    fun bindsInboxDataSource(
        impl: InboxDataSourceImpl,
    ): InboxDataSource

    @Binds
    fun bindsLocationConsentDataSource(
        impl: LocationConsentDataSourceImpl,
    ): LocationConsentDataSource

    @Binds
    fun bindsSentPostDataSource(
        impl: SentPostDataSourceImpl,
    ): SentPostDataSource

    @Binds
    fun bindsProfileDataSource(
        impl: ProfileDataSourceImpl,
    ): ProfileDataSource

    @Binds
    fun bindsReportDataSource(
        impl: ReportDataSourceImpl,
    ): ReportDataSource

    @Binds
    fun bindsNotificationDataSource(
        impl: NotificationDataSourceImpl,
    ): NotificationDataSource

    @Binds
    fun bindsPushDeviceDataSource(
        impl: PushDeviceDataSourceImpl,
    ): PushDeviceDataSource
}
