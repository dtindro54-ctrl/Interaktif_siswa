package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CurriculumCatalog
import com.example.model.LiveParticipant
import com.example.model.LiveRoom
import com.example.model.LiveRoomStatus
import com.example.model.UiState
import com.example.ui.components.CharacterAvatar
import com.example.ui.theme.CeruleanSecondary
import com.example.ui.theme.EmeraldLeaf
import com.example.ui.theme.SunshineGold
import com.example.ui.theme.TangerinePrimary

@Composable
fun LiveArenaScreen(
    currentUserId: String,
    roomsState: UiState<List<LiveRoom>>,
    activeRoom: LiveRoom?,
    participants: List<LiveParticipant>,
    offlineMode: Boolean,
    onCreateRoom: (moduleId: String) -> Unit,
    onJoinRoom: (roomCode: String) -> Unit,
    onLeaveRoom: () -> Unit,
    onAdvanceRoom: (LiveRoomStatus, Int) -> Unit,
    onSubmitAnswer: (Boolean) -> Unit
) {
    if (activeRoom != null) {
        ActiveLiveRoomView(
            room = activeRoom,
            participants = participants,
            isHost = activeRoom.hostId == currentUserId,
            onLeave = onLeaveRoom,
            onAdvance = onAdvanceRoom,
            onSubmitAnswer = onSubmitAnswer
        )
        return
    }

    var joinCodeInput by remember { mutableStateOf("") }
    var selectedModuleId by remember { mutableStateOf(CurriculumCatalog.modules.first().id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner Artwork
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_live_arena_1795917760820),
                        contentDescription = "Arena Live Game Interaktif",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SunshineGold
                        ) {
                            Text(
                                text = "LIVE GAME INTERAKTIF",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF3E2900),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Kuis Seru Real-Time Bersama Teman & Kelas!",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (offlineMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mode Offline sedang aktif. Matikan Mode Offline untuk bermain Live Game real-time bersama teman atau kelas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Join Room by Code
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Gabung Ruang dengan Kode", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = { joinCodeInput = it.uppercase().take(10) },
                            placeholder = { Text("Contoh: BP4829") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_join_code_input")
                        )
                        Button(
                            onClick = { onJoinRoom(joinCodeInput) },
                            enabled = joinCodeInput.length >= 4 && !offlineMode,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("live_join_button")
                        ) {
                            Text("Gabung")
                        }
                    }
                }
            }
        }

        // Create New Live Room (for Teacher / Parent / Kids)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Buat Ruang Kuis Live Baru", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Cocok untuk guru di kelas atau lomba seru bersama keluarga di rumah!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumCatalog.modules, key = { it.id }) { mod ->
                            FilterChip(
                                selected = selectedModuleId == mod.id,
                                onClick = { selectedModuleId = mod.id },
                                label = { Text(mod.title) }
                            )
                        }
                    }
                    Button(
                        onClick = { onCreateRoom(selectedModuleId) },
                        enabled = !offlineMode,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CeruleanSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("live_create_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buat & Buka Ruang Live", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Active Public Live Rooms List
        item {
            Text("Ruang Live Aktif", style = MaterialTheme.typography.titleLarge)
        }

        when (roomsState) {
            is UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
            is UiState.Error -> item {
                Text(
                    text = roomsState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is UiState.Success -> {
                val activeRooms = roomsState.data.filter { it.status != LiveRoomStatus.FINISHED.name }
                if (activeRooms.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = CeruleanSecondary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Belum ada ruang Live yang aktif", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Buat ruang Live baru di atas dan ajak teman atau siswa bergabung!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(activeRooms, key = { it.id }) { room ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !offlineMode) { onJoinRoom(room.roomCode) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = TangerinePrimary.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = room.roomCode,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TangerinePrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (room.status == LiveRoomStatus.ACTIVE.name) "Sedang Berjalan" else "Menunggu Pemain",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldLeaf
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(room.moduleTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Host: ${room.hostName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onJoinRoom(room.roomCode) },
                                    enabled = !offlineMode,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Masuk")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveLiveRoomView(
    room: LiveRoom,
    participants: List<LiveParticipant>,
    isHost: Boolean,
    onLeave: () -> Unit,
    onAdvance: (LiveRoomStatus, Int) -> Unit,
    onSubmitAnswer: (Boolean) -> Unit
) {
    BackHandler { onLeave() }

    val module = remember(room.moduleId) { CurriculumCatalog.findModule(room.moduleId) }
    val status = LiveRoomStatus.fromRaw(room.status)
    val questionIdx = room.currentQuestionIndex.coerceIn(0, module.questions.lastIndex)
    val currentQuestion = module.questions[questionIdx]
    var answeredQuestionIndex by remember(room.roomCode) { mutableStateOf(-1) }
    var lastAnswerCorrect by remember(room.roomCode, questionIdx) { mutableStateOf<Boolean?>(null) }
    val hasAnsweredThis = answeredQuestionIndex == questionIdx

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onLeave) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Keluar ruang Live")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Kode Ruang: ${room.roomCode}", style = MaterialTheme.typography.titleLarge, color = TangerinePrimary)
                    Text("${room.moduleTitle} • Host ${room.hostName}", style = MaterialTheme.typography.bodySmall)
                }
                Surface(shape = RoundedCornerShape(50), color = EmeraldLeaf.copy(alpha = 0.16f)) {
                    Text(
                        text = "${participants.size} Pemain",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldLeaf,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Host Controls Bar
        if (isHost && status != LiveRoomStatus.FINISHED) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (status == LiveRoomStatus.WAITING) {
                            Button(
                                onClick = { onAdvance(LiveRoomStatus.ACTIVE, 0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("live_host_start_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mulai Kuis Live!")
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (questionIdx < module.questions.lastIndex) {
                                        onAdvance(LiveRoomStatus.ACTIVE, questionIdx + 1)
                                    } else {
                                        onAdvance(LiveRoomStatus.FINISHED, questionIdx)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("live_host_next_btn")
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (questionIdx < module.questions.lastIndex) "Soal Berikutnya" else "Selesaikan Sesi")
                            }
                            OutlinedButton(
                                onClick = { onAdvance(LiveRoomStatus.FINISHED, questionIdx) }
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }

        // Live Game Stage
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (status) {
                        LiveRoomStatus.WAITING -> {
                            Text("Menunggu Host Memulai Kuis...", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Bagikan kode ${room.roomCode} kepada teman atau siswa di kelas agar mereka bisa ikut bertanding bersama secara real-time!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiveRoomStatus.ACTIVE -> {
                            Text(
                                text = "Soal Live #${questionIdx + 1} dari ${module.questions.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CeruleanSecondary
                            )
                            Text(currentQuestion.prompt, style = MaterialTheme.typography.titleMedium)
                            currentQuestion.options.forEachIndexed { idx, opt ->
                                Button(
                                    onClick = {
                                        val isRight = idx == currentQuestion.correctIndex
                                        answeredQuestionIndex = questionIdx
                                        lastAnswerCorrect = isRight
                                        onSubmitAnswer(isRight)
                                    },
                                    enabled = !hasAnsweredThis,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasAnsweredThis && idx == currentQuestion.correctIndex) EmeraldLeaf
                                        else MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(opt, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (hasAnsweredThis) {
                                val feedbackTitle = if (lastAnswerCorrect == true) {
                                    "Benar! +100 Poin Live!"
                                } else {
                                    "Hampir tepat! +10 Poin Semangat!"
                                }
                                Text(
                                    text = "$feedbackTitle ${currentQuestion.funFact}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lastAnswerCorrect == true) EmeraldLeaf else TangerinePrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        LiveRoomStatus.FINISHED -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SunshineGold, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sesi Kuis Live Selesai!", style = MaterialTheme.typography.headlineSmall)
                            }
                            Text(
                                "Selamat kepada seluruh peserta yang bermain hari ini! Lihat peringkat akhir di bawah.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Real-Time Scoreboard
        item {
            Text("Papan Skor Real-Time", style = MaterialTheme.typography.titleLarge)
        }
        itemsIndexed(participants, key = { _, p -> p.id }) { idx, p ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${idx + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (idx == 0) SunshineGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(36.dp)
                    )
                    CharacterAvatar(
                        speciesRaw = p.avatarSpecies,
                        colorRaw = p.avatarColor,
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.nickname, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${p.answeredCount} soal terjawab",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${p.score} pts",
                        style = MaterialTheme.typography.titleMedium,
                        color = TangerinePrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
