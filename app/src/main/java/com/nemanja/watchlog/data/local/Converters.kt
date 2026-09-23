package com.nemanja.watchlog.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromGenreIds(genreIds: List<Int>): String = genreIds.joinToString(",")

    @TypeConverter
    fun toGenreIds(value: String): List<Int> =
        if (value.isEmpty()) emptyList() else value.split(",").map { it.toInt() }
}
