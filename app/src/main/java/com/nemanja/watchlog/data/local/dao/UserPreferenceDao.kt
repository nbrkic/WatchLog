package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.UserPreferenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserPreferenceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preferences: UserPreferenceEntity)

    @Query("SELECT * FROM user_preferences WHERE id = 0")
    fun observe(): Flow<UserPreferenceEntity?>
}
