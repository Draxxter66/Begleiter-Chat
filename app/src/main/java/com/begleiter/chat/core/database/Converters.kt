package com.begleiter.chat.core.database

import androidx.room.TypeConverter
import com.begleiter.chat.core.model.MessageRole
import com.begleiter.chat.core.model.TagSource
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {

    @TypeConverter
    fun messageRoleToString(role: MessageRole): String = role.name

    @TypeConverter
    fun stringToMessageRole(value: String): MessageRole = MessageRole.valueOf(value)

    @TypeConverter
    fun tagSourceToString(source: TagSource): String = source.name

    @TypeConverter
    fun stringToTagSource(value: String): TagSource = TagSource.valueOf(value)

    @TypeConverter
    fun listToJson(list: List<String>): String = Json.encodeToString(list)

    @TypeConverter
    fun jsonToList(json: String): List<String> = Json.decodeFromString(json)

    @TypeConverter
    fun mapToJson(map: Map<String, String>): String = Json.encodeToString(map)

    @TypeConverter
    fun jsonToMap(json: String): Map<String, String> = Json.decodeFromString(json)
}