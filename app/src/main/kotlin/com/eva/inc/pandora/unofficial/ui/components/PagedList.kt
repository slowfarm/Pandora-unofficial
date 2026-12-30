package com.eva.inc.pandora.unofficial.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary

/**
 * Общее состояние постраничного списка: первая страница, догрузка в конец,
 * конец списка, ошибки первой/следующей страницы.
 */
class PagedState<T>(
    private val keyOf: (T) -> Any,
    private val fetchPage: suspend (cursor: Long?) -> List<T>,
    private val nextCursor: (page: List<T>, cursor: Long?) -> Long?,
) {
    var items: List<T> by mutableStateOf(emptyList()); private set
    var loadingFirst: Boolean by mutableStateOf(false); private set
    var loadingMore: Boolean by mutableStateOf(false); private set
    var endReached: Boolean by mutableStateOf(false); private set
    var error: String? by mutableStateOf(null); private set
    var moreError: String? by mutableStateOf(null); private set

    internal fun keyOf(item: T): Any = keyOf.invoke(item)

    private var cursor: Long? = null
    private var started = false
    private var generation = 0

    /** Сброс и загрузка первой страницы (при смене устройства/режима). */
    suspend fun reload() {
        val gen = ++generation
        started = true
        items = emptyList()
        cursor = null
        endReached = false
        error = null
        moreError = null
        loadingMore = false
        loadingFirst = true
        try {
            val page = fetchPage(null)
            if (gen != generation) return
            items = page.distinctBy(keyOf)
            cursor = nextCursor(page, null)
            endReached = page.isEmpty() || cursor == null
        } catch (e: Exception) {
            if (gen != generation) return
            error = e.message ?: "Ошибка"
        } finally {
            if (gen == generation) loadingFirst = false
        }
    }

    /** Догрузка следующей (более старой) страницы. */
    suspend fun loadMore() {
        if (!started || loadingFirst || loadingMore || endReached) return
        val gen = generation
        loadingMore = true
        moreError = null
        try {
            val page = fetchPage(cursor)
            if (gen != generation) return
            val known = items.mapTo(HashSet()) { keyOf(it) }
            val fresh = page.filter { keyOf(it) !in known }
            if (fresh.isNotEmpty()) items = items + fresh
            val next = nextCursor(page, cursor)
            // Пустая страница, либо страница без новых элементов и курсор не сдвинулся — конец.
            val stalled = page.isEmpty() || (fresh.isEmpty() && next == cursor)
            cursor = next
            endReached = stalled || next == null
        } catch (e: Exception) {
            if (gen == generation) moreError = e.message ?: "Не удалось загрузить"
        } finally {
            if (gen == generation) loadingMore = false
        }
    }
}

/**
 * Создаёт [PagedState] и сразу грузит первую страницу. При смене ключей
 * ([keys]) состояние пересоздаётся: старые данные не смешиваются с новыми
 * (например, демо-лента с реальной после выхода из демо).
 */
@Composable
fun <T> rememberPagedState(
    vararg keys: Any?,
    keyOf: (T) -> Any,
    fetchPage: suspend (cursor: Long?) -> List<T>,
    nextCursor: (page: List<T>, cursor: Long?) -> Long?,
): PagedState<T> {
    val state = remember(*keys) { PagedState(keyOf, fetchPage, nextCursor) }
    LaunchedEffect(state) { state.reload() }
    return state
}

/**
 * Список с бесконечной подгрузкой: когда внизу списка остаётся меньше трёх
 * элементов — грузится следующая страница. Внизу: индикатор, «Повторить» при
 * ошибке или подпись «Больше нет …».
 */
@Composable
fun <T> PagedLazyColumn(
    state: PagedState<T>,
    endLabel: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    itemContent: @Composable (T) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val nearEnd by remember(state, listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            // Индекс футера — total - 1; «почти у конца» = виден предпоследний или футер.
            total > 1 && (info.visibleItemsInfo.lastOrNull()?.index ?: -1) >= total - 3
        }
    }
    LaunchedEffect(state, listState) {
        snapshotFlow { nearEnd }
            .distinctUntilChanged()
            .collect { if (it) state.loadMore() }
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = contentPadding,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(state.items, key = { state.keyOf(it) }) { item ->
            itemContent(item)
        }
        item(key = "pager-footer") {
            if (state.items.isNotEmpty()) {
                PagerFooter(
                    state = state,
                    endLabel = endLabel,
                    onRetry = { scope.launch { state.loadMore() } },
                )
            }
        }
    }
}

@Composable
private fun <T> PagerFooter(state: PagedState<T>, endLabel: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.loadingMore -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = Accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    "  Загружаем…",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
            state.moreError != null -> TextButton(onClick = onRetry) {
                Text("Не удалось загрузить — повторить", color = Accent)
            }
            state.endReached -> Text(
                endLabel,
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
            )
        }
    }
}
