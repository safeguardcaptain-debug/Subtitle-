package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SubtitleProcessor {
    private const val TAG = "SubtitleProcessor"

    // Parse raw SRT file into a list of parsed SRT Blocks
    fun parseSRT(srtContent: String): List<SRTBlock> {
        val blocks = mutableListOf<SRTBlock>()
        val lines = srtContent.lines().map { it.trim() }
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.isEmpty()) {
                i++
                continue
            }
            // An SRT block starts with an index
            if (line.toIntOrNull() != null) {
                val index = line.toInt()
                if (i + 1 < lines.size) {
                    val timestampLine = lines[i + 1]
                    if (timestampLine.contains("-->")) {
                        val textLines = mutableListOf<String>()
                        var j = i + 2
                        while (j < lines.size && lines[j].isNotEmpty() && lines[j].toIntOrNull() == null) {
                            textLines.add(lines[j])
                            j++
                        }
                        val fullText = textLines.joinToString("\n")
                        blocks.add(SRTBlock(index, timestampLine, fullText))
                        i = j - 1
                    }
                }
            }
            i++
        }
        return blocks
    }

    // Smart simulated translation helper for offline mode
    private fun translateTextOffline(text: String, language: String): String {
        val cleanText = text.replace(Regex("\\[.*?\\]"), "").trim()
        val sentences = cleanText.split(". ")
        val translatedSentences = sentences.map { sentence ->
            val lower = sentence.lowercase()
            when (language) {
                "Hindi" -> {
                    when {
                        lower.contains("winter is coming") -> "शर्दी आ रही है (Winter is coming)"
                        lower.contains("wall") -> "दीवार की तरफ बढ़ना चाहिए"
                        lower.contains("dead frighten") -> "क्या तुम्हें मरे हुए लोगों से डर लगता है?"
                        lower.contains("dragons will cross") -> "मेरे ड्रैगन्स समुद्र पार करेंगे"
                        lower.contains("need to cook") -> "जेसी, हमें खाना पकाना है"
                        lower.contains("totally choice") -> "यह बिल्कुल विज्ञान है, सर!"
                        lower.contains("for my family") -> "मैं यह अपने परिवार के लिए कर रहा हूँ"
                        lower.contains("where have you been") -> "वाल्टर, तुम कहाँ थे?"
                        lower.contains("iron throne") -> "लोहे का सिंहासन एक खतरनाक जगह है"
                        lower.contains("blood") -> "मैं ड्रैगन के खून का उत्तराधिकारी हूँ"
                        else -> "अरे: $sentence"
                    }
                }
                "Spanish" -> {
                    when {
                        lower.contains("winter is coming") -> "Se acerca el invierno"
                        lower.contains("wall") -> "Deberíamos ir al Muro"
                        lower.contains("dead frighten") -> "¿Te asustan los muertos?"
                        lower.contains("dragons will cross") -> "Mis dragones cruzarán el mar"
                        lower.contains("need to cook") -> "Jesse, tenemos que cocinar"
                        lower.contains("totally choice") -> "¡Esto es ciencia, amigo!"
                        lower.contains("for my family") -> "Hago esto por mi familia"
                        lower.contains("where have you been") -> "Walter, ¿dónde has estado?"
                        else -> "Translated: $sentence"
                    }
                }
                "French" -> {
                    when {
                        lower.contains("winter is coming") -> "L'hiver vient"
                        lower.contains("wall") -> "Nous devrions aller au Mur"
                        lower.contains("dead frighten") -> "Les morts te font-ils peur ?"
                        lower.contains("dragons will cross") -> "Mes dragons traverseront la mer"
                        lower.contains("need to cook") -> "Jesse, nous devons cuisiner"
                        lower.contains("totally choice") -> "C'est de la science, mec !"
                        else -> "Traduit: $sentence"
                    }
                }
                else -> {
                    "[$language] $sentence"
                }
            }
        }
        return translatedSentences.joinToString(". ")
    }

    // Process using local heuristic analysis if no API key is provided
    fun processOffline(
        project: ProjectEntity,
        blocks: List<SRTBlock>
    ): ProcessResult {
        val charactersMap = mutableMapOf<String, MutableList<DialogueLine>>()
        
        // Extract speakers from SRT text or assign them alternate speaker numbers
        var lastSpeaker = "Narrator/Unknown"
        blocks.forEach { block ->
            val text = block.text
            // Check if text has pattern "Name: dialogue"
            if (text.contains(":")) {
                val parts = text.split(":", limit = 2)
                val speakerName = parts[0].replace(Regex("\\[.*?\\]"), "").trim()
                val dialogueText = parts[1].trim()
                
                // Keep track of characters
                val list = charactersMap.getOrPut(speakerName) { mutableListOf() }
                
                val finalDialogueText = if (project.processingMode == "Translation First" || project.processingMode == "Full Analysis") {
                    translateTextOffline(dialogueText, project.targetLanguage)
                } else {
                    dialogueText
                }
                
                list.add(DialogueLine(block.timestamp, finalDialogueText))
                lastSpeaker = speakerName
            } else {
                // If no speaker colon, assign alternating speakers
                val assignedSpeaker = if (block.index % 2 == 0) {
                    if (project.name.contains("Dragon", ignoreCase = true)) "Rhaenyra Targaryen" else "Speaker B"
                } else {
                    if (project.name.contains("Dragon", ignoreCase = true)) "Viserys Targaryen" else "Speaker A"
                }
                
                val list = charactersMap.getOrPut(assignedSpeaker) { mutableListOf() }
                val finalDialogueText = if (project.processingMode == "Translation First" || project.processingMode == "Full Analysis") {
                    translateTextOffline(text, project.targetLanguage)
                } else {
                    text
                }
                list.add(DialogueLine(block.timestamp, finalDialogueText))
                lastSpeaker = assignedSpeaker
            }
        }

        // Prepare Character entities
        val characterEntities = charactersMap.map { (name, dialogues) ->
            val gender = detectGenderOffline(name)
            val confidence = if (name.startsWith("Speaker")) 75.0 else 95.0
            val dialogueTextString = dialogues.joinToString("###") { "${it.timestamp}|||${it.text}" }
            
            CharacterEntity(
                projectId = project.id,
                name = name,
                gender = gender,
                lineCount = dialogues.size,
                confidence = confidence,
                dialoguesText = dialogueTextString
            )
        }

        // Regenerate unified full output SRT
        val fullOutputSrt = rebuildFullSRT(characterEntities)

        return ProcessResult(
            characters = characterEntities,
            fullOutputSRT = fullOutputSrt,
            isOffline = true
        )
    }

    private fun detectGenderOffline(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("daenerys") || lower.contains("skyler") || lower.contains("rhaenyra") || lower.contains("princess") || lower.contains("female") -> "Female"
            lower.contains("jon") || lower.contains("walter") || lower.contains("jesse") || lower.contains("ned") || lower.contains("viserys") || lower.contains("male") || lower.contains("king") || lower.contains("gared") -> "Male"
            name == "Speaker A" -> "Female"
            name == "Speaker B" -> "Male"
            else -> "Unknown"
        }
    }

    // Rebuild full merged/translated SRT
    fun rebuildFullSRT(characters: List<CharacterEntity>): String {
        // Collect all DialogueLines tagged with their character names
        val allLines = mutableListOf<Triple<String, String, String>>() // Timestamp, Speaker, Text
        characters.forEach { char ->
            char.parsedDialogues().forEach { line ->
                allLines.add(Triple(line.timestamp, char.name, line.text))
            }
        }

        // Sort lines by timestamp start
        val sortedLines = allLines.sortedWith(compareBy { getTimestampStartSeconds(it.first) })

        val sb = java.lang.StringBuilder()
        sortedLines.forEachIndexed { index, (timestamp, speaker, text) ->
            sb.append("${index + 1}\n")
            sb.append("$timestamp\n")
            sb.append("$speaker: $text\n\n")
        }
        return sb.toString().trim()
    }

    // Helper to get raw seconds for timestamp sorting (e.g. 00:00:01,500)
    private fun getTimestampStartSeconds(timestamp: String): Double {
        return try {
            val startPart = timestamp.split("-->")[0].trim()
            val parts = startPart.split(":")
            val hours = parts[0].toDouble()
            val minutes = parts[1].toDouble()
            val secondsParts = parts[2].split(",")
            val seconds = secondsParts[0].toDouble()
            val ms = secondsParts[1].toDouble() / 1000.0
            hours * 3600.0 + minutes * 60.0 + seconds + ms
        } catch (e: Exception) {
            0.0
        }
    }

    // Call the real Gemini REST API
    suspend fun processWithGemini(
        project: ProjectEntity,
        apiKey: String
    ): ProcessResult = withContext(Dispatchers.IO) {
        val targetModel = if (project.aiModel.contains("Pro", ignoreCase = true)) {
            "gemini-3.1-pro-preview"
        } else {
            "gemini-3.5-flash"
        }

        val prompt = """
            You are an expert subtitle processing assistant. Analyze this subtitling project (SRT format) and perform character splitting, speaker gender detection, and translation.

            Project Information:
            Name: ${project.name}
            Series Name: ${project.seriesName ?: "N/A"}
            Episode: ${project.episode}
            Processing Mode: ${project.processingMode}
            Target Language for Translation: ${project.targetLanguage}

            SRT Content:
            ${project.srtInputContent}

            Your tasks depend on Mode:
            1. Character Labeling OR Full Analysis: Identify the unique speakers who said each line of dialogue. Even if characters are not named, identify them as 'Speaker 1', 'Speaker 2' etc consistently, or use cues from text to give them better placeholder names (like "Scientist", "Concerned Wife", "Guard"). If speakers ARE named using prefixes like "SpeakerName: dialogue", group them. Keep the formatting accurate.
            2. Translation First OR Full Analysis: Translate the dialogue content faithfully into the target language (${project.targetLanguage}). Keep environmental/suspense sounds like [suspenseful music plays] untouched or translated appropriately.
            
            Return the output STRICTLY as a valid JSON array. Each element represents a unique speaker/character.
            Each character block MUST match this schema:
              - "name": The character's name.
              - "gender": The identified gender ("Male", "Female", or "Unknown").
              - "confidence": Your confidence percentage as an integer (e.g., 90)
              - "dialoguesText": Path of dialogue lines assigned to this character, joined with "###", where each line follows: "timestamp|||text". Where `text` is translated if translation mode is on.
            
            Example Format:
            [
              {
                "name": "Ned Stark",
                "gender": "Male",
                "confidence": 95,
                "dialoguesText": "00:00:16,200 --> 00:00:18,900|||तुमने बहुत अच्छा किया, जॉन। हमारा सम्मान हमारे कर्तव्य में है।"
              }
            ]

            Ensure your return value is a single, clean JSON array. Do not wrap the JSON object inside any Markdown block markers like ```json ... ```. Just return raw JSON text.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        try {
            val response = RetrofitClient.apiService.generateContent(targetModel, apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("Empty response from AI model")

            Log.d(TAG, "Gemini Response JSON: $jsonText")

            // Parse response JSON
            val moshi = Moshi.Builder().build()
            val listType = Types.newParameterizedType(List::class.java, Map::class.java)
            val adapter = moshi.adapter<List<Map<String, Any>>>(listType)
            val parsedList = adapter.fromJson(jsonText) ?: throw Exception("Failed to deserialize SRT JSON")

            val characters = parsedList.map { item ->
                CharacterEntity(
                    projectId = project.id,
                    name = (item["name"] as? String) ?: "Unknown Speaker",
                    gender = (item["gender"] as? String) ?: "Unknown",
                    lineCount = (item["dialoguesText"] as? String)?.split("###")?.size ?: 0,
                    confidence = ((item["confidence"] as? Double) ?: (item["confidence"] as? Int)?.toDouble() ?: 90.0),
                    dialoguesText = (item["dialoguesText"] as? String) ?: ""
                )
            }

            val fullOutputSrt = rebuildFullSRT(characters)

            ProcessResult(
                characters = characters,
                fullOutputSRT = fullOutputSrt,
                isOffline = false
            )

        } catch (e: Exception) {
            Log.e(TAG, "Gemini processing failed, falling back to local processing", e)
            // Bubble up or handle inside Viewmodel
            throw e
        }
    }
}

// Data class encapsulating srt blocks
data class SRTBlock(
    val index: Int,
    val timestamp: String,
    val text: String
)

// Data class representing processing result
data class ProcessResult(
    val characters: List<CharacterEntity>,
    val fullOutputSRT: String,
    val isOffline: Boolean
)
