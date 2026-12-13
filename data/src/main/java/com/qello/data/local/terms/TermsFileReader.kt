package com.qello.data.local.terms

import android.content.Context
import androidx.annotation.RawRes
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 앱에 들어 있는 약관 원문(res/raw)을 읽는다. 파일을 읽으므로 IO 스레드에서 호출한다. */
class TermsFileReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun read(@RawRes resId: Int): String = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
}
