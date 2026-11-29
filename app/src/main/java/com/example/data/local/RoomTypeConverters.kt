package com.example.data.local

import androidx.room.TypeConverter

class RoomTypeConverters {
    @TypeConverter
    fun fromStringList(values: List<String>): String =
        values.filter { it.isNotBlank() }.joinToString(separator = DELIMITER)

    @TypeConverter
    fun toStringList(serialized: String): List<String> =
        if (serialized.isBlank()) emptyList()
        else serialized.split(DELIMITER).filter { it.isNotBlank() }

    private companion object {
        const val DELIMITER = "|"
    }
}
