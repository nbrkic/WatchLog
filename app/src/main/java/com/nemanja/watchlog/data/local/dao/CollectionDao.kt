package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Junction
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {
    @Insert
    suspend fun insert(collection: CollectionEntity): Long

    @Query("UPDATE collections SET name = :name, description = :description WHERE id = :id")
    suspend fun rename(id: Long, name: String, description: String?)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("""
        SELECT c.*, COUNT(cm.id) as movieCount
        FROM collections c
        LEFT JOIN collection_movies cm ON cm.collectionId = c.id
        GROUP BY c.id
        ORDER BY c.createdAt DESC
    """)
    fun observeAllWithCount(): Flow<List<CollectionWithCount>>

    @Transaction
    @Query("SELECT * FROM collections WHERE id = :collectionId")
    fun observeCollectionWithMovies(collectionId: Long): Flow<CollectionWithMoviesEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMovie(entry: CollectionMovieEntity)

    @Query("DELETE FROM collection_movies WHERE collectionId = :collectionId AND movieId = :movieId")
    suspend fun removeMovie(collectionId: Long, movieId: Int)
}

data class CollectionWithCount(
    @Embedded val collection: CollectionEntity,
    val movieCount: Int
)

data class CollectionWithMoviesEntity(
    @Embedded val collection: CollectionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "tmdbId",
        associateBy = Junction(
            value = CollectionMovieEntity::class,
            parentColumn = "collectionId",
            entityColumn = "movieId"
        )
    )
    val movies: List<MovieEntity>
)
