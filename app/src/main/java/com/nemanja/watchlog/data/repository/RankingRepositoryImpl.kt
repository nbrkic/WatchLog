package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.RankingDao
import com.nemanja.watchlog.data.local.dao.RankingWithSummary
import com.nemanja.watchlog.data.local.entity.RankingEntity
import com.nemanja.watchlog.data.local.entity.RankingEntryEntity
import com.nemanja.watchlog.domain.model.AddBlock
import com.nemanja.watchlog.domain.model.MAX_RANKING_DESCRIPTION_LENGTH
import com.nemanja.watchlog.domain.model.MAX_RANKING_NAME_LENGTH
import com.nemanja.watchlog.domain.model.RankableItem
import com.nemanja.watchlog.domain.model.RankedType
import com.nemanja.watchlog.domain.model.Ranking
import com.nemanja.watchlog.domain.model.RankingDetail
import com.nemanja.watchlog.domain.model.RankingEntry
import com.nemanja.watchlog.domain.model.RankingKind
import com.nemanja.watchlog.domain.model.addBlocker
import com.nemanja.watchlog.domain.model.allowedKinds
import com.nemanja.watchlog.domain.model.coerceRankingSize
import com.nemanja.watchlog.domain.model.reconcileOrder
import com.nemanja.watchlog.domain.repository.RankingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RankingRepositoryImpl @Inject constructor(
    private val database: WatchLogDatabase,
    private val dao: RankingDao
) : RankingRepository {

    override fun observeRankings(): Flow<List<Ranking>> =
        dao.observeAllWithSummary().map { list -> list.map { it.toDomain() } }

    override fun observeRankingCount(): Flow<Int> = dao.observeCount()

    override fun observeRanking(id: Long): Flow<RankingDetail?> =
        combine(dao.observe(id), dao.observeEntries(id)) { ranking, entries ->
            ranking?.let {
                val domainEntries = entries.map { it.toDomain() }
                RankingDetail(
                    ranking = it.toDomain(entryCount = domainEntries.size, coverPath = domainEntries.firstOrNull()?.item?.posterPath),
                    entries = domainEntries
                )
            }
        }

    override suspend fun createRanking(name: String, description: String?, size: Int, kind: RankingKind): Long =
        dao.insert(
            RankingEntity(
                name = name.cleanName(),
                description = description.cleanDescription(),
                size = coerceRankingSize(size, entryCount = 0),
                kind = kind.name,
                createdAt = System.currentTimeMillis()
            )
        )

    override suspend fun updateRanking(id: Long, name: String, description: String?, size: Int, kind: RankingKind) {
        database.withTransaction {
            val current = dao.get(id) ?: return@withTransaction
            val entries = dao.entries(id).map { it.toDomain() }
            val safeKind = if (kind in allowedKinds(entries)) kind else RankingKind.valueOf(current.kind)
            dao.update(
                id = id,
                name = name.cleanName(),
                description = description.cleanDescription(),
                size = coerceRankingSize(size, entries.size),
                kind = safeKind.name
            )
        }
    }

    override suspend fun deleteRanking(id: Long) {
        dao.delete(id)
    }

    override suspend fun addEntry(rankingId: Long, item: RankableItem): AddBlock? = database.withTransaction {
        val ranking = dao.get(rankingId) ?: return@withTransaction AddBlock.FULL
        val entries = dao.entries(rankingId).map { it.toDomain() }
        addBlocker(RankingKind.valueOf(ranking.kind), ranking.size, entries, item)?.let { return@withTransaction it }
        dao.insertEntry(
            RankingEntryEntity(
                rankingId = rankingId,
                mediaType = item.type.name,
                mediaId = item.id,
                title = item.title,
                posterPath = item.posterPath,
                year = item.year,
                position = entries.size,
                addedAt = System.currentTimeMillis()
            )
        )
        null
    }

    override suspend fun removeEntry(rankingId: Long, entryId: Long) {
        database.withTransaction {
            dao.deleteEntry(rankingId, entryId)
            // The ones below move up, so positions stay 0, 1, 2, ... with no gap.
            dao.entries(rankingId).forEachIndexed { index, entry ->
                if (entry.position != index) dao.setPosition(entry.id, index)
            }
        }
    }

    override suspend fun reorder(rankingId: Long, orderedEntryIds: List<Long>) {
        database.withTransaction {
            val existing = dao.entries(rankingId)
            val order = reconcileOrder(existing.map { it.id }, orderedEntryIds)
            val current = existing.associate { it.id to it.position }
            order.forEachIndexed { index, id -> if (current[id] != index) dao.setPosition(id, index) }
        }
    }
}

private fun String.cleanName(): String = trim().take(MAX_RANKING_NAME_LENGTH)

private fun String?.cleanDescription(): String? = this?.trim()?.take(MAX_RANKING_DESCRIPTION_LENGTH)?.takeIf { it.isNotEmpty() }

private fun RankingWithSummary.toDomain(): Ranking = ranking.toDomain(entryCount, coverPath)

private fun RankingEntity.toDomain(entryCount: Int, coverPath: String?): Ranking = Ranking(
    id = id,
    name = name,
    description = description,
    size = size,
    kind = runCatching { RankingKind.valueOf(kind) }.getOrDefault(RankingKind.MIXED),
    createdAt = createdAt,
    entryCount = entryCount,
    coverPath = coverPath
)

private fun RankingEntryEntity.toDomain(): RankingEntry = RankingEntry(
    id = id,
    item = RankableItem(
        type = runCatching { RankedType.valueOf(mediaType) }.getOrDefault(RankedType.MOVIE),
        id = mediaId,
        title = title,
        posterPath = posterPath,
        year = year
    ),
    position = position
)
