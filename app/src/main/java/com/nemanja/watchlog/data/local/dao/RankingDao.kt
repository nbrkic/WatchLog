package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.RankingEntity
import com.nemanja.watchlog.data.local.entity.RankingEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RankingDao {
    @Insert
    suspend fun insert(ranking: RankingEntity): Long

    @Query("UPDATE rankings SET name = :name, description = :description, size = :size, kind = :kind WHERE id = :id")
    suspend fun update(id: Long, name: String, description: String?, size: Int, kind: String)

    @Query("DELETE FROM rankings WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM rankings WHERE id = :id")
    suspend fun get(id: Long): RankingEntity?

    @Query("""
        SELECT r.*,
            (SELECT COUNT(*) FROM ranking_entries e WHERE e.rankingId = r.id) AS entryCount,
            (SELECT e.posterPath FROM ranking_entries e WHERE e.rankingId = r.id ORDER BY e.position LIMIT 1) AS coverPath
        FROM rankings r
        ORDER BY r.createdAt DESC
    """)
    fun observeAllWithSummary(): Flow<List<RankingWithSummary>>

    @Query("SELECT * FROM rankings WHERE id = :id")
    fun observe(id: Long): Flow<RankingEntity?>

    @Query("SELECT * FROM ranking_entries WHERE rankingId = :rankingId ORDER BY position")
    fun observeEntries(rankingId: Long): Flow<List<RankingEntryEntity>>

    @Query("SELECT * FROM ranking_entries WHERE rankingId = :rankingId ORDER BY position")
    suspend fun entries(rankingId: Long): List<RankingEntryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntry(entry: RankingEntryEntity): Long

    @Query("DELETE FROM ranking_entries WHERE id = :entryId AND rankingId = :rankingId")
    suspend fun deleteEntry(rankingId: Long, entryId: Long)

    @Query("UPDATE ranking_entries SET position = :position WHERE id = :entryId")
    suspend fun setPosition(entryId: Long, position: Int)

    @Query("SELECT COUNT(*) FROM rankings")
    fun observeCount(): Flow<Int>
}

data class RankingWithSummary(
    @Embedded val ranking: RankingEntity,
    val entryCount: Int,
    val coverPath: String?
)
