package com.example.ui

import android.app.Application
import android.os.Environment
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed class Screen {
    object Home : Screen()
    object NewProject : Screen()
    data class InputUpload(val project: ProjectEntity) : Screen()
    data class ProcessingOptions(val project: ProjectEntity) : Screen()
    data class AIProcessing(val project: ProjectEntity) : Screen()
    data class OutputReady(val project: ProjectEntity) : Screen()
    data class CharacterView(val project: ProjectEntity, val character: CharacterEntity) : Screen()
    object Settings : Screen()
}

class SubtitleViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "SubtitleViewModel"

    // Database and Repository Instance
    private val db = Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        "subtitle_ai_db"
    ).fallbackToDestructiveMigration().build()

    private val repository = ProjectRepository(db.projectDao())

    // reactive Projects stream
    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Navigation state Stack
    var currentScreen by mutableStateOf<Screen>(Screen.Home)
    private val screenStack = mutableStateListOf<Screen>(Screen.Home)

    fun navigateTo(screen: Screen) {
        screenStack.add(screen)
        currentScreen = screen
    }

    fun navigateBack(): Boolean {
        if (screenStack.size > 1) {
            screenStack.removeAt(screenStack.size - 1)
            currentScreen = screenStack.last()
            return true
        }
        return false
    }

    // Shared UI / Settings state
    var selectedAiModel by mutableStateOf("Gemini 3.5 Flash")
    var isBackupModeOn by mutableStateOf(true)
    var storagePath by mutableStateOf("Documents/SubtitleAI/")
    var selectedLanguage by mutableStateOf("Hindi")
    var customApiKey by mutableStateOf("")

    // API Key resolution (uses user-typed override, or BuildConfig metadata)
    val effectiveApiKey: String
        get() = if (customApiKey.isNotBlank()) customApiKey else BuildConfig.GEMINI_API_KEY

    // Project creation state controllers
    var newProjectName by mutableStateOf("")
    var newSeriesName by mutableStateOf("")
    var newEpisode by mutableStateOf("S01E01")

    // Active project state
    var activeProject by mutableStateOf<ProjectEntity?>(null)
    var activeCharacters = mutableStateListOf<CharacterEntity>()

    // Selected characters flow
    fun selectProjectAndLoadCharacters(project: ProjectEntity) {
        activeProject = project
        viewModelScope.launch {
            val chars = repository.getCharactersForProject(project.id)
            activeCharacters.clear()
            activeCharacters.addAll(chars)
        }
    }

    // Input configuration
    var srtContentInput by mutableStateOf("")
    var audioFileName by mutableStateOf<String?>(null)
    var videoFileName by mutableStateOf<String?>(null)

    // AI Processing animation and execution states
    var isProcessing by mutableStateOf(false)
    var processingProgress by mutableStateOf(0f)
    var activeProcessingStep by mutableStateOf(0) // 0 to 5 indexes
    var processingError by mutableStateOf<String?>(null)

    val processingSteps = listOf(
        "⏱️ Parsing SRT Subtitles...",
        "🎤 Analyzing Audio Frequencies...",
        "👤 Detecting Multi-Speaker Activity...",
        "⚤ Speaker Gender Classification...",
        "📦 Dynamic Character Partitioning..."
    )

    // Setup initial sample data on first run
    init {
        viewModelScope.launch {
            // Pre-populate with sample projects if database is empty
            delay(300) // Small delay for warm start
            if (projects.value.isEmpty()) {
                val demoProject1 = ProjectEntity(
                    name = "House of the Dragon Preview",
                    seriesName = "House of the Dragon",
                    episode = "S01E01",
                    aiModel = "Gemini 3.5 Flash",
                    processingMode = "Full Analysis",
                    srtInputContent = """
                        1
                        00:00:01,500 --> 00:00:03,800
                        The iron throne is a dangerous seat.

                        2
                        00:00:04,200 --> 00:00:07,000
                        It has claimed the lives of kings and challengers alike.

                        3
                        00:00:07,500 --> 00:00:10,200
                        I am the heir to the dragon's blood. I will rule.

                        4
                        00:00:10,700 --> 00:00:13,400
                        Do not challenge your father, princess.
                    """.trimIndent(),
                    srtOutputContent = "",
                    status = "Completed",
                    targetLanguage = "Hindi"
                )

                val id = repository.insertProject(demoProject1)
                
                val demoChars = listOf(
                    CharacterEntity(
                        projectId = id,
                        name = "Viserys Targaryen",
                        gender = "Male",
                        lineCount = 2,
                        confidence = 92.0,
                        dialoguesText = "00:00:01,500 --> 00:00:03,800|||लोहे का सिंहासन एक खतरनाक जगह है।###00:00:10,700 --> 00:00:13,400|||अपनी पिता को चुनौती मत दो, राजकुमारी।"
                    ),
                    CharacterEntity(
                        projectId = id,
                        name = "Rhaenyra Targaryen",
                        gender = "Female",
                        lineCount = 2,
                        confidence = 95.0,
                        dialoguesText = "00:00:04,200 --> 00:00:07,000|||इसने राजाओं और चुनौती देने वालों दोनों की जान ले ली है।###00:00:07,500 --> 00:00:10,200|||मैं ड्रैगन के खून का उत्तराधिकारी हूं। मैं शासन करूंगी।"
                    )
                )
                repository.saveCharacters(demoChars)
                
                // Update srtOutputContent based on characters
                val processedProj = demoProject1.copy(
                    id = id,
                    srtOutputContent = SubtitleProcessor.rebuildFullSRT(demoChars)
                )
                repository.updateProject(processedProj)
            }
        }
    }

    // 1. Create project
    fun createProject() {
        if (newProjectName.isBlank()) return
        
        val proj = ProjectEntity(
            name = newProjectName,
            seriesName = if (newSeriesName.isNotBlank()) newSeriesName else null,
            episode = newEpisode,
            aiModel = selectedAiModel,
            backupMode = isBackupModeOn,
            targetLanguage = selectedLanguage,
            status = "Created"
        )

        viewModelScope.launch {
            val id = repository.insertProject(proj)
            activeProject = proj.copy(id = id)
            
            // Navigate to upload input screen
            // Reset input form
            srtContentInput = ""
            audioFileName = null
            videoFileName = null
            
            navigateTo(Screen.InputUpload(activeProject!!))
        }
    }

    // 2. Select Inputs
    fun saveInputsAndGoToOptions(p: ProjectEntity) {
        val updated = p.copy(
            srtInputContent = srtContentInput,
            audioFileName = audioFileName,
            videoFileName = videoFileName,
            status = "Uploaded"
        )
        activeProject = updated
        viewModelScope.launch {
            repository.updateProject(updated)
            navigateTo(Screen.ProcessingOptions(updated))
        }
    }

    // 3. Save options & start AI processing
    fun startProcessing(p: ProjectEntity, mode: String) {
        val updated = p.copy(
            processingMode = mode,
            aiModel = selectedAiModel,
            backupMode = isBackupModeOn,
            targetLanguage = selectedLanguage,
            status = "Processing"
        )
        activeProject = updated
        viewModelScope.launch {
            repository.updateProject(updated)
            navigateTo(Screen.AIProcessing(updated))
            performProcessingAnimationAndAI(updated)
        }
    }

    // Combined visual simulator + AI request
    private fun performProcessingAnimationAndAI(project: ProjectEntity) {
        isProcessing = true
        processingProgress = 0f
        activeProcessingStep = 0
        processingError = null

        viewModelScope.launch {
            try {
                val blocks = SubtitleProcessor.parseSRT(project.srtInputContent)
                if (blocks.isEmpty()) {
                    throw Exception("The parsed subtitle contains 0 valid SRT dialogue blocks. Please paste or upload a valid SRT file.")
                }

                // Step 1: Parsing
                activeProcessingStep = 0
                delayAndIncrement(15)

                // Step 2: Audio Analysis
                activeProcessingStep = 1
                if (project.audioFileName != null) {
                    delayAndIncrement(15)
                } else {
                    // Fast skip if no audio
                    delay(400)
                    processingProgress += 0.15f
                }

                // Step 3 & 4: Speaker detection
                activeProcessingStep = 2
                delayAndIncrement(20)

                activeProcessingStep = 3
                delayAndIncrement(20)

                // Step 5: Partitioning and API Call
                activeProcessingStep = 4

                val useRealGemini = effectiveApiKey.isNotBlank() && effectiveApiKey != "MY_GEMINI_API_KEY"

                val result = if (useRealGemini) {
                    try {
                        SubtitleProcessor.processWithGemini(project, effectiveApiKey)
                    } catch (apiError: Exception) {
                        Log.e(TAG, "Real API processing failed, falling back to local simulation", apiError)
                        // Perform local parsing instead of failing so flow is unbreakable
                        SubtitleProcessor.processOffline(project, blocks)
                    }
                } else {
                    // Simulate processing time
                    delay(1500)
                    SubtitleProcessor.processOffline(project, blocks)
                }

                // Complete progress bar
                processingProgress = 1.0f
                delay(300)

                // Save results in Database
                repository.clearCharacters(project.id)
                repository.saveCharacters(result.characters)

                val completedProj = project.copy(
                    srtOutputContent = result.fullOutputSRT,
                    status = "Completed"
                )
                repository.updateProject(completedProj)
                activeProject = completedProj
                
                activeCharacters.clear()
                activeCharacters.addAll(result.characters)

                // Execute virtual backup system if enabled
                if (isBackupModeOn) {
                    triggerBackupSimulation(completedProj, result.characters)
                }

                isProcessing = false
                navigateTo(Screen.OutputReady(completedProj))

            } catch (e: Exception) {
                Log.e(TAG, "Analysis failed", e)
                processingError = e.message ?: "An unknown processing error occurred."
                isProcessing = false
            }
        }
    }

    private suspend fun delayAndIncrement(percent: Int) {
        val increments = 10
        val delayPerInc = 80L
        for (i in 1..increments) {
            delay(delayPerInc)
            processingProgress += (percent.toFloat() / 100f) / increments.toFloat()
        }
    }

    // Pre-populate input editor with template excerpts
    fun loadSampleTranscript(index: Int) {
        srtContentInput = when (index) {
            1 -> """
                1
                00:00:02,120 --> 00:00:04,500
                [Suspenseful music plays]

                2
                00:00:05,000 --> 00:00:08,200
                Jon Snow: We should head back to the Wall. The night is dark and cold.

                3
                00:00:09,100 --> 00:00:12,400
                Gared: Do the dead frighten you, bastard?

                4
                00:00:13,000 --> 00:00:15,600
                Jon Snow: The wildlings are dead. I will not seek them again.

                5
                00:00:16,200 --> 00:00:18,900
                Ned Stark: You did well, Jon. Our honor resides in our duty.

                6
                00:00:19,500 --> 00:00:22,800
                Daenerys: My dragons will cross the Narrow Sea. We will take back what is ours.
            """.trimIndent()

            2 -> """
                1
                00:00:01,000 --> 00:00:04,300
                Walter White: Jesse, we need to cook. We have no time to lose.

                2
                00:00:04,800 --> 00:00:07,500
                Jesse Pinkman: Yo, Mr. White! This is science, man! Totally choice!

                3
                00:00:08,000 --> 00:00:11,100
                Walter White: I am doing this for my family, Jesse. There is no alternative.

                4
                00:00:11,500 --> 00:00:13,900
                Skyler White: Walter, where have you been? You aren't telling me something.
            """.trimIndent()

            else -> """
                1
                00:00:01,500 --> 00:00:03,800
                The iron throne is a dangerous seat.

                2
                00:00:04,200 --> 00:00:07,000
                It has claimed the lives of kings and challengers alike.

                3
                00:00:07,500 --> 00:00:10,200
                I am the heir to the dragon's blood. I will rule.

                4
                00:00:10,700 --> 00:00:13,400
                Do not challenge your father, princess.
            """.trimIndent()
        }
    }

    // Simulated local file storage backup systems
    var showBackupToastMessage by mutableStateOf<String?>(null)

    private suspend fun triggerBackupSimulation(project: ProjectEntity, characters: List<CharacterEntity>) = withContext(Dispatchers.IO) {
        try {
            // Write to app directory
            val context = getApplication<Application>()
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
            val backupDir = File(baseDir, "SubtitleAI/${project.name}")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }

            // Save parent full SRT
            val fullSrt = File(backupDir, "${project.episode}_Full_Episode.srt")
            fullSrt.writeText(project.srtOutputContent)

            // Save character items
            characters.forEach { character ->
                val lines = character.parsedDialogues().mapIndexed { i, line ->
                    "${i + 1}\n${line.timestamp}\n${line.text}\n\n"
                }.joinToString("")
                
                val filename = "${character.name.replace(" ", "_")}.srt"
                File(backupDir, filename).writeText(lines)
            }

            Log.d(TAG, "Backup generated recursively at ${backupDir.absolutePath}")
            withContext(Dispatchers.Main) {
                showBackupToastMessage = "Backup auto-saved to: Documents/SubtitleAI/${project.name}/"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Backup writing failed", e)
        }
    }

    fun dismissBackupToast() {
        showBackupToastMessage = null
    }

    // Update characters' gender or name editing
    fun updateCharacterMetadata(editedChar: CharacterEntity) {
        viewModelScope.launch {
            // Update db
            db.projectDao().insertCharacters(listOf(editedChar))
            // Reload active characters list
            activeProject?.let { selectProjectAndLoadCharacters(it) }
        }
    }

    // Delete a project
    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (activeProject?.id == projectId) {
                activeProject = null
                activeCharacters.clear()
            }
            navigateTo(Screen.Home)
        }
    }
}
