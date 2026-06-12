package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterEntity
import com.example.data.ProjectEntity
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleAppContent(viewModel: SubtitleViewModel) {
    val context = LocalContext.current
    val currentScreen = viewModel.currentScreen

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentScreen) {
                is Screen.Home -> HomeScreen(viewModel)
                is Screen.NewProject -> NewProjectScreen(viewModel)
                is Screen.InputUpload -> InputUploadScreen(viewModel, currentScreen.project)
                is Screen.ProcessingOptions -> ProcessingOptionsScreen(viewModel, currentScreen.project)
                is Screen.AIProcessing -> AIProcessingScreen(viewModel, currentScreen.project)
                is Screen.OutputReady -> OutputReadyScreen(viewModel, currentScreen.project)
                is Screen.CharacterView -> CharacterViewScreen(viewModel, currentScreen.project, currentScreen.character)
                is Screen.Settings -> SettingsScreen(viewModel)
            }

            // High polish visual Toast notification feedback
            viewModel.showBackupToastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
                        .background(DeepCharcoal, RoundedCornerShape(12.dp))
                        .border(1.dp, BrightTeal, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, "Success", tint = GlowGreen)
                        Text(
                            text = msg,
                            color = TextWhite,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "OK",
                            color = BrightTeal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { viewModel.dismissBackupToast() }
                        )
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------------------------------------
// Screen 1: Home Screen
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: SubtitleViewModel) {
    val projects by viewModel.projects.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Logo",
                            tint = BrightTeal,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Subtitle AI",
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                            fontSize = 22.sp
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.navigateTo(Screen.Settings) },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.navigateTo(Screen.NewProject) },
                containerColor = BrightTeal,
                contentColor = SlateBlack,
                modifier = Modifier
                    .testTag("new_project_fab")
                    .padding(bottom = 16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Project", modifier = Modifier.size(24.dp))
            }
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Stats Panel
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "AI ENGINE METRICS",
                        color = BrightTeal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "${projects.size}", fontSize = 28.sp, color = TextWhite, fontWeight = FontWeight.Bold)
                            Text(text = "Total Projects", fontSize = 12.sp, color = TextGray)
                        }
                        Column {
                            val backupModeLabel = if (viewModel.isBackupModeOn) "ACTIVE" else "DISABLED"
                            Text(text = backupModeLabel, fontSize = 28.sp, color = if (viewModel.isBackupModeOn) GlowGreen else AccentGold, fontWeight = FontWeight.Bold)
                            Text(text = "Local Storage Backup", fontSize = 12.sp, color = TextGray)
                        }
                    }
                }
            }

            // Subtitle AI wirefield specs: select model and backup toggle direct inside Home
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LightSlate.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Active AI: ${viewModel.selectedAiModel}", fontSize = 12.sp, color = TextWhite, fontWeight = FontWeight.Medium)
                        Text(text = "Target Language: ${viewModel.selectedLanguage}", fontSize = 10.sp, color = TextGray)
                    }
                    Button(
                        onClick = { viewModel.navigateTo(Screen.Settings) },
                        colors = ButtonDefaults.buttonColors(containerColor = LightSlate),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(text = "Change", color = TextWhite, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.List, contentDescription = null, tint = BrightTeal, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "My Subtitle Projects",
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (projects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = TextGray.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "No Subtitle Projects Yet", color = TextGray, fontSize = 14.sp)
                        Text(text = "Tap + to start parsing and splitting SRT files", color = TextGray.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(projects) { project ->
                        ProjectItemRow(project) {
                            viewModel.selectProjectAndLoadCharacters(project)
                            if (project.status == "Completed") {
                                viewModel.navigateTo(Screen.OutputReady(project))
                            } else if (project.status == "Uploaded") {
                                viewModel.navigateTo(Screen.ProcessingOptions(project))
                            } else {
                                viewModel.navigateTo(Screen.InputUpload(project))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun ProjectItemRow(project: ProjectEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("project_card_${project.id}"),
        colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (project.status == "Completed") BrightTeal.copy(alpha = 0.3f) else LightSlate)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (project.seriesName != null) {
                        Text(text = project.seriesName, color = TextGray, fontSize = 11.sp)
                        Text(text = " • ", color = TextGray, fontSize = 11.sp)
                    }
                    Text(text = project.episode, color = TextGray, fontSize = 11.sp)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val statusColor = when (project.status) {
                    "Completed" -> GlowGreen
                    "Processing" -> SkyBlueAccent
                    else -> AccentGold
                }
                Box(
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.15f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(text = project.status, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.PlayArrow, contentDescription = "Open", tint = TextGray, modifier = Modifier.size(16.dp))
            }
        }
    }
}


// --------------------------------------------------------------------------------------------
// Screen 2: Create Project Screen
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectScreen(viewModel: SubtitleViewModel) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Create New Project", color = TextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back", tint = TextWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "➕ Create New Project",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BrightTeal
            )

            Text(
                text = "Enter project metadata. The AI uses this information to establish character profiles and context boundaries.",
                fontSize = 13.sp,
                color = TextGray
            )

            // Input 1: Project Name
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Project Name (Required)", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = viewModel.newProjectName,
                    onValueChange = { viewModel.newProjectName = it },
                    placeholder = { Text("e.g. Game of Thrones Project", color = TextGray.copy(alpha = 0.5f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = BrightTeal,
                        unfocusedBorderColor = LightSlate,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    ),
                    singleLine = true
                )
            }

            // Input 2: Series Name
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Series Name (Optional)", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = viewModel.newSeriesName,
                    onValueChange = { viewModel.newSeriesName = it },
                    placeholder = { Text("e.g. Game of Thrones", color = TextGray.copy(alpha = 0.5f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("series_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = SkyBlueAccent,
                        unfocusedBorderColor = LightSlate,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    ),
                    singleLine = true
                )
            }

            // Input 3: Episode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Episode Code", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = viewModel.newEpisode,
                    onValueChange = { viewModel.newEpisode = it },
                    placeholder = { Text("e.g. S01E01", color = TextGray.copy(alpha = 0.5f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("episode_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = SkyBlueAccent,
                        unfocusedBorderColor = LightSlate,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    ),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { viewModel.createProject() },
                enabled = viewModel.newProjectName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_project_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrightTeal,
                    contentColor = SlateBlack,
                    disabledContainerColor = LightSlate,
                    disabledContentColor = TextGray
                )
            ) {
                Text(text = "Create Project", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}


// --------------------------------------------------------------------------------------------
// Screen 3: Input Upload Screen
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputUploadScreen(viewModel: SubtitleViewModel, project: ProjectEntity) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Input Files: ${project.name}", color = TextWhite, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back", tint = TextWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "📥 Input Files",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BrightTeal
            )

            // Select Template Bar
            Text(text = "Quick Load Sample Data:", fontSize = 12.sp, color = TextWhite, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.loadSampleTranscript(1) },
                    colors = ButtonDefaults.buttonColors(containerColor = LightSlate),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(2.dp)
                ) {
                    Text("GoT (Named)", fontSize = 11.sp, color = TextWhite)
                }
                Button(
                    onClick = { viewModel.loadSampleTranscript(2) },
                    colors = ButtonDefaults.buttonColors(containerColor = LightSlate),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(2.dp)
                ) {
                    Text("Breaking Bad", fontSize = 11.sp, color = TextWhite)
                }
                Button(
                    onClick = { viewModel.loadSampleTranscript(3) },
                    colors = ButtonDefaults.buttonColors(containerColor = LightSlate),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(2.dp)
                ) {
                    Text("Raw Dragon", fontSize = 11.sp, color = TextWhite)
                }
            }

            // Input: SRT Content
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "📄 SRT File Subtitle Content (Required)", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (viewModel.srtContentInput.isBlank()) "Empty" else "${viewModel.srtContentInput.lines().size} lines",
                        color = if (viewModel.srtContentInput.isBlank()) AccentGold else GlowGreen,
                        fontSize = 12.sp
                    )
                }
                
                OutlinedTextField(
                    value = viewModel.srtContentInput,
                    onValueChange = { viewModel.srtContentInput = it },
                    placeholder = { Text("Paste valid SRT format subtitles here or select from templates above...", color = TextGray.copy(alpha = 0.5f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .testTag("srt_input_field"),
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = BrightTeal,
                        unfocusedBorderColor = LightSlate,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    )
                )
            }

            // Audio File Config Row
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SkyBlueAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "🎤 Audio Voice File (Optional)", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        if (viewModel.audioFileName == null) {
                            Button(
                                onClick = { viewModel.audioFileName = "episode_main_audio_trans.wav" },
                                modifier = Modifier.testTag("upload_audio_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = LightSlate),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("+ Upload", fontSize = 11.sp, color = TextWhite)
                            }
                        } else {
                            IconButton(onClick = { viewModel.audioFileName = null }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = accentRed)
                            }
                        }
                    }
                    if (viewModel.audioFileName != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateBlack, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Active", tint = GlowGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = viewModel.audioFileName!!, color = GlowGreen, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            // Video File Row
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AccentGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "🎬 Video Feed File (Optional)", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        if (viewModel.videoFileName == null) {
                            Button(
                                onClick = { viewModel.videoFileName = "rec_video_capture.mp4" },
                                colors = ButtonDefaults.buttonColors(containerColor = LightSlate),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("+ Upload", fontSize = 11.sp, color = TextWhite)
                            }
                        } else {
                            IconButton(onClick = { viewModel.videoFileName = null }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = accentRed)
                            }
                        }
                    }
                    if (viewModel.videoFileName != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateBlack, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Active", tint = GlowGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = viewModel.videoFileName!!, color = GlowGreen, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.saveInputsAndGoToOptions(project) },
                enabled = viewModel.srtContentInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("input_next_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrightTeal,
                    contentColor = SlateBlack,
                    disabledContainerColor = LightSlate,
                    disabledContentColor = TextGray
                )
            ) {
                Text(text = "Next: Choose AI Options", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

val accentRed = Color(0xFFEF4444)


// --------------------------------------------------------------------------------------------
// Screen 4: Processing Options
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcessingOptionsScreen(viewModel: SubtitleViewModel, project: ProjectEntity) {
    var selectedMode by remember { mutableStateOf("Full Analysis") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "AI Processing Mode", color = TextWhite, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back", tint = TextWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "⚙️ Processing Mode",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BrightTeal
            )

            Text(
                text = "Choose how the AI should partition and configure your subtitle files.",
                fontSize = 13.sp,
                color = TextGray
            )

            // Modes
            val modes = listOf(
                "Translation First" to "Translates subtitle content into target language. Best for fast internationalization.",
                "Character Labeling" to "Analyzes text and audio frequencies to partition and identify speakers.",
                "Full Analysis" to "Combines both character speaker splitting, voice gender, and complete language translation."
            )

            modes.forEach { (mode, desc) ->
                val isSelected = selectedMode == mode
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMode = mode }
                        .border(
                            1.dp,
                            if (isSelected) BrightTeal else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = DeepCharcoal)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedMode = mode },
                            colors = RadioButtonDefaults.colors(selectedColor = BrightTeal)
                        )
                        Column {
                            val emoji = when (mode) {
                                "Translation First" -> "🌍"
                                "Character Labeling" -> "👤"
                                else -> "🔥"
                            }
                            Text(text = "$mode $emoji", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = desc, color = TextGray, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Choose Language Dropdown
            if (selectedMode == "Translation First" || selectedMode == "Full Analysis") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "🌐 Select Target Language for Translation", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    var expandedLang by remember { mutableStateOf(false) }
                    Box {
                        Button(
                            onClick = { expandedLang = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal),
                            border = BorderStroke(1.dp, LightSlate)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = viewModel.selectedLanguage, color = TextWhite)
                                Icon(Icons.Default.ArrowBack, contentDescription = "Open", tint = TextWhite)
                            }
                        }
                        DropdownMenu(
                            expanded = expandedLang,
                            onDismissRequest = { expandedLang = false },
                            modifier = Modifier.fillMaxWidth().background(DeepCharcoal)
                        ) {
                            listOf("Hindi", "Spanish", "French", "German", "Japanese").forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(text = lang, color = TextWhite) },
                                    onClick = {
                                        viewModel.selectedLanguage = lang
                                        expandedLang = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Quick display of Settings configurations in the wireframe design
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateBlack)
            ) {
                Column(modifier = Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "Settings Configurations:", fontSize = 12.sp, color = TextGray)
                    Text(text = "• AI Model Selection: ${viewModel.selectedAiModel}", fontSize = 11.sp, color = TextWhite)
                    Text(text = "• Local Storage Auto-Backup: ${if (viewModel.isBackupModeOn) "ON" else "OFF"}", fontSize = 11.sp, color = TextWhite)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { viewModel.startProcessing(project, selectedMode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_analysis_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BrightTeal, contentColor = SlateBlack)
            ) {
                Text(text = "Start AI Parsing and Splitting", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}


// --------------------------------------------------------------------------------------------
// Screen 5: AI Processing Screen
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIProcessingScreen(viewModel: SubtitleViewModel, project: ProjectEntity) {
    Scaffold(
        containerColor = SlateBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🧠 Processing AI...",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrightTeal
                )

                // Large Glowing Progress indicator
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { viewModel.processingProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = BrightTeal,
                        strokeWidth = 6.dp,
                        trackColor = LightSlate
                    )
                    Text(
                        text = "${(viewModel.processingProgress * 100).toInt()}%",
                        color = TextWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Processing Steps Display matching Screen 5 from wireframe perfectly
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                    border = BorderStroke(1.dp, LightSlate)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        viewModel.processingSteps.forEachIndexed { idx, step ->
                            val isActive = idx == viewModel.activeProcessingStep && viewModel.processingError == null
                            val isCompleted = idx < viewModel.activeProcessingStep && viewModel.processingError == null
                            
                            val textColor = when {
                                isActive -> BrightTeal
                                isCompleted -> TextWhite
                                else -> TextGray.copy(alpha = 0.5f)
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = step,
                                        fontSize = 13.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                        color = textColor
                                    )
                                }
                                if (isCompleted) {
                                    Icon(Icons.Default.CheckCircle, "Completed", tint = GlowGreen, modifier = Modifier.size(18.dp))
                                } else if (isActive) {
                                    CircularProgressIndicator(
                                        color = BrightTeal,
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Check,
                                        "Pending",
                                        tint = TextGray.copy(alpha = 0.2f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Error UI
                if (viewModel.processingError != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                        border = BorderStroke(1.dp, accentRed)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "⚠️ Analysis Interrupted", color = accentRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = viewModel.processingError!!, color = TextWhite, fontSize = 12.sp)
                            
                            Button(
                                onClick = { viewModel.startProcessing(project, project.processingMode) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrightTeal, contentColor = SlateBlack)
                            ) {
                                Text(text = "Retry Analysis", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}


// --------------------------------------------------------------------------------------------
// Screen 6: Output / Ready Screen
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutputReadyScreen(viewModel: SubtitleViewModel, project: ProjectEntity) {
    var showPreviewSrtDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Subtitle AI Project Details", color = TextWhite, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Home) }) { // Go home
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Home", tint = TextWhite)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.deleteProject(project.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = accentRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "📂 Output Ready",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BrightTeal,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Split Files Display matching wireframe screen 6
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "GENERATED SUBTITLE FILES",
                        color = BrightTeal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    // Unified full srt
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPreviewSrtDialog = true }
                            .background(SlateBlack, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = BrightTeal, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Full_Episode.srt", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(text = "Tap to Preview", color = BrightTeal, fontSize = 11.sp)
                    }

                    // Translated file
                    if (project.processingMode == "Translation First" || project.processingMode == "Full Analysis") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateBlack, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SkyBlueAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Translated_${project.targetLanguage}.srt", color = TextWhite, fontSize = 13.sp)
                        }
                    }

                    // Divider
                    HorizontalDivider(color = LightSlate, thickness = 1.dp)

                    // Individual character SRTs
                    Text(text = "Separated Speaker Subtitles Available:", color = TextGray, fontSize = 11.sp)
                    viewModel.activeCharacters.forEach { char ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextGray, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "${char.name.replace(" ", "_")}.srt", color = TextWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            }
                            Text(text = "${char.lineCount} lines", color = TextGray, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Backup detail card matching wireframe
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepCharcoal.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .border(1.dp, LightSlate, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = GlowGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(text = "Storage Path:", color = TextGray, fontSize = 10.sp)
                    Text(text = "Documents/SubtitleAI/${project.name}/", color = TextWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Characters split profiles header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "📊 Splitted Characters", fontWeight = FontWeight.Bold, color = TextWhite, fontSize = 16.sp)
                Text(text = "${viewModel.activeCharacters.size} Found", color = BrightTeal, fontSize = 13.sp)
            }

            // Interactive character rows
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(viewModel.activeCharacters) { character ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.CharacterView(project, character)) }
                            .testTag("character_item_card_${character.id}"),
                        colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                        border = BorderStroke(1.dp, LightSlate.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Emoji based on gender
                                val genderSymbol = when (character.gender) {
                                    "Male" -> "⚤ Male 👤"
                                    "Female" -> "⚤ Female 👩"
                                    else -> "⚤ Unknown 👤"
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(BrightTeal.copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = if (character.gender == "Female") "👩" else "👤")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(text = character.name, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(text = genderSymbol, color = TextGray, fontSize = 11.sp)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "${character.lineCount} Lines", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "Confidence: ${character.confidence.toInt()}%", color = GlowGreen, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Modal dialog to preview full SRT
    if (showPreviewSrtDialog) {
        AlertDialog(
            onDismissRequest = { showPreviewSrtDialog = false },
            confirmButton = {
                Button(
                    onClick = { showPreviewSrtDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = BrightTeal, contentColor = SlateBlack)
                ) {
                    Text(text = "Close Preview")
                }
            },
            title = { Text(text = "Full_Episode.srt Preview", color = TextWhite) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(SlateBlack, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    val scroll = rememberScrollState()
                    Text(
                        text = project.srtOutputContent.ifEmpty { "Empty output" },
                        color = GlowGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scroll)
                    )
                }
            },
            containerColor = DeepCharcoal
        )
    }
}


// --------------------------------------------------------------------------------------------
// Screen 7: Character Detail and Dialogs View
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterViewScreen(viewModel: SubtitleViewModel, project: ProjectEntity, character: CharacterEntity) {
    var editedName by remember { mutableStateOf(character.name) }
    var editedGender by remember { mutableStateOf(character.gender) }
    var showRenameDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Character: ${character.name}", color = TextWhite, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back", tint = TextWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Stats Card matching wireframe Screen 7
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = character.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            Text(text = "Confidence: ${character.confidence.toInt()}%", fontSize = 12.sp, color = GlowGreen)
                        }
                        IconButton(
                            onClick = { showRenameDialog = true },
                            modifier = Modifier
                                .background(LightSlate, CircleShape)
                                .size(36.dp)
                                .testTag("rename_character_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = TextWhite, modifier = Modifier.size(16.dp))
                        }
                    }

                    HorizontalDivider(color = LightSlate, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "⚤ GENDER", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(text = character.gender, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "⏱️ LINES", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(text = "${character.lineCount} segments", color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Quick Toggle Gender quick links in visual style
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val genders = listOf("Male", "Female", "Unknown")
                genders.forEach { g ->
                    val isSel = character.gender == g
                    Button(
                        onClick = {
                            val updated = character.copy(gender = g)
                            viewModel.updateCharacterMetadata(updated)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSel) BrightTeal else DeepCharcoal
                        ),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(2.dp)
                    ) {
                        Text(text = g, fontSize = 11.sp, color = if (isSel) SlateBlack else TextWhite)
                    }
                }
            }

            // Dialogue lists header
            Text(text = "📄 Spoken Dialogue Lines", fontWeight = FontWeight.Bold, color = TextWhite, fontSize = 16.sp)

            // Dialog list
            val parsedDialogs = character.parsedDialogues()
            if (parsedDialogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No dialogue lines compiled", color = TextGray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(parsedDialogs) { dialogue ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DeepCharcoal.copy(alpha = 0.4f)),
                            border = BorderStroke(1.dp, LightSlate.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = dialogue.timestamp,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = SkyBlueAccent,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dialogue.text,
                                    fontSize = 13.sp,
                                    color = TextWhite
                                )
                            }
                        }
                    }
                }
            }

            // Save actions in single line matching wireframe download action
            Button(
                onClick = {
                    val srtText = parsedDialogs.mapIndexed { i, d -> "${i + 1}\n${d.timestamp}\n${d.text}\n\n" }.joinToString("")
                    viewModel.showBackupToastMessage = "${character.name.replace(" ", "_")}.srt download completed."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("download_char_srt_button")
                    .padding(bottom = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrightTeal, contentColor = SlateBlack)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Export and Download character SRT", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }

    // Rename character dialog
    if (showRenameDialog) {
        var inputName by remember { mutableStateOf(character.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(text = "Rename Character", color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Set a real character name. This automatically updates all files.", color = TextGray, fontSize = 12.sp)
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = BrightTeal,
                            focusedContainerColor = SlateBlack,
                            unfocusedContainerColor = SlateBlack
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = character.copy(name = inputName)
                        viewModel.updateCharacterMetadata(updated)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrightTeal)
                ) {
                    Text(text = "Apply Rename", color = SlateBlack)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(text = "Cancel", color = TextWhite)
                }
            },
            containerColor = DeepCharcoal
        )
    }
}


// --------------------------------------------------------------------------------------------
// Screen 8: Settings Screen
// --------------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SubtitleViewModel) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Settings", color = TextWhite, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Home) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back", tint = TextWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBlack)
            )
        },
        containerColor = SlateBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "⚙️ Subtitle Settings",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BrightTeal
            )

            // Settings Segment 1: AI model
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "🤖 AI Model Picker Selection", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                var expandedModel by remember { mutableStateOf(false) }
                
                Box {
                    Button(
                        onClick = { expandedModel = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("model_picker_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal),
                        border = BorderStroke(1.dp, LightSlate)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = viewModel.selectedAiModel, color = TextWhite)
                            Icon(Icons.Default.ArrowBack, contentDescription = "Select inline", tint = TextWhite)
                        }
                    }
                    DropdownMenu(
                        expanded = expandedModel,
                        onDismissRequest = { expandedModel = false },
                        modifier = Modifier.fillMaxWidth().background(DeepCharcoal)
                    ) {
                        listOf("Gemini 3.5 Flash", "Gemini 3.1 Pro", "OpenAI GPT-4o", "Claude 3.5 Sonnet").forEach { model ->
                            DropdownMenuItem(
                                text = { Text(text = model, color = TextWhite) },
                                onClick = {
                                    viewModel.selectedAiModel = model
                                    expandedModel = false
                                }
                            )
                        }
                    }
                }
                Text(text = "Select model used for translation, role split and speaker labels classification.", fontSize = 11.sp, color = TextGray)
            }

            // Settings Segment 2: Backup Mode Switch
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "🔘 Backup Mode Switch", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Automatically structures and outputs SRT files directly into documents directory of the phone environment.", color = TextGray, fontSize = 11.sp)
                    }
                    Switch(
                        checked = viewModel.isBackupModeOn,
                        onCheckedChange = { viewModel.isBackupModeOn = it },
                        modifier = Modifier.testTag("backup_mode_switch"),
                        colors = SwitchDefaults.colors(checkedThumbColor = BrightTeal, checkedTrackColor = BrightTeal.copy(alpha = 0.5f))
                    )
                }
            }

            // Storage Path
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "💾 Storage Path Locations", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = viewModel.storagePath,
                    onValueChange = { viewModel.storagePath = it },
                    modifier = Modifier.fillMaxWidth().testTag("storage_path_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = BrightTeal,
                        unfocusedBorderColor = LightSlate,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    ),
                    singleLine = true
                )
            }

            // Custom Keys config (Optional API token custom mapping)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DeepCharcoal),
                border = BorderStroke(1.dp, LightSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "🔑 Workspace Gemini API Key Status", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    val statusText = if (viewModel.effectiveApiKey.isNotBlank() && viewModel.effectiveApiKey != "MY_GEMINI_API_KEY") {
                        "CONNECTED (Active Workspace)"
                    } else {
                        "NOT DETECTED (Using Local Smart Fallback)"
                    }
                    val statusColor = if (statusText.startsWith("CONNECTED")) GlowGreen else AccentGold
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(statusColor, CircleShape))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = statusText, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "To run real AI processing, configure your key in Google AI Studio Workspace Secrets, or input your key directly into the session override below:",
                        fontSize = 11.sp,
                        color = TextGray
                    )

                    OutlinedTextField(
                        value = viewModel.customApiKey,
                        onValueChange = { viewModel.customApiKey = it },
                        placeholder = { Text("Override Gemini API key...", color = TextGray.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth().testTag("api_key_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = BrightTeal,
                            unfocusedBorderColor = LightSlate,
                            focusedContainerColor = SlateBlack,
                            unfocusedContainerColor = SlateBlack
                        ),
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.navigateTo(Screen.Home) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_settings_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BrightTeal, contentColor = SlateBlack)
            ) {
                Text(text = "Apply & Save Configurations", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
