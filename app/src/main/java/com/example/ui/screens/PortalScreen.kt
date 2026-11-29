package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CharacterCustomizationConfig
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.ClassProgress
import com.example.model.Classroom
import com.example.model.CurriculumCatalog
import com.example.model.LearnerProfile
import com.example.model.PRAISE_STICKER_PRESETS
import com.example.model.ProfileRole
import com.example.model.QuizAttempt
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.notifications.DailyReminderScheduler
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.ModuleChartBar
import com.example.ui.components.MonthlyProgressChart
import com.example.ui.theme.BerryRose
import com.example.ui.theme.CeruleanSecondary
import com.example.ui.theme.EmeraldLeaf
import com.example.ui.theme.SunshineGold
import com.example.ui.theme.TangerinePrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PortalScreen(
    currentUserId: String,
    userAccount: UserAccount?,
    activeLearner: LearnerProfile?,
    characterCustomization: CharacterCustomizationConfig? = null,
    allLearners: List<LearnerProfile>,
    attempts: List<QuizAttempt>,
    classroomsState: UiState<List<Classroom>>,
    selectedTeacherClassCode: String?,
    teacherClassProgress: UiState<List<ClassProgress>>,
    offlineMode: Boolean,
    initialTab: Int = 0,
    onSelectLearner: (String) -> Unit,
    onAddFamilyMember: (String, String, ProfileRole, AvatarSpecies, AvatarColorOption) -> Unit,
    onSaveAvatar: (AvatarSpecies, AvatarColorOption, AvatarAccessory, AvatarFrame) -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    onUpdateWeeklyGoal: (Int) -> Unit,
    onSendPraiseSticker: (String) -> Unit,
    onCreateClassroom: (className: String, schoolName: String, code: String) -> Unit,
    onSelectTeacherClass: (String) -> Unit,
    onJoinClassroom: (String) -> Unit,
    onLaunchClassLiveQuiz: (moduleId: String) -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0 = Karakter, 1 = Orang Tua, 2 = Sekolah/Guru
    var showAddMemberDialog by remember { mutableStateOf(false) }

    val learner = activeLearner ?: LearnerProfile()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val labels = listOf("Karakter", "Orang Tua", "Sekolah")
                labels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size),
                        modifier = Modifier.testTag("portal_tab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // TAB 0: CHARACTER CUSTOMIZATION + MULTI-USER FAMILY + OFFLINE SYNC
                item {
                    AvatarCustomizationCard(
                        learner = learner,
                        characterCustomization = characterCustomization,
                        onSaveAvatar = onSaveAvatar
                    )
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Profil Multi-User Keluarga", style = MaterialTheme.typography.titleMedium)
                                TextButton(
                                    onClick = { showAddMemberDialog = true },
                                    modifier = Modifier.testTag("add_family_member_btn")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tambah")
                                }
                            }
                            allLearners.forEach { member ->
                                val isSelected = member.id == learner.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectLearner(member.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CharacterAvatar(
                                            speciesRaw = member.avatarSpecies,
                                            colorRaw = member.avatarColor,
                                            accessoryRaw = member.avatarAccessory,
                                            frameRaw = member.avatarFrame,
                                            size = 44.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(member.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${ProfileRole.fromRaw(member.role).labelId} • ${member.gradeLevel} • ${member.points} XP",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Aktif", tint = TangerinePrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cloud Sync, Offline Mode & Account Sign-Out
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Mode Offline & Sinkronisasi Cloud", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Aktifkan Mode Offline", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Simpan kuis secara lokal di perangkat, lalu sinkronkan saat online.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = offlineMode,
                                    onCheckedChange = onToggleOfflineMode
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSyncNow,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sinkronkan")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BerryRose),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Keluar")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // TAB 1: PARENT MONTHLY REPORT + DAILY REMINDERS + PRAISE STICKERS
                item {
                    ParentMonthlyReportSection(
                        learner = learner,
                        attempts = attempts.filter { it.learnerId == learner.id },
                        weeklyGoalStars = userAccount?.weeklyGoalStars ?: 300,
                        onUpdateWeeklyGoal = onUpdateWeeklyGoal,
                        onSendPraiseSticker = onSendPraiseSticker
                    )
                }

                item {
                    DailyReminderSettingsCard(
                        enabled = userAccount?.reminderEnabled ?: true,
                        hour = userAccount?.reminderHour ?: 16,
                        minute = userAccount?.reminderMinute ?: 30,
                        onSaveReminder = { enabled, h, m ->
                            onUpdateReminder(enabled, h, m)
                            if (enabled) {
                                DailyReminderScheduler.scheduleDailyReminder(context, h, m)
                            } else {
                                DailyReminderScheduler.cancelDailyReminder(context)
                            }
                        },
                        onTestNotification = {
                            DailyReminderScheduler.showReminderNotification(context)
                        }
                    )
                }
            }

            2 -> {
                // TAB 2: SCHOOL MODE & REAL-TIME TEACHER PROGRESS PORTAL
                item {
                    SchoolAndTeacherSection(
                        currentUserId = currentUserId,
                        learner = learner,
                        classroomsState = classroomsState,
                        selectedTeacherClassCode = selectedTeacherClassCode,
                        teacherClassProgress = teacherClassProgress,
                        offlineMode = offlineMode,
                        onCreateClassroom = onCreateClassroom,
                        onSelectTeacherClass = onSelectTeacherClass,
                        onJoinClassroom = onJoinClassroom,
                        onLaunchClassLiveQuiz = onLaunchClassLiveQuiz
                    )
                }
            }
        }
    }

    if (showAddMemberDialog) {
        AddFamilyMemberDialog(
            onDismiss = { showAddMemberDialog = false },
            onConfirm = { name, grade, role, species, color ->
                onAddFamilyMember(name, grade, role, species, color)
                showAddMemberDialog = false
            }
        )
    }
}

@Composable
private fun AvatarCustomizationCard(
    learner: LearnerProfile,
    characterCustomization: CharacterCustomizationConfig? = null,
    onSaveAvatar: (AvatarSpecies, AvatarColorOption, AvatarAccessory, AvatarFrame) -> Unit
) {
    val activeSpecies = characterCustomization?.species ?: learner.avatarSpecies
    val activeColor = characterCustomization?.color ?: learner.avatarColor
    val activeAccessory = characterCustomization?.accessory ?: learner.avatarAccessory
    val activeFrame = characterCustomization?.frame ?: learner.avatarFrame

    var species by remember(learner.id, activeSpecies) { mutableStateOf(AvatarSpecies.fromRaw(activeSpecies)) }
    var color by remember(learner.id, activeColor) { mutableStateOf(AvatarColorOption.fromRaw(activeColor)) }
    var accessory by remember(learner.id, activeAccessory) { mutableStateOf(AvatarAccessory.fromRaw(activeAccessory)) }
    var frame by remember(learner.id, activeFrame) { mutableStateOf(AvatarFrame.fromRaw(activeFrame)) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Studio Kustomisasi Karakter", style = MaterialTheme.typography.titleLarge)

            CharacterAvatar(
                speciesRaw = species.name,
                colorRaw = color.name,
                accessoryRaw = accessory.name,
                frameRaw = frame.name,
                size = 116.dp
            )

            // Species Selector
            Text("Pilih Maskot", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AvatarSpecies.entries) { item ->
                    FilterChip(
                        selected = species == item,
                        onClick = { species = item },
                        label = { Text(item.label) }
                    )
                }
            }

            // Color Selector
            Text("Warna Kostum", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AvatarColorOption.entries.forEach { option ->
                    val isSelected = color == option
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(option.hex))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White,
                                shape = CircleShape
                            )
                            .clickable { color = option },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = option.label, tint = Color.White)
                        }
                    }
                }
            }

            // Accessory Selector (with membership unlock hints!)
            Text("Aksesori Kepala", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AvatarAccessory.entries) { acc ->
                    val unlocked = learner.points >= acc.requiredTier.minPoints
                    FilterChip(
                        selected = accessory == acc,
                        onClick = { if (unlocked) accessory = acc },
                        enabled = unlocked,
                        label = {
                            Text(if (unlocked) acc.label else "${acc.label} (${acc.requiredTier.minPoints} XP)")
                        }
                    )
                }
            }

            // Frame Selector
            Text("Bingkai Latar", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AvatarFrame.entries) { fr ->
                    val unlocked = learner.points >= fr.requiredTier.minPoints
                    FilterChip(
                        selected = frame == fr,
                        onClick = { if (unlocked) frame = fr },
                        enabled = unlocked,
                        label = { Text(fr.label) }
                    )
                }
            }

            Button(
                onClick = { onSaveAvatar(species, color, accessory, frame) },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_avatar_button")
            ) {
                Text("Simpan Karakter", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ParentMonthlyReportSection(
    learner: LearnerProfile,
    attempts: List<QuizAttempt>,
    weeklyGoalStars: Int,
    onUpdateWeeklyGoal: (Int) -> Unit,
    onSendPraiseSticker: (String) -> Unit
) {
    val currentMonthKey = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val monthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date()) }
    val monthlyAttempts = attempts.filter { it.monthKey == currentMonthKey }
    val totalMinutes = (monthlyAttempts.sumOf { it.durationSeconds } / 60).coerceAtLeast(if (monthlyAttempts.isNotEmpty()) 1 else 0)
    val avgAccuracy = if (monthlyAttempts.isEmpty()) learner.accuracyPercent else {
        monthlyAttempts.map { it.accuracyPercent }.average().toInt()
    }

    val chartBars = CurriculumCatalog.modules.map { mod ->
        val modAttempts = monthlyAttempts.filter { it.moduleId == mod.id }
        val modAcc = if (modAttempts.isEmpty()) 0 else modAttempts.map { it.accuracyPercent }.average().toInt()
        ModuleChartBar(
            shortLabel = mod.title.split(" ").first(),
            accuracyPercent = modAcc,
            attemptsCount = modAttempts.size,
            colorHex = mod.accentColorHex
        )
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text("Laporan Bulanan Orang Tua", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Ringkasan perkembangan ${learner.name} • $monthLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReportMetricTile("Kuis Bulan Ini", "${monthlyAttempts.size}", TangerinePrimary, Modifier.weight(1f))
                ReportMetricTile("Rata-Rata", "$avgAccuracy%", EmeraldLeaf, Modifier.weight(1f))
                ReportMetricTile("Durasi", "${totalMinutes} mnt", CeruleanSecondary, Modifier.weight(1f))
            }

            Text("Penguasaan per Mata Pelajaran", style = MaterialTheme.typography.titleSmall)
            MonthlyProgressChart(bars = chartBars)

            // Weekly Star Goal Control
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Target Bintang Mingguan", style = MaterialTheme.typography.titleSmall)
                    Text("Saat ini: $weeklyGoalStars Bintang", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateWeeklyGoal((weeklyGoalStars - 100).coerceAtLeast(100)) }) {
                        Text("-100")
                    }
                    Button(onClick = { onUpdateWeeklyGoal((weeklyGoalStars + 100).coerceAtMost(2000)) }) {
                        Text("+100")
                    }
                }
            }

            // Send Praise Stickers (Parent-Child Engagement)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = BerryRose, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Stiker Pujian untuk ${learner.name}", style = MaterialTheme.typography.titleSmall)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PRAISE_STICKER_PRESETS) { sticker ->
                        FilterChip(
                            selected = learner.praiseStickers.contains(sticker),
                            onClick = { onSendPraiseSticker(sticker) },
                            label = { Text("★ $sticker") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DailyReminderSettingsCard(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onSaveReminder: (Boolean, Int, Int) -> Unit,
    onTestNotification: () -> Boolean
) {
    val context = LocalContext.current
    var localEnabled by remember(enabled) { mutableStateOf(enabled) }
    var localHour by remember(hour) { mutableIntStateOf(hour) }
    var localMinute by remember(minute) { mutableIntStateOf(minute) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = "Izin notifikasi aktif! Pengingat siap dikirim."
            onSaveReminder(true, localHour, localMinute)
        } else {
            permissionMessage = "Izin notifikasi ditolak. Aktifkan di Pengaturan perangkat untuk menerima pengingat harian."
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TangerinePrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Notifikasi Pengingat Harian", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Ingatkan anak rutin belajar & bermain setiap hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = localEnabled,
                    onCheckedChange = { checked ->
                        localEnabled = checked
                        if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !DailyReminderScheduler.hasNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSaveReminder(checked, localHour, localMinute)
                        }
                    }
                )
            }

            // Preset & Stepper Time Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jadwal: %02d:%02d WIB".format(localHour, localMinute),
                    style = MaterialTheme.typography.titleMedium,
                    color = CeruleanSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        localHour = (localHour + 23) % 24
                        onSaveReminder(localEnabled, localHour, localMinute)
                    }) { Text("-1 Jam") }
                    OutlinedButton(onClick = {
                        localHour = (localHour + 1) % 24
                        onSaveReminder(localEnabled, localHour, localMinute)
                    }) { Text("+1 Jam") }
                    OutlinedButton(onClick = {
                        localMinute = (localMinute + 15) % 60
                        onSaveReminder(localEnabled, localHour, localMinute)
                    }) { Text("+15m") }
                }
            }

            if (permissionMessage != null) {
                Text(
                    text = permissionMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !DailyReminderScheduler.hasNotificationPermission(context)
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        val sent = onTestNotification()
                        permissionMessage = if (sent) "Notifikasi pengingat contoh berhasil dikirim!" else "Aktifkan izin notifikasi terlebih dahulu."
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_notification_button")
            ) {
                Text("Kirim Tes Notifikasi Pengingat")
            }
        }
    }
}

@Composable
private fun SchoolAndTeacherSection(
    currentUserId: String,
    learner: LearnerProfile,
    classroomsState: UiState<List<Classroom>>,
    selectedTeacherClassCode: String?,
    teacherClassProgress: UiState<List<ClassProgress>>,
    offlineMode: Boolean,
    onCreateClassroom: (String, String, String) -> Unit,
    onSelectTeacherClass: (String) -> Unit,
    onJoinClassroom: (String) -> Unit,
    onLaunchClassLiveQuiz: (String) -> Unit
) {
    var joinCode by remember { mutableStateOf("") }
    var classNameInput by remember { mutableStateOf("") }
    var schoolNameInput by remember { mutableStateOf("") }
    var newCodeInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Student Join Classroom Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = CeruleanSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gabung Kelas Sekolah (Siswa)", style = MaterialTheme.typography.titleMedium)
                }
                if (!learner.classCode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldLeaf.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Terhubung ke Kelas: ${learner.classCode} (Progres otomatis terlaporkan ke guru secara real-time!)",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldLeaf,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(12) },
                        placeholder = { Text("Kode Kelas (mis. SD5A)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onJoinClassroom(joinCode) },
                        enabled = joinCode.length >= 3 && !offlineMode
                    ) {
                        Text("Gabung")
                    }
                }
            }
        }

        // Teacher Portal: Create Classroom + Real-Time Student Progress Monitor
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Portal Guru & Laporan Progres Real-Time", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Buat kelas sekolah agar siswa dapat bergabung dan progres belajar mereka langsung terlihat secara real-time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = classNameInput,
                    onValueChange = { classNameInput = it.take(50) },
                    label = { Text("Nama Kelas (mis. Kelas 5A Cerdas)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schoolNameInput,
                    onValueChange = { schoolNameInput = it.take(70) },
                    label = { Text("Nama Sekolah (mis. SDN Nusantara 01)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newCodeInput,
                    onValueChange = { newCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12) },
                    label = { Text("Kode Kelas Unik (mis. SD5A2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onCreateClassroom(classNameInput, schoolNameInput, newCodeInput)
                        classNameInput = ""
                        schoolNameInput = ""
                        newCodeInput = ""
                    },
                    enabled = classNameInput.trim().length >= 2 && schoolNameInput.trim().length >= 2 && newCodeInput.length >= 3 && !offlineMode,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_classroom_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buat Kelas Sekolah")
                }

                // My Owned Classrooms
                if (classroomsState is UiState.Success) {
                    val myClasses = classroomsState.data.filter { it.teacherId == currentUserId }
                    if (myClasses.isNotEmpty()) {
                        Text("Kelas yang Anda Kelola:", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(myClasses, key = { it.id }) { cls ->
                                FilterChip(
                                    selected = selectedTeacherClassCode == cls.classCode,
                                    onClick = { onSelectTeacherClass(cls.classCode) },
                                    label = { Text("${cls.className} (${cls.classCode})") }
                                )
                            }
                        }

                        if (!selectedTeacherClassCode.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { onLaunchClassLiveQuiz(CurriculumCatalog.modules.first().id) },
                                enabled = !offlineMode,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Mulai Live Quiz Interaktif untuk Kelas $selectedTeacherClassCode")
                            }

                            when (teacherClassProgress) {
                                is UiState.Loading -> Text("Memuat data siswa real-time...", style = MaterialTheme.typography.bodySmall)
                                is UiState.Error -> Text(teacherClassProgress.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                is UiState.Success -> {
                                    if (teacherClassProgress.data.isEmpty()) {
                                        Text(
                                            "Belum ada siswa yang bergabung di kelas $selectedTeacherClassCode. Bagikan kode kelas ke siswa!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text("Laporan Real-Time Siswa (${teacherClassProgress.data.size} Siswa):", style = MaterialTheme.typography.titleSmall)
                                        teacherClassProgress.data.forEach { prog ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CharacterAvatar(
                                                        speciesRaw = prog.avatarSpecies,
                                                        colorRaw = prog.avatarColor,
                                                        size = 40.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(prog.learnerName, style = MaterialTheme.typography.titleSmall)
                                                        Text(
                                                            "Terakhir: ${prog.lastModuleTitle} • ${prog.quizzesCompleted} Kuis • Akurasi ${prog.accuracyPercent}%",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SunshineGold, modifier = Modifier.size(16.dp))
                                                        Text("${prog.points}", style = MaterialTheme.typography.titleSmall, color = TangerinePrimary)
                                                    }
                                                }
                                            }
                                        }
                                    }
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
private fun AddFamilyMemberDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, ProfileRole, AvatarSpecies, AvatarColorOption) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("Kelas 3 SD") }
    var role by remember { mutableStateOf(ProfileRole.STUDENT) }
    var species by remember { mutableStateOf(AvatarSpecies.CAT) }
    var color by remember { mutableStateOf(AvatarColorOption.TEAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Profil Anggota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("Nama Panggilan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it.take(28) },
                    label = { Text("Kelas / Keterangan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ProfileRole.entries) { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.labelId) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AvatarSpecies.entries) { sp ->
                        FilterChip(
                            selected = species == sp,
                            onClick = { species = sp },
                            label = { Text(sp.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, grade, role, species, color) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
