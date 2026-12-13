package com.qello.data.local.license

import android.content.Context
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withContext
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 빌드할 때 만들어진 라이브러리 목록(res/raw/aboutlibraries)을 읽는다. 파일을 읽으므로 IO 스레드에서 호출한다. */
class OpenSourceLicenseReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun read(): List<Library> = Libs.Builder().withContext(context).build().libraries
}
