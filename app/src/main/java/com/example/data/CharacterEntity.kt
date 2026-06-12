package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val gender: String, // "Male", "Female", "Unknown"
    val lineCount: Int,
    val confidence: Double,
    val dialoguesText: String // Dialogues joined with "###" selector. Format: "timestamp|||text"
) {
    // Helper to get structured dialogue pairs
    fun parsedDialogues(): List<DialogueLine> {
        if (dialoguesText.isBlank()) return emptyList()
        return dialoguesText.split("###").mapNotNull {
            val parts = it.split("|||")
            if (parts.size >= 2) {
                DialogueLine(parts[0].trim(), parts[1].trim())
            } else null
        }
    }
}

data class DialogueLine(
    val timestamp: String,
    val text: String
)
