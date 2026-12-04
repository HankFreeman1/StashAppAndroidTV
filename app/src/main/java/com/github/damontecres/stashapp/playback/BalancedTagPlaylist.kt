package com.github.damontecres.stashapp.playback

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.api.Query
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.HierarchicalCountInput
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.TagFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.suppliers.DataSupplierFactory
import com.github.damontecres.stashapp.suppliers.DataSupplierOverride
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.suppliers.StashPagingSource
import com.github.damontecres.stashapp.util.PageSource
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * A random playlist that takes turns between tags instead of picking from all videos at once, so a tag with many
 * videos doesn't crowd out the rest. Each turn picks a tag at random, weighted by the square root of its number of
 * videos: bigger tags still come up more often, just far less than with a plain random sort.
 *
 * The tags are the ones the filter matches any of, or every tag with videos if the filter has no tag condition. A video
 * with several of them only counts for the smallest, so it's played once. Videos without files are left out, since
 * they can't be played. The order only depends on the filter and its random seed, so it's the same everywhere it's
 * built from the same filter: the grid, the playlist, and when resuming.
 */
class BalancedTagPlaylist private constructor(
    private val server: StashServer,
    private val filterArgs: FilterArgs,
    private val tags: List<TagFilter>,
    private val seed: Int,
) {
    private class TagFilter(
        val sceneFilter: SceneFilterType,
        val count: Int,
    )

    /**
     * The playlist's videos as returned by [filterArgs] with [override]. Every source has the same order.
     */
    fun source(override: DataSupplierOverride?): PageSource<StashData> = Source(override)

    private inner class Source(
        private val supplierOverride: DataSupplierOverride?,
    ) : PageSource<StashData> {
        private inner class TagItems(
            tag: TagFilter,
        ) {
            val source =
                StashPagingSource<Query.Data, StashData, StashData, Query.Data>(
                    QueryEngine(server),
                    DataSupplierFactory(server.version).create(
                        filterArgs.copy(objectFilter = tag.sceneFilter, override = supplierOverride),
                    ),
                ) { _, _, item -> item }
            var remaining = tag.count
            val weight = sqrt(tag.count.toDouble())
            val items = ArrayDeque<StashData>()
            var pagesFetched = 0
        }

        private val tagItems = tags.map { TagItems(it) }
        private val total = tags.sumOf { it.count }
        private val random = Random(seed)
        private val order = mutableListOf<StashData>()
        private val mutex = Mutex()

        override suspend fun getCount(): Int = total

        override suspend fun fetchPage(
            page: Int,
            loadSize: Int,
        ): List<StashData> =
            mutex.withLock {
                val start = (page - 1) * loadSize
                val end = minOf(start + loadSize, total)
                while (order.size < end) {
                    order.add(next() ?: break)
                }
                if (start < order.size) order.subList(start, minOf(end, order.size)).toList() else listOf()
            }

        private suspend fun next(): StashData? {
            while (true) {
                val active = tagItems.filter { it.remaining > 0 }
                if (active.isEmpty()) return null
                var pick = random.nextDouble() * active.sumOf { it.weight }
                val tag = active.firstOrNull { pick -= it.weight; pick < 0 } ?: active.last()
                if (tag.items.isEmpty()) {
                    tag.pagesFetched++
                    tag.items.addAll(tag.source.fetchPage(tag.pagesFetched, TAG_PAGE_SIZE))
                }
                val item = tag.items.removeFirstOrNull()
                if (item != null) {
                    tag.remaining--
                    return item
                }
                // Fewer than counted, e.g. videos removed since, so this tag is done
                tag.remaining = 0
            }
        }
    }

    companion object {
        private const val TAG = "BalancedTagPlaylist"
        private const val TAG_PAGE_SIZE = 50
        private const val MAX_CONCURRENT_COUNTS = 6

        /**
         * Returns null if [filterArgs] isn't a random scene filter whose videos can be balanced across tags: it must
         * match any of two or more tags, or have no tag condition at all
         */
        suspend fun create(
            server: StashServer,
            filterArgs: FilterArgs,
        ): BalancedTagPlaylist? {
            val sortAndDirection = filterArgs.sortAndDirection
            if (filterArgs.dataType != DataType.SCENE || !sortAndDirection.isRandom) return null
            val baseFilter = filterArgs.objectFilter as SceneFilterType? ?: SceneFilterType()
            val sceneFilter =
                if (baseFilter.file_count.getOrNull() == null) {
                    baseFilter.copy(
                        file_count =
                            Optional.present(IntCriterionInput(value = 0, modifier = CriterionModifier.GREATER_THAN)),
                    )
                } else {
                    baseFilter
                }
            val tagCriterion = sceneFilter.tags.getOrNull()
            val filterTagIds =
                if (tagCriterion == null) {
                    null
                } else {
                    val ids = tagCriterion.value.getOrNull().orEmpty()
                    val excludes = tagCriterion.excludes.getOrNull().orEmpty()
                    if (tagCriterion.modifier != CriterionModifier.INCLUDES || ids.size < 2 || excludes.isNotEmpty()) {
                        return null
                    }
                    ids.toSet()
                }

            val queryEngine = QueryEngine(server)
            val dataSupplierFactory = DataSupplierFactory(server.version)
            val tagsWithScenes =
                StashPagingSource<Query.Data, StashData, StashData, Query.Data>(
                    queryEngine,
                    dataSupplierFactory.create(
                        FilterArgs(
                            DataType.TAG,
                            objectFilter =
                                TagFilterType(
                                    scene_count =
                                        Optional.present(
                                            HierarchicalCountInput(
                                                value = 0,
                                                modifier = CriterionModifier.GREATER_THAN,
                                            ),
                                        ),
                                ),
                        ),
                    ),
                ) { _, _, item -> item }.fetchPage(1, 10_000).filterIsInstance<TagData>()
            // Smallest first, so a video with several tags counts for the smallest
            val tags =
                tagsWithScenes
                    .filter { filterTagIds == null || it.id in filterTagIds }
                    .sortedWith(compareBy({ it.scene_count }, { it.id }))
            if (tags.size < 2) return null

            val depth = tagCriterion?.depth ?: Optional.absent()
            val semaphore = Semaphore(MAX_CONCURRENT_COUNTS)
            val tagFilters =
                coroutineScope {
                    tags
                        .mapIndexed { index, tag ->
                            async {
                                semaphore.withPermit {
                                    val tagFilter =
                                        sceneFilter.copy(
                                            tags =
                                                Optional.present(
                                                    HierarchicalMultiCriterionInput(
                                                        value = Optional.present(listOf(tag.id)),
                                                        modifier = CriterionModifier.INCLUDES,
                                                        depth = depth,
                                                        excludes = Optional.present(tags.take(index).map { it.id }),
                                                    ),
                                                ),
                                        )
                                    val count =
                                        StashPagingSource<Query.Data, StashData, StashData, Query.Data>(
                                            queryEngine,
                                            dataSupplierFactory.create(filterArgs.copy(objectFilter = tagFilter)),
                                        ) { _, _, item -> item }.getCount()
                                    if (count > 0) TagFilter(tagFilter, count) else null
                                }
                            }
                        }.awaitAll()
                        .filterNotNull()
                }
            if (tagFilters.size < 2) return null
            val seed = sortAndDirection.randomSeed.takeIf { it >= 0 } ?: Random.nextInt(Int.MAX_VALUE)
            Log.d(TAG, "Balancing across ${tagFilters.size} tags, ${tagFilters.sumOf { it.count }} videos, seed=$seed")
            return BalancedTagPlaylist(server, filterArgs, tagFilters, seed)
        }
    }
}
