package com.github.damontecres.stashapp.ui

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apollographql.apollo.api.Query
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.playback.BalancedTagPlaylist
import com.github.damontecres.stashapp.suppliers.DataSupplierFactory
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.suppliers.StashPagingSource
import com.github.damontecres.stashapp.util.AlphabetSearchUtils
import com.github.damontecres.stashapp.util.ComposePager
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.PageSource
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class FilterViewModel : ViewModel() {
    private var server: StashServer? = null
    val pager = MutableLiveData<ComposePager<StashData>>()

    val currentFilter: FilterArgs? get() = pager.value?.filter
    val dataType: DataType? get() = currentFilter?.dataType

    private var job: Job? = null

    /**
     * @param balanceByTag if a random filter's order should be balanced across tags, see [BalancedTagPlaylist]
     */
    fun setFilter(
        server: StashServer,
        filterArgs: FilterArgs,
        columns: Int,
        balanceByTag: Boolean = false,
    ) {
        if (pager.value?.filter != filterArgs || server != this.server) {
            job?.cancel()
            Log.d("FilterPageViewModel", "filterArgs=$filterArgs, columns=$columns")
            this.server = server
            job =
                viewModelScope.launch(LoggingCoroutineExceptionHandler(server, viewModelScope)) {
                    val balanced =
                        if (balanceByTag) {
                            try {
                                BalancedTagPlaylist.create(server, filterArgs)
                            } catch (ex: Exception) {
                                Log.w("FilterPageViewModel", "Couldn't balance across tags", ex)
                                null
                            }
                        } else {
                            null
                        }
                    val pagingSource =
                        balanced?.source(filterArgs.override) ?: StashPagingSource(
                            QueryEngine(server),
                            DataSupplierFactory(server.version).create<Query.Data, StashData, Query.Data>(filterArgs),
                        ) { _, _, item -> item }
                    val pager =
                        ComposePager(filterArgs, pagingSource, viewModelScope, pageSize = columns * 10)
                    pager.init()
                    this@FilterViewModel.pager.value = pager
                }
        }
    }

    /**
     * Like [setFilter], but the items come from [source] instead of querying [filterArgs] directly
     */
    fun setSource(
        server: StashServer,
        filterArgs: FilterArgs,
        source: PageSource<StashData>,
        columns: Int,
    ) {
        if (pager.value?.filter != filterArgs || server != this.server) {
            job?.cancel()
            this.server = server
            val pager = ComposePager(filterArgs, source, viewModelScope, pageSize = columns * 10)
            job =
                viewModelScope.launch(LoggingCoroutineExceptionHandler(server, viewModelScope)) {
                    pager.init()
                    this@FilterViewModel.pager.value = pager
                }
        }
    }

    suspend fun findLetterPosition(letter: Char): Int {
        val server = this.server!!
        val filter = this.pager.value!!.filter

        val dataSupplierFactory = DataSupplierFactory(server.version)
        val letterPosition =
            AlphabetSearchUtils.findPosition(
                letter,
                filter,
                QueryEngine(server),
                dataSupplierFactory,
            )
        val jumpPosition =
            if (filter.sortAndDirection.direction == SortDirectionEnum.DESC) {
                // Reverse if sorting descending
                pager.value!!.size - letterPosition - 1
            } else {
                letterPosition
            }
        return jumpPosition
    }
}
