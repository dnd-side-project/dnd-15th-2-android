package com.qello.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.qello.domain.result.AppError

/** [nextCursor]가 null이면 마지막 페이지다. */
data class CursorPage<C : Any, T : Any>(
    val items: List<T>,
    val nextCursor: C?,
)

/**
 * 커서 기반 목록 API를 Paging으로 읽는 공용 PagingSource.
 *
 * - 첫 페이지는 cursor = null로, 다음 페이지는 이전 페이지의 nextCursor로 [fetch]를 부른다.
 */
class CursorPagingSource<C : Any, T : Any>(
    private val fetch: suspend (cursor: C?, loadSize: Int) -> CursorPage<C, T>,
) : PagingSource<C, T>() {
    override suspend fun load(params: LoadParams<C>): LoadResult<C, T> = try {
        val page = fetch(params.key, params.loadSize)
        LoadResult.Page(
            data = page.items,
            prevKey = null,
            nextKey = page.nextCursor,
        )
    } catch (e: AppError) {
        LoadResult.Error(e)
    }

    /** 최신순 목록이라 새로고침은 항상 첫 페이지부터 다시 읽는다. */
    override fun getRefreshKey(state: PagingState<C, T>): C? = null
}
