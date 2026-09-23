package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Single-row settings table (theme, language, ...). Always uses id = 0. */
@Entity(tableName = "user_preferences")
data class UserPreferenceEntity(
    @PrimaryKey val id: Int = 0,
    val themeMode: String = "SYSTEM",
    val language: String = "EN"
)
