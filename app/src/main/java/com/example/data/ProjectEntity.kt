package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val seriesName: String?,
    val episode: String,
    val createdAt: Long = System.currentTimeMillis(),
    val aiModel: String = "Gemini 3.5 Flash",
    val backupMode: Boolean = true,
    val processingMode: String = "Full Analysis", // "Translation First", "Character Labeling", "Full Analysis"
    val srtInputContent: String = "",
    val srtOutputContent: String = "",
    val targetLanguage: String = "Hindi",
    val status: String = "Created", // "Created", "Uploaded", "Completed", "Processing"
    val audioFileName: String? = null,
    val videoFileName: String? = null
)
