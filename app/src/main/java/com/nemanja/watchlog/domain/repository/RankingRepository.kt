package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.AddBlock
import com.nemanja.watchlog.domain.model.RankableItem
import com.nemanja.watchlog.domain.model.Ranking
import com.nemanja.watchlog.domain.model.RankingDetail
import com.nemanja.watchlog.domain.model.RankingKind
import kotlinx.coroutines.flow.Flow

/** The user's own rankings: ordered, sized lists of movies and shows. */
interface RankingRepository {
    /** Newest first. */
    fun observeRankings(): Flow<List<Ranking>>

    fun observeRankingCount(): Flow<Int>

    /** Null when there is no such ranking (deleted, or a stale link). */
    fun observeRanking(id: Long): Flow<RankingDetail?>

    suspend fun createRanking(name: String, description: String?, size: Int, kind: RankingKind): Long

    /**
     * Changes what a ranking is. The size is kept at least as large as what is already in it, and a kind that
     * would not accept the entries it already has is ignored - nothing in a ranking is ever thrown out by an edit.
     */
    suspend fun updateRanking(id: Long, name: String, description: String?, size: Int, kind: RankingKind)

    suspend fun deleteRanking(id: Long)

    /** Puts the title in the next free place; returns why it could not be added, or null when it was. */
    suspend fun addEntry(rankingId: Long, item: RankableItem): AddBlock?

    /** Removes an entry; the ones below move up to fill the place. */
    suspend fun removeEntry(rankingId: Long, entryId: Long)

    /** Stores the order the user arranged (entry ids, number one first). */
    suspend fun reorder(rankingId: Long, orderedEntryIds: List<Long>)
}
