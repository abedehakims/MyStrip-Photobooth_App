package com.abdul.mystrip.backend

import android.net.Uri
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import androidx.core.graphics.toColorInt
import com.abdul.mystrip.StickerItem

// @Entity annotation telling Room for make table named "projects_table"
@Entity(tableName = "projects_table")
@TypeConverters(Converters::class) // Telling this table to use the translator
data class StripProject(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0, // ID will automatically increase
    val title: String, // Name of the Project
    val description: String, // Description of the Project
    val projectType: String, // Will be filled "STRIP"
    val layoutType: String = "4x1", // Layout selection
    val timestamp: Long, // When the project was made
    val photoUris: List<Uri>, // Convert Process

    // New column for progress save
    val frameColor: Int = android.graphics.Color.WHITE,
    val stripText: String = "",

    // Pattern, BgColor, Text memory, Sticker & Elevation
    val bgPattern: String = "SOLID",
    val bgColor: Int = "#EEEEEE".toColorInt(),
    val bgText: String = "",
    val stickers: List<StickerItem> = emptyList(),
    val elevation: Float = 4f
)