package com.qello.data.paging

import androidx.paging.Pager
import androidx.paging.PagingConfig

internal const val DEFAULT_CURSOR_PAGE_SIZE = 20

/**
 * [CursorPagingSource]로 읽는 Pager를 만든다.
 *
 * initialLoadSize를 pageSize와 같게 둔다. 기본값(pageSize × 3)을 쓰면 첫 요청의 limit이
 * 서버 상한(알림함 50)을 넘어 400으로 실패한다.
 */
fun <C : Any, T : Any> cursorPager(
    pageSize: Int = DEFAULT_CURSOR_PAGE_SIZE,
    fetch: suspend (cursor: C?, loadSize: Int) -> CursorPage<C, T>,
): Pager<C, T> = Pager(
    config = PagingConfig(
        pageSize = pageSize,
        initialLoadSize = pageSize,
        enablePlaceholders = false,
    ),
    pagingSourceFactory = { CursorPagingSource(fetch) },
)
