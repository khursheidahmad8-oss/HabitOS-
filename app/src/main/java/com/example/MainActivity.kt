package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.HabitViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceVariant
import com.example.ui.theme.CosmicPrimary
import com.example.ui.theme.CosmicSecondary
import com.example.ui.theme.CosmicTertiary
import com.example.ui.theme.CosmicAccent
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    HabitOSApp(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun HabitOSApp(modifier: Modifier = Modifier) {
    val viewModel: HabitViewModel = viewModel()
    val context = LocalContext.current

    // Observe DB States
    val habits by viewModel.habits.collectAsState()
    val logs by viewModel.logsForSelectedDate.collectAsState()
    val currentMoodLog by viewModel.currentMood.collectAsState()
    val challenges by viewModel.challenges.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val reports by viewModel.weeklyReports.collectAsState()
    val lifeScores by viewModel.lifeScores.collectAsState()
    val streaks by viewModel.streaks.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()

    // Screen Navigation
    var activeTab by remember { mutableStateOf("habits") }

    // Dialog state for adding habits
    var showAddHabitDialog by remember { mutableStateOf(false) }

    // Pro state simulator
    var isProUser by remember { mutableStateOf(false) }

    // Observe AI away mode state
    val isAwayModeActive by viewModel.isAwayModeActive.collectAsState()

    // Top Level Box to handle full-screen overlay for Away Mode
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicBackground)
    ) {
        if (isAwayModeActive) {
            // Feature 7: AI Accountability Away Mode screen overlay!
            AwayModeOverlay(
                userName = viewModel.userName.value,
                onRestart = {
                    viewModel.setAwayModeActive(false)
                    Toast.makeText(context, "Welcome back! Starting fresh today.", Toast.LENGTH_LONG).show()
                }
            )
        } else {
            // Main app layout
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Block
                AppHeader(
                    userName = viewModel.userName.value,
                    streakCount = streaks.first,
                    isPro = isProUser,
                    onSimulateAway = {
                        viewModel.setAwayModeActive(true)
                    },
                    onProfileClick = {
                        // Toggle profile name edit
                        val names = listOf("Alex", "Sarah", "Karan", "Emily", "Dev")
                        viewModel.setUserName(names.random())
                    }
                )

                // Date Switcher row (Feature 5 checklist item / logging details)
                DateSwitcher(
                    selectedDate = selectedDate,
                    onDateSelected = { dateStr ->
                        viewModel.setSelectedDate(dateStr)
                    }
                )

                // Today's Mood Selector
                MoodSelector(
                    currentMood = currentMoodLog?.mood,
                    onMoodSelected = { mood ->
                        viewModel.setMood(mood)
                    }
                )

                // Main Scrollable Content area based on active tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeTab) {
                        "habits" -> {
                            HabitsTab(
                                habits = habits,
                                logs = logs,
                                isTiredMode = currentMoodLog?.mood == "Tired",
                                lifeScores = lifeScores,
                                onToggleCompletion = { habit, isCompleted ->
                                    viewModel.toggleHabitCompletion(habit, isCompleted)
                                },
                                onDeleteHabit = { habit ->
                                    viewModel.deleteHabit(habit)
                                },
                                onAddHabitClick = {
                                    showAddHabitDialog = true
                                }
                            )
                        }
                        "coach" -> {
                            CoachTab(
                                viewModel = viewModel
                            )
                        }
                        "weekly" -> {
                            WeeklyReportTab(
                                reports = reports,
                                productivityScore = lifeScores["Overall"] ?: 72,
                                totalCompletedThisWeek = logs.filter { it.isCompleted }.size,
                                longestStreak = streaks.second,
                                onGenerateReport = {
                                    viewModel.generateWeeklyReport()
                                    Toast.makeText(context, "AI Analysis generated!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        "challenges" -> {
                            ChallengesTab(
                                challenges = challenges,
                                badges = badges,
                                onStartChallenge = { challenge ->
                                    viewModel.startChallenge(challenge)
                                    Toast.makeText(context, "Challenge Active!", Toast.LENGTH_SHORT).show()
                                },
                                onStopChallenge = { challenge ->
                                    viewModel.stopChallenge(challenge)
                                }
                            )
                        }
                        "pro" -> {
                            ProTab(
                                isPro = isProUser,
                                onUpgradeToggle = {
                                    isProUser = !isProUser
                                    if (isProUser) {
                                        Toast.makeText(context, "Congratulations! Pro Mode Active 🎉", Toast.LENGTH_LONG).show()
                                    }
                                }
                            )
                        }
                    }
                }

                // Custom Bottom Navigation Bar matching M3 style
                AppBottomNavigation(
                    activeTab = activeTab,
                    onTabSelected = { tab ->
                        activeTab = tab
                    }
                )
            }
        }

        // Add Habit Dialog
        if (showAddHabitDialog) {
            AddHabitDialog(
                onDismiss = { showAddHabitDialog = false },
                onAddHabit = { name, desc, category, diff, target ->
                    viewModel.addCustomHabit(name, desc, category, diff, target)
                    showAddHabitDialog = false
                    Toast.makeText(context, "Habit created!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

// Header Composable
@Composable
fun AppHeader(
    userName: String,
    streakCount: Int,
    isPro: Boolean,
    onSimulateAway: () -> Unit,
    onProfileClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        colors = CardDefaults.cardColors(containerColor = CosmicSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "HabitOS AI",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = CosmicPrimary
                    )
                    if (isPro) {
                        Badge(
                            containerColor = CosmicTertiary,
                            contentColor = Color.White,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text("PRO", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    text = "Welcome back, $userName!",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { onProfileClick() }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Streak badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CosmicTertiary.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Streak Icon",
                            tint = CosmicTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$streakCount Days",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = CosmicTertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Inactivity Simulator Trigger
                IconButton(
                    onClick = onSimulateAway,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.LightGray)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationImportant,
                        contentDescription = "Simulate 3 Days Away"
                    )
                }
            }
        }
    }
}

// Date Switcher Row
@Composable
fun DateSwitcher(
    selectedDate: String,
    onDateSelected: (String) -> Unit
) {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFormat = SimpleDateFormat("EEE\nd", Locale.getDefault())

    val dates = remember {
        val list = mutableListOf<Date>()
        val cal = Calendar.getInstance()
        // Get today and past 6 days
        for (i in 0..6) {
            list.add(cal.time)
            cal.add(Calendar.DATE, -1)
        }
        list
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        reverseLayout = true
    ) {
        items(dates) { date ->
            val dateStr = sdf.format(date)
            val isSelected = dateStr == selectedDate
            val displayText = displayFormat.format(date)

            Card(
                modifier = Modifier
                    .width(55.dp)
                    .padding(4.dp)
                    .clickable { onDateSelected(dateStr) }
                    .testTag("date_card_$dateStr"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) CosmicPrimary else CosmicSurface
                ),
                border = if (isSelected) null else BorderStroke(1.dp, CosmicSurfaceVariant)
            ) {
                Text(
                    text = displayText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.Black else Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

// Mood Detection selector (Feature 2)
@Composable
fun MoodSelector(
    currentMood: String?,
    onMoodSelected: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "How are you feeling today?",
                fontSize = 13.sp,
                color = Color.LightGray,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val moods = listOf(
                    Triple("Happy", "😊", CosmicAccent),
                    Triple("Normal", "😐", CosmicPrimary),
                    Triple("Sad", "😔", CosmicTertiary),
                    Triple("Tired", "😴", Color.Yellow)
                )

                for ((mood, emoji, color) in moods) {
                    val isSelected = currentMood == mood
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) color.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable { onMoodSelected(mood) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = emoji, fontSize = 24.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mood,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) color else Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}

// Habits Tab
@Composable
fun HabitsTab(
    habits: List<Habit>,
    logs: List<HabitLog>,
    isTiredMode: Boolean,
    lifeScores: Map<String, Int>,
    onToggleCompletion: (Habit, Boolean) -> Unit,
    onDeleteHabit: (Habit) -> Unit,
    onAddHabitClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        if (isTiredMode) {
            // Tired Mode Notification Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x33FFEB3B)),
                border = BorderStroke(1.dp, Color.Yellow),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SelfImprovement,
                        contentDescription = "Tired Mode Icon",
                        tint = Color.Yellow,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "AI Tired Mode Active",
                            fontWeight = FontWeight.Bold,
                            color = Color.Yellow,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Your habit targets are halved or simplified to keep today gentle!",
                            fontSize = 12.sp,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }

        // Life Score Quick Visual Dashboard (Feature 8)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Life Score Dashboard",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CosmicPrimary
                    )
                    Text(
                        text = "Overall: ${lifeScores["Overall"]}%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CosmicAccent
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val categories = listOf("Health", "Sleep", "Learning", "Fitness")
                    for (cat in categories) {
                        val score = lifeScores[cat] ?: 70
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { score / 100f },
                                    color = when (cat) {
                                        "Health" -> CosmicAccent
                                        "Sleep" -> CosmicSecondary
                                        "Learning" -> CosmicPrimary
                                        else -> CosmicTertiary
                                    },
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "$score",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = cat, fontSize = 11.sp, color = Color.LightGray)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Habit list label
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Habits",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Button(
                onClick = onAddHabitClick,
                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("add_habit_button")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Habit", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }

        if (habits.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Prepopulating standard habits...", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(habits) { habit ->
                    val isCompleted = logs.any { it.habitId == habit.id && it.isCompleted }

                    // Apply Tired mode adjustment to display name/target (Feature 2 example)
                    val adjustedTarget = if (isTiredMode) {
                        when (habit.name.lowercase()) {
                            "gym workout", "exercise", "workout" -> "Walk 15 mins (Tired Mode)"
                            "read books", "study", "code" -> "Read 5 mins (Tired Mode)"
                            else -> "Halved: " + habit.targetValue.substringBefore(" ") + " / 2"
                        }
                    } else {
                        habit.targetValue
                    }

                    HabitItemRow(
                        habit = habit,
                        adjustedTarget = adjustedTarget,
                        isCompleted = isCompleted,
                        onToggle = { isChecked ->
                            onToggleCompletion(habit, isChecked)
                        },
                        onDelete = {
                            onDeleteHabit(habit)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun HabitItemRow(
    habit: Habit,
    adjustedTarget: String,
    isCompleted: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) CosmicPrimary.copy(alpha = 0.08f) else CosmicSurface
        ),
        border = if (isCompleted) BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.3f)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Icon
            val catIcon = when (habit.category) {
                "Fitness" -> Icons.Default.FitnessCenter
                "Sleep" -> Icons.Default.Bedtime
                "Learning" -> Icons.Default.School
                "Health" -> Icons.Default.Favorite
                else -> Icons.Default.Star
            }
            val catColor = when (habit.category) {
                "Fitness" -> CosmicTertiary
                "Sleep" -> CosmicSecondary
                "Learning" -> CosmicPrimary
                else -> CosmicAccent
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catIcon,
                    contentDescription = habit.category,
                    tint = catColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.DarkGray)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(text = habit.difficulty, fontSize = 9.sp, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = adjustedTarget,
                        fontSize = 12.sp,
                        color = Color.LightGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Completed checkbox
            Checkbox(
                checked = isCompleted,
                onCheckedChange = { onToggle(it) },
                colors = CheckboxDefaults.colors(
                    checkedColor = CosmicPrimary,
                    uncheckedColor = Color.Gray
                ),
                modifier = Modifier.testTag("checkbox_${habit.id}")
            )

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Habit",
                    tint = Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// AI Coach & AI Builder Tab (Feature 1, Feature 5, Feature 6)
@Composable
fun CoachTab(
    viewModel: HabitViewModel
) {
    val aiCoachMessage by viewModel.aiCoachMessage.collectAsState()
    val isCoachLoading by viewModel.isCoachLoading.collectAsState()

    val builderResult by viewModel.builderResult.collectAsState()
    val isBuilderLoading by viewModel.isBuilderLoading.collectAsState()

    val voiceFeedback by viewModel.voiceFeedback.collectAsState()
    val isVoiceLoading by viewModel.isVoiceLoading.collectAsState()

    var goalInput by remember { mutableStateOf("") }
    var voiceInput by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState)
    ) {
        // MODULE 1: AI Coach Check-in (Feature 1)
        Text(
            text = "AI Daily Coach",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CosmicPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "AI Coach",
                        tint = CosmicAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HabitOS Assistant",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isCoachLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CosmicPrimary)
                    }
                } else if (aiCoachMessage != null) {
                    Text(
                        text = aiCoachMessage!!,
                        fontSize = 14.sp,
                        color = Color.LightGray,
                        lineHeight = 20.sp
                    )
                } else {
                    Text(
                        text = "Good morning! Tap generate to get personalized habit coaching based on your mood, streak, and history.",
                        fontSize = 14.sp,
                        color = Color.LightGray
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.generateCoachMessage() },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Autorenew, contentDescription = "Consult AI Coach", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyze & Coaching Advice", color = Color.Black)
                }
            }
        }

        // MODULE 2: Voice AI / Text simulation logging (Feature 6)
        Text(
            text = "Voice AI Habit Logger",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CosmicSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Simply state what you completed and AI will mark it off!",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Phrase Examples Row
                Text(
                    text = "Examples: \"I complete my workout!\" or \"Finished drinking water\"",
                    fontSize = 10.sp,
                    color = CosmicAccent,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = voiceInput,
                        onValueChange = { voiceInput = it },
                        placeholder = { Text("Log via voice command...", fontSize = 12.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_input_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicSecondary,
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (voiceInput.isNotBlank()) {
                                viewModel.processVoiceLog(voiceInput)
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = CosmicSecondary,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (isVoiceLoading) {
                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(imageVector = Icons.Default.Mic, contentDescription = "Mic Trigger")
                        }
                    }
                }

                if (voiceFeedback != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = voiceFeedback!!,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Clear Feedback",
                                fontSize = 11.sp,
                                color = CosmicTertiary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { viewModel.clearVoiceFeedback() }
                                    .align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }

        // MODULE 3: AI Habit Builder (Feature 5)
        Text(
            text = "AI Habit Builder Plan",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CosmicPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "What is your goal?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it },
                    placeholder = { Text("E.g., I want to lose weight / learn coding", fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("goal_input_field"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CosmicPrimary,
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White
                    )
                )

                Button(
                    onClick = {
                        if (goalInput.isNotBlank()) {
                            viewModel.buildHabitsFromGoal(goalInput)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBuilderLoading
                ) {
                    if (isBuilderLoading) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Build Plan Icon", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Construct Custom Plan", color = Color.Black)
                    }
                }

                if (builderResult != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Suggested Habit Plan:",
                        fontWeight = FontWeight.Bold,
                        color = CosmicSecondary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = builderResult!!,
                        fontSize = 13.sp,
                        color = Color.LightGray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.applyBuilderHabits()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add These Habits to Tracker", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Weekly Report Tab (Feature 3)
@Composable
fun WeeklyReportTab(
    reports: List<WeeklyReport>,
    productivityScore: Int,
    totalCompletedThisWeek: Int,
    longestStreak: Int,
    onGenerateReport: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Weekly Analytics",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = CosmicPrimary
            )

            Button(
                onClick = onGenerateReport,
                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text("Generate AI Report", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Week stats overview card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "This Week Progress",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Completed", fontSize = 11.sp, color = Color.LightGray)
                        Text("$totalCompletedThisWeek Habits", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicAccent)
                    }

                    Column {
                        Text("Longest Streak", fontSize = 11.sp, color = Color.LightGray)
                        Text("$longestStreak Days", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicTertiary)
                    }

                    Column {
                        Text("Productivity Score", fontSize = 11.sp, color = Color.LightGray)
                        Text("$productivityScore%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "AI Reports History",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (reports.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No reports generated yet.\nTap 'Generate AI Report' above!",
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(reports) { report ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Week: ${report.weekStartDate} to ${report.weekEndDate}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CosmicSecondary
                                )
                                Text(
                                    text = "Productivity: ${report.productivityScore}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CosmicAccent
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Recommendation",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = report.aiRecommendation,
                                fontSize = 13.sp,
                                color = Color.LightGray,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// Challenges and Badges Tab (Feature 4)
@Composable
fun ChallengesTab(
    challenges: List<Challenge>,
    badges: List<Badge>,
    onStartChallenge: (Challenge) -> Unit,
    onStopChallenge: (Challenge) -> Unit
) {
    var selectedSubTab by remember { mutableStateOf("challenges") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Toggle SubTabs
        TabRow(
            selectedTabIndex = if (selectedSubTab == "challenges") 0 else 1,
            containerColor = Color.Transparent,
            contentColor = CosmicPrimary,
            divider = {}
        ) {
            Tab(
                selected = selectedSubTab == "challenges",
                onClick = { selectedSubTab = "challenges" },
                text = { Text("Active Challenges", fontSize = 14.sp) }
            )
            Tab(
                selected = selectedSubTab == "badges",
                onClick = { selectedSubTab = "badges" },
                text = { Text("Badges shelf (${badges.size})", fontSize = 14.sp) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedSubTab == "challenges") {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(challenges) { challenge ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = CosmicSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (challenge.iconName) {
                                            "fitness_center" -> Icons.Default.FitnessCenter
                                            "book" -> Icons.Default.Book
                                            "code" -> Icons.Default.Code
                                            "language" -> Icons.Default.Language
                                            else -> Icons.Default.SelfImprovement
                                        },
                                        contentDescription = challenge.name,
                                        tint = CosmicAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = challenge.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = Color.White
                                    )
                                }

                                if (challenge.isActive) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CosmicAccent.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("ACTIVE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CosmicAccent)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = challenge.description,
                                fontSize = 12.sp,
                                color = Color.LightGray,
                                lineHeight = 16.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            if (challenge.isActive) {
                                val progressPercent = (challenge.progress.toFloat() / challenge.durationDays)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LinearProgressIndicator(
                                        progress = { progressPercent },
                                        color = CosmicAccent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "${challenge.progress}/${challenge.durationDays} Days",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = { onStopChallenge(challenge) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicTertiary),
                                    border = BorderStroke(1.dp, CosmicTertiary),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Opt Out Challenge")
                                }
                            } else {
                                Button(
                                    onClick = { onStartChallenge(challenge) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Join Challenge", color = Color.Black)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Badges shelf
            if (badges.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Your badges shelf is empty.\nJoin and complete daily challenges to earn shiny badges!",
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(badges) { badge ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant),
                            border = BorderStroke(1.dp, CosmicAccent.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = "Badge Icon",
                                    tint = Color.Yellow,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = badge.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = badge.description,
                                    fontSize = 10.sp,
                                    color = Color.LightGray,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Pro & AI Vision Tab (Feature 10, Monetization)
@Composable
fun ProTab(
    isPro: Boolean,
    onUpgradeToggle: () -> Unit
) {
    val context = LocalContext.current
    val geminiService = remember { GeminiService() }
    val coroutineScope = rememberCoroutineScope()

    // Meal Vision state
    var mealDescription by remember { mutableStateOf("") }
    var visionFeedback by remember { mutableStateOf<String?>(null) }
    var isVisionLoading by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState)
    ) {
        // MODULE 1: AI Vision meal analyzer
        Text(
            text = "AI Meal Vision Analyzer (Pro)",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CosmicPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Upload or describe your meal photo. HabitOS AI analyzes Calories, Protein, Carbs, and Nutrition instantly!",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (!isPro) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CosmicTertiary.copy(alpha = 0.15f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "🔒 Unlock this feature by upgrading to HabitOS Pro!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CosmicTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        text = "Choose a sample meal photo or write description:",
                        fontSize = 11.sp,
                        color = CosmicAccent,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    val sampleMeals = listOf(
                        "Oatmeal with Almonds & Blueberries",
                        "Grilled Salmon, Brown Rice & Broccoli",
                        "Double Bacon Cheeseburger & Fries"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (sample in sampleMeals) {
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { mealDescription = sample },
                                colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant)
                            ) {
                                Text(
                                    text = sample,
                                    fontSize = 9.sp,
                                    color = Color.LightGray,
                                    modifier = Modifier.padding(8.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = mealDescription,
                        onValueChange = { mealDescription = it },
                        placeholder = { Text("Or write what you are eating...", fontSize = 12.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("meal_vision_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicPrimary,
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White
                        )
                    )

                    Button(
                        onClick = {
                            if (mealDescription.isNotBlank()) {
                                isVisionLoading = true
                                visionFeedback = null
                                val systemPrompt = "You are HabitOS AI Meal Vision analyzer. Analyze the meal description and estimate calories, protein, carbs, and give nutritional advice. Formulate the response beautifully."
                                val prompt = "Analyze this meal photo / description: $mealDescription. Return: Calories, Protein, Carbs, and custom advice."

                                coroutineScope.launch {
                                    val result = geminiService.generateResponse(prompt, systemPrompt)
                                    visionFeedback = result
                                    isVisionLoading = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isVisionLoading) {
                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Camera Analyze", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simulate Meal Photo Analysis", color = Color.Black)
                        }
                    }

                    if (visionFeedback != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = visionFeedback!!,
                                fontSize = 13.sp,
                                color = Color.White,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // MODULE 2: Pro Upgrade Benefits Card
        Text(
            text = "HabitOS Pro Plans",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CosmicSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface),
            border = BorderStroke(1.dp, if (isPro) CosmicAccent else Color.Gray)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "HabitOS AI Premium Coach",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.White
                )
                Text(
                    text = "Unlock the ultimate AI productivity companion.",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                val benefits = listOf(
                    "🤖 Full access to AI Daily Coach",
                    "📊 Unlimited habits & customization",
                    "🥑 AI Meal Vision & nutrition plans",
                    "🗣️ Smart voice logging & AI assistant",
                    "💡 Beautiful interactive weekly progress reports",
                    "🌍 Sync your life score metrics on dynamic widgets"
                )

                for (benefit in benefits) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Check",
                            tint = CosmicAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = benefit, fontSize = 12.sp, color = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "$5.00 – $10.00 / month",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CosmicPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Button(
                    onClick = onUpgradeToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPro) CosmicTertiary else CosmicPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isPro) "Revert to Free Mode" else "Simulate Pro Upgrade ($5/Mo)",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Inactivity Accountability overlay (Feature 7)
@Composable
fun AwayModeOverlay(
    userName: String,
    onRestart: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface),
            border = BorderStroke(2.dp, CosmicTertiary)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.BatteryAlert,
                    contentDescription = "Alert",
                    tint = CosmicTertiary,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "We missed you, $userName!",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "You have been away for 3 days.\nLet's get back on track gently. We'll start with just one tiny, manageable habit today. Consistency beats perfection!",
                    fontSize = 14.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restart Habit Tracker Now! 🚀", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Custom bottom navigation bar (Technical rules - notch & navigation bar padding)
@Composable
fun AppBottomNavigation(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar(
        containerColor = CosmicSurface,
        modifier = Modifier.navigationBarsPadding(), // CRITICAL safe drawing padding
        tonalElevation = 8.dp
    ) {
        val tabs = listOf(
            Triple("habits", "Tracker", Icons.Default.ListAlt),
            Triple("coach", "Coach", Icons.Default.Psychology),
            Triple("weekly", "Weekly", Icons.Default.BarChart),
            Triple("challenges", "Challenges", Icons.Default.WorkspacePremium),
            Triple("pro", "Pro Vision", Icons.Default.Visibility)
        )

        for ((tabId, label, icon) in tabs) {
            NavigationBarItem(
                selected = activeTab == tabId,
                onClick = { onTabSelected(tabId) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(text = label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CosmicPrimary,
                    selectedTextColor = CosmicPrimary,
                    indicatorColor = CosmicSurfaceVariant,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray
                ),
                modifier = Modifier.testTag("nav_item_$tabId")
            )
        }
    }
}

// Custom Dialog to Add Habits
@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onAddHabit: (name: String, desc: String, category: String, difficulty: String, target: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("General") }
    var selectedDifficulty by remember { mutableStateOf("Medium") }
    var targetValue by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Habit", color = Color.White) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("habit_name_dialog"),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White)
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White)
                )

                OutlinedTextField(
                    value = targetValue,
                    onValueChange = { targetValue = it },
                    label = { Text("Target (e.g. 2L, 10 min, 15 Pages)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("habit_target_dialog"),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White)
                )

                Text("Category:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                val categories = listOf("Health", "Sleep", "Learning", "Fitness", "General")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (cat in categories) {
                        val isSelected = selectedCategory == cat
                        Button(
                            onClick = { selectedCategory = cat },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) CosmicPrimary else Color.DarkGray
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier.weight(1f).height(28.dp)
                        ) {
                            Text(cat, fontSize = 8.sp, color = if (isSelected) Color.Black else Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text("Difficulty:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                val difficulties = listOf("Easy", "Medium", "Hard")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (diff in difficulties) {
                        val isSelected = selectedDifficulty == diff
                        Button(
                            onClick = { selectedDifficulty = diff },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) CosmicAccent else Color.DarkGray
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(28.dp)
                        ) {
                            Text(diff, fontSize = 10.sp, color = if (isSelected) Color.Black else Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && targetValue.isNotBlank()) {
                        onAddHabit(name, desc, selectedCategory, selectedDifficulty, targetValue)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
            ) {
                Text("Save", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.LightGray)
            }
        },
        containerColor = CosmicSurface
    )
}
