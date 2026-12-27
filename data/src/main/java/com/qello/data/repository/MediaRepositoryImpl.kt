package com.qello.data.repository

import com.qello.data.di.Dispatcher
import com.qello.data.di.QelloDispatchers
import com.qello.data.local.media.ImageFileReader
import com.qello.data.mapper.toDomain
import com.qello.data.remote.datasource.MediaDataSource
import com.qello.data.remote.model.media.CreateUploadRequestRequest
import com.qello.domain.model.MediaAsset
import com.qello.domain.repository.MediaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class MediaRepositoryImpl @Inject constructor(
    private val mediaDataSource: MediaDataSource,
    private val imageFileReader: ImageFileReader,
    @Dispatcher(QelloDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : MediaRepository {
    override fun uploadImage(imageUri: String): Flow<MediaAsset> = flow {
        val image = imageFileReader.read(imageUri)

        val uploadRequest = mediaDataSource.createUploadRequest(
            CreateUploadRequestRequest(
                byteSize = image.bytes.size.toLong(),
                checksum = image.checksum,
                contentType = image.contentType,
            ),
        )

        mediaDataSource.uploadImageBytes(
            uploadUrl = uploadRequest.uploadUrl,
            contentType = image.contentType,
            bytes = image.bytes,
        )

        emit(mediaDataSource.confirmUpload(uploadRequest.mediaId).toDomain())
    }.flowOn(ioDispatcher)
}
