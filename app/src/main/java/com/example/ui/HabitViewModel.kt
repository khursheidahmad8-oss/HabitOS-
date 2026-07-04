package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HabitViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    val repository = HabitRepository(database.habitDao())

    val habits: StateFlow<List<Habit>> = repository.allHabits.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allLogs: StateFlow<List<HabitLog>> = repository.allLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val challenges: StateFlow<List<Challenge>> = repository.allChallenges.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val badges: StateFlow<List<Badge>> = repository.allBadges.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val weeklyReports: StateFlow<List<WeeklyReport>> = repository.allWeeklyReports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current Date State (YYYY-MM-DD)
    private val _selectedDate = MutableStateFlow(getTodayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // Logs for selected date
    val logsForSelectedDate: StateFlow<List<HabitLog>> = _selectedDate
        .flatMapLatest { date -> repository.getLogsForDate(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current Day Mood
    val currentMood: StateFlow<MoodLog?> = _selectedDate
        .flatMapLatest { date -> repository.getMoodForDate(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // AI Daily Coach Message State
    private val _aiCoachMessage = MutableStateFlow<String?>(null)
    val aiCoachMessage: StateFlow<String?> = _aiCoachMessage.asStateFlow()

    private val _isCoachLoading = MutableStateFlow(false)
    val isCoachLoading: StateFlow<Boolean> = _isCoachLoading.asStateFlow()

    // AI Habit Builder Status
    private val _isBuilderLoading = MutableStateFlow(false)
    val isBuilderLoading: StateFlow<Boolean> = _isBuilderLoading.asStateFlow()

    private val _builderResult = MutableStateFlow<String?>(null)
    val builderResult: StateFlow<String?> = _builderResult.asStateFlow()

    // Voice AI Logging feedback
    private val _voiceFeedback = MutableStateFlow<String?>(null)
    val voiceFeedback: StateFlow<String?> = _voiceFeedback.asStateFlow()

    private val _isVoiceLoading = MutableStateFlow(false)
    val isVoiceLoading: StateFlow<Boolean> = _isVoiceLoading.asStateFlow()

    // Gemini API Service Client
    private val geminiService = GeminiService()

    // AI Accountability / Away Mode Simulation
    private val _isAwayModeActive = MutableStateFlow(false)
    val isAwayModeActive: StateFlow<Boolean> = _isAwayModeActive.asStateFlow()

    // Profiling or User Information
    private val _userName = MutableStateFlow("Champ")
    val userName: StateFlow<String> = _userName.asStateFlow()

    // Life Scores State
    val lifeScores: StateFlow<Map<String, Int>> = combine(habits, allLogs) { habitList, logList ->
        calculateLifeScores(habitList, logList)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = mapOf("Health" to 75, "Sleep" to 70, "Learning" to 80, "Fitness" to 65, "Overall" to 72)
    )

    // Streak State
    val streaks: StateFlow<Pair<Int, Int>> = allLogs.map { logs ->
        calculateStreaks(logs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Pair(0, 0)
    )

    init {
        // Prepopulate default habits and challenges if empty
        viewModelScope.launch {
            habits.collectLatest { list ->
                if (list.isEmpty()) {
                    prepopulateDefaultHabits()
                }
            }
        }
        viewModelScope.launch {
            challenges.collectLatest { list ->
                if (list.isEmpty()) {
                    prepopulateDefaultChallenges()
                }
            }
        }
    }

    fun setUserName(name: String) {
        _userName.value = name
    }

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    fun setMood(mood: String) {
        viewModelScope.launch {
            repository.insertMoodLog(MoodLog(date = _selectedDate.value, mood = mood))
            // Refresh coach message if mood changes
            generateCoachMessage()
        }
    }

    fun toggleHabitCompletion(habit: Habit, isCompleted: Boolean) {
        viewModelScope.launch {
            val date = _selectedDate.value
            if (isCompleted) {
                repository.insertHabitLog(HabitLog(habitId = habit.id, date = date, isCompleted = true))
                // If there are active challenges, check and update their progress!
                updateActiveChallengesProgress(habit)
            } else {
                repository.deleteLog(habit.id, date)
            }
        }
    }

    private suspend fun updateActiveChallengesProgress(habit: Habit) {
        val activeChallenges = challenges.value.filter { it.isActive }
        for (challenge in activeChallenges) {
            // Match habits to challenge categories
            val isMatch = when (challenge.name) {
                "30-Day Fitness" -> habit.category == "Fitness"
                "30-Day Reading" -> habit.category == "Learning" && habit.name.contains("Read", ignoreCase = true)
                "30-Day Coding" -> habit.category == "Learning" && (habit.name.contains("Code", ignoreCase = true) || habit.name.contains("Program", ignoreCase = true))
                "30-Day English" -> habit.category == "Learning" && habit.name.contains("English", ignoreCase = true)
                "30-Day Meditation" -> habit.category == "Health" && habit.name.contains("Meditation", ignoreCase = true)
                else -> true
            }
            if (isMatch) {
                val newProgress = challenge.progress + 1
                if (newProgress >= challenge.durationDays) {
                    // Earn badge!
                    repository.updateChallenge(challenge.copy(progress = challenge.durationDays, isActive = false))
                    repository.insertBadge(
                        Badge(
                            name = "${challenge.name} Master",
                            description = "Completed the ${challenge.name} challenge with 100% commitment!",
                            iconName = challenge.iconName
                        )
                    )
                } else {
                    repository.updateChallenge(challenge.copy(progress = newProgress))
                }
            }
        }
    }

    fun startChallenge(challenge: Challenge) {
        viewModelScope.launch {
            repository.updateChallenge(
                challenge.copy(
                    isActive = true,
                    startDate = getTodayDateString(),
                    progress = 0
                )
            )
        }
    }

    fun stopChallenge(challenge: Challenge) {
        viewModelScope.launch {
            repository.updateChallenge(challenge.copy(isActive = false, startDate = null, progress = 0))
        }
    }

    fun addCustomHabit(name: String, description: String, category: String, difficulty: String, targetValue: String) {
        viewModelScope.launch {
            repository.insertHabit(
                Habit(
                    name = name,
                    description = description,
                    category = category,
                    difficulty = difficulty,
                    originalDifficulty = difficulty,
                    targetValue = targetValue,
                    isCustom = true
                )
            )
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    // AI Daily Coach
    fun generateCoachMessage() {
        viewModelScope.launch {
            _isCoachLoading.value = true
            val mood = currentMood.value?.mood ?: "Normal"
            val totalHabits = habits.value.size
            val completedToday = logsForSelectedDate.value.filter { it.isCompleted }.size
            val streakVal = streaks.value.first

            val systemPrompt = "You are HabitOS AI, a hyper-personalized, supportive AI life operating system and productivity coach. Give action-oriented, encouraging, concise, and smart advice based on the user's data. Avoid generic fluff. Keep responses under 3 paragraphs."
            val prompt = """
                User Profile Name: ${_userName.value}
                Current Streak: $streakVal days
                Today's Mood: $mood
                Today's Progress: $completedToday / $totalHabits habits completed.
                List of habits trackable:
                ${habits.value.joinToString("\n") { "- ${it.name} (${it.category}, Target: ${it.targetValue}, Difficulty: ${it.difficulty})" }}

                Please provide a personalized coaching check-in. If the mood is 'Tired', emphasize gentle adjustments, rest, and congratulate them for even opening the app. If they missed habits recently or have 0 progress today, recommend starting with just ONE small 2-minute habit.
            """.trimIndent()

            val response = geminiService.generateResponse(prompt, systemPrompt)
            _aiCoachMessage.value = response
            _isCoachLoading.value = false
        }
    }

    // AI Habit Builder
    fun buildHabitsFromGoal(goal: String) {
        viewModelScope.launch {
            _isBuilderLoading.value = true
            _builderResult.value = null

            val systemPrompt = """
                You are the HabitOS AI Builder. The user wants to achieve a goal. Generate exactly 3 to 4 daily habits that are highly realistic, incremental, and directly support this goal.
                You MUST format the output exactly as plain text in the following schema so that the app can parse and save them:
                Habit: [Name] | [Description] | [Category: Choose one of Health, Sleep, Learning, Fitness, General] | [Difficulty: Choose one of Easy, Medium, Hard] | [TargetValue: e.g. 2L, 15 Pages, 10 min, 7000 Steps]
                Example output:
                Habit: Morning Hydration | Drink a full glass of water right after waking up | Health | Easy | 1 Glass
                Habit: Read Pages | Read a book for learning or leisure | Learning | Medium | 10 Pages
                No other conversational text before or after, just the lines starting with Habit:
            """.trimIndent()

            val response = geminiService.generateResponse(goal, systemPrompt)
            _builderResult.value = response
            _isBuilderLoading.value = false
        }
    }

    fun applyBuilderHabits() {
        val result = _builderResult.value ?: return
        viewModelScope.launch {
            val lines = result.split("\n")
            for (line in lines) {
                if (line.trim().startsWith("Habit:")) {
                    try {
                        val content = line.trim().substringAfter("Habit:").trim()
                        val parts = content.split("|")
                        if (parts.size >= 5) {
                            val name = parts[0].trim()
                            val desc = parts[1].trim()
                            val category = parts[2].trim()
                            val difficulty = parts[3].trim()
                            val target = parts[4].trim()

                            repository.insertHabit(
                                Habit(
                                    name = name,
                                    description = desc,
                                    category = category,
                                    difficulty = difficulty,
                                    originalDifficulty = difficulty,
                                    targetValue = target,
                                    isCustom = true
                                )
                            )
                        }
                    } catch (e: Exception) {
                        // Ignore parsing errors for individual lines
                    }
                }
            }
            _builderResult.value = null // clear result after successfully applying
        }
    }

    // Voice / Command AI Logging
    fun processVoiceLog(command: String) {
        viewModelScope.launch {
            _isVoiceLoading.value = true
            _voiceFeedback.value = null

            val habitNamesList = habits.value.map { it.name }
            val systemPrompt = """
                You are the HabitOS Voice Assistant. The user wants to mark a habit as completed via a voice/text entry.
                Match the user command to one of these habits: $habitNamesList.
                If there is a match, return exactly: SUCCESS: [Exact Habit Name from the list] | [Optional celebratory AI coach message]
                If there is no match or you are unsure, return exactly: FAIL: [Helpful advice on how to say it or ask them to manually log]
            """.trimIndent()

            val response = geminiService.generateResponse(command, systemPrompt)
            _isVoiceLoading.value = false

            if (response.startsWith("SUCCESS:")) {
                val matchedPart = response.substringAfter("SUCCESS:").trim()
                val habitName = matchedPart.substringBefore("|").trim()
                val coachFeedback = matchedPart.substringAfter("|").trim()

                val matchedHabit = habits.value.find { it.name.equals(habitName, ignoreCase = true) }
                if (matchedHabit != null) {
                    toggleHabitCompletion(matchedHabit, true)
                    _voiceFeedback.value = "✅ Marked '${matchedHabit.name}' as completed!\n\nAI: \"$coachFeedback\""
                } else {
                    _voiceFeedback.value = "I matched the habit '${habitName}' but couldn't find it in your active list. Try manual logging!"
                }
            } else if (response.startsWith("FAIL:")) {
                _voiceFeedback.value = "❌ " + response.substringAfter("FAIL:").trim()
            } else {
                // Parsing fallback
                val matchedHabit = habits.value.find { command.contains(it.name, ignoreCase = true) }
                if (matchedHabit != null) {
                    toggleHabitCompletion(matchedHabit, true)
                    _voiceFeedback.value = "✅ Marked '${matchedHabit.name}' as completed based on your phrase!"
                } else {
                    _voiceFeedback.value = "AI Feedback: \"$response\""
                }
            }
        }
    }

    fun clearVoiceFeedback() {
        _voiceFeedback.value = null
    }

    // AI Weekly Report Generator
    fun generateWeeklyReport() {
        viewModelScope.launch {
            val moodList = listOf("Happy", "Normal", "Sad", "Tired")
            val totalCount = habits.value.size
            val logs = allLogs.value
            val last7DaysLogs = logs.filter { log ->
                isDateInLast7Days(log.date)
            }
            val completedCount = last7DaysLogs.filter { it.isCompleted }.size
            val streakVal = streaks.value.second // use longest streak or current streak
            val productivityScore = if (totalCount > 0) {
                ((completedCount.toFloat() / (totalCount * 7)) * 100).coerceAtMost(100f).toInt()
            } else {
                80
            }

            val systemPrompt = "You are HabitOS Weekly Analyst. Analyze habit logs and write a high-impact, encouraging Weekly Recommendation. Keep it short, bulleted, and include a positive rating."
            val prompt = """
                Generate a Sunday recommendation for ${userName.value}.
                Performance metrics this week:
                - Completed: $completedCount habits
                - Longest Streak: $streakVal Days
                - Overall Productivity: $productivityScore%
                Active Habits:
                ${habits.value.joinToString("\n") { "- ${it.name} (${it.category})" }}

                Provide a 2-sentence summary and 1-2 key Recommendations (e.g., Sleep 30 minutes earlier).
            """.trimIndent()

            val aiMessage = geminiService.generateResponse(prompt, systemPrompt)

            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val endCalendar = Calendar.getInstance()
            val startCalendar = Calendar.getInstance().apply { add(Calendar.DATE, -6) }

            repository.insertWeeklyReport(
                WeeklyReport(
                    weekStartDate = formatter.format(startCalendar.time),
                    weekEndDate = formatter.format(endCalendar.time),
                    completedCount = completedCount,
                    longestStreak = streakVal,
                    productivityScore = if (productivityScore == 0) 65 else productivityScore,
                    aiRecommendation = aiMessage
                )
            )
        }
    }

    private fun isDateInLast7Days(dateStr: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(dateStr) ?: return false
            val cal = Calendar.getInstance()
            cal.add(Calendar.DATE, -7)
            date.after(cal.time)
        } catch (e: Exception) {
            false
        }
    }

    fun setAwayModeActive(active: Boolean) {
        _isAwayModeActive.value = active
    }

    // Helper math & calculations
    private fun calculateLifeScores(habits: List<Habit>, logs: List<HabitLog>): Map<String, Int> {
        val categories = listOf("Health", "Sleep", "Learning", "Fitness")
        val scores = mutableMapOf<String, Int>()

        for (cat in categories) {
            val catHabits = habits.filter { it.category == cat }
            if (catHabits.isEmpty()) {
                scores[cat] = 70 // default stable dynamic base
                continue
            }
            val habitIds = catHabits.map { it.id }
            val catLogs = logs.filter { it.habitId in habitIds }
            val completed = catLogs.filter { it.isCompleted }.size
            val daysTracked = logs.map { it.date }.distinct().size.coerceAtLeast(1)
            val score = ((completed.toFloat() / (catHabits.size * daysTracked)) * 100).coerceAtMost(100f).toInt()
            scores[cat] = score.coerceAtLeast(55) // Floor value to keep it friendly
        }

        val overall = scores.values.average().toInt()
        scores["Overall"] = overall
        return scores
    }

    private fun calculateStreaks(logs: List<HabitLog>): Pair<Int, Int> {
        if (logs.isEmpty()) return Pair(0, 0)
        
        // Group logs by completed date
        val completedDates = logs.filter { it.isCompleted }
            .map { it.date }
            .distinct()
            .sortedDescending()

        if (completedDates.isEmpty()) return Pair(0, 0)

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        var currentStreak = 0
        var maxStreak = 0
        
        // Calculate current streak
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DATE, -1) }
        val todayStr = sdf.format(today.time)
        val yesterdayStr = sdf.format(yesterday.time)

        var streakRunning = completedDates.contains(todayStr) || completedDates.contains(yesterdayStr)
        if (streakRunning) {
            var checkDate = if (completedDates.contains(todayStr)) today else yesterday
            while (true) {
                val dateStr = sdf.format(checkDate.time)
                if (completedDates.contains(dateStr)) {
                    currentStreak++
                    checkDate.add(Calendar.DATE, -1)
                } else {
                    break
                }
            }
        }

        // Calculate longest streak historically
        val sortedAscending = completedDates.sorted()
        var tempStreak = 0
        var lastDate: Date? = null

        for (dateStr in sortedAscending) {
            val date = sdf.parse(dateStr) ?: continue
            if (lastDate == null) {
                tempStreak = 1
            } else {
                val diff = date.time - lastDate.time
                val daysDiff = (diff / (1000 * 60 * 60 * 24)).toInt()
                if (daysDiff == 1) {
                    tempStreak++
                } else if (daysDiff > 1) {
                    tempStreak = 1
                }
            }
            if (tempStreak > maxStreak) {
                maxStreak = tempStreak
            }
            lastDate = date
        }

        // Make sure max is at least current
        maxStreak = maxStreak.coerceAtLeast(currentStreak)
        return Pair(currentStreak, maxStreak)
    }

    private suspend fun prepopulateDefaultHabits() {
        val defaults = listOf(
            Habit(name = "Drink Water", description = "Stay hydrated throughout the day.", category = "Health", difficulty = "Easy", originalDifficulty = "Easy", targetValue = "2 Liters"),
            Habit(name = "Gym Workout", description = "Lift weights or do high-intensity cardio.", category = "Fitness", difficulty = "Hard", originalDifficulty = "Hard", targetValue = "45 mins"),
            Habit(name = "Read Books", description = "Read non-fiction or fiction to expand mind.", category = "Learning", difficulty = "Medium", originalDifficulty = "Medium", targetValue = "15 Pages"),
            Habit(name = "Sleep Early", description = "Maintain a healthy bedtime and circadian rhythm.", category = "Sleep", difficulty = "Medium", originalDifficulty = "Medium", targetValue = "8 Hours"),
            Habit(name = "Morning Meditation", description = "Practice mindfulness and stress reduction.", category = "Health", difficulty = "Easy", originalDifficulty = "Easy", targetValue = "10 mins")
        )
        for (h in defaults) {
            repository.insertHabit(h)
        }
    }

    private suspend fun prepopulateDefaultChallenges() {
        val challengesList = listOf(
            Challenge(name = "30-Day Fitness", description = "Get active, build strength, and feel energized every day.", iconName = "fitness_center", durationDays = 30, isActive = false),
            Challenge(name = "30-Day Reading", description = "Develop a daily reading habit and expand your knowledge.", iconName = "book", durationDays = 30, isActive = false),
            Challenge(name = "30-Day Coding", description = "Write code every day to build your skills and portfolios.", iconName = "code", durationDays = 30, isActive = false),
            Challenge(name = "30-Day English", description = "Practice speaking or writing English daily for fluency.", iconName = "language", durationDays = 30, isActive = false),
            Challenge(name = "30-Day Meditation", description = "Achieve peace of mind with 10 minutes of daily mindfulness.", iconName = "self_improvement", durationDays = 30, isActive = false)
        )
        for (c in challengesList) {
            repository.insertChallenge(c)
        }
    }

    private fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }
}
