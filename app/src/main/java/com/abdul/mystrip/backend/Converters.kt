package com.abdul.mystrip.backend

import androidx.room.TypeConverter
import android.net.Uri
import androidx.core.net.toUri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.abdul.mystrip.StickerItem

// Translator class for SQLITE
class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromStickerList(value: List<StickerItem>?): String {
        // Save as string path from gson to JSON
        return gson.toJson(value)
    }

    @TypeConverter
    fun toStickerList(value: String): List<StickerItem>? {
        // Translating sticker from database and return into List<StickerItem>
        val listType = object : TypeToken<List<StickerItem>>() {}.type
        return gson.fromJson(value, listType)
    }

    @TypeConverter
    fun fromUriList(value: List<Uri>?): String {
        // Save as string path to avoid gson error
        return gson.toJson(value?.map { it.toString() })
    }

    @TypeConverter
    fun toUriList(value: String): List<Uri>? {
        // Translating text from database and return into a List<Uri>
        val listType = object : TypeToken<List<String>>() {}.type
        val stringList: List<String>? = gson.fromJson(value, listType)
        return stringList?.map { it.toUri() }
    }
} // This converter functionally to convert the JSON data to a long text that can readable by Kotlin