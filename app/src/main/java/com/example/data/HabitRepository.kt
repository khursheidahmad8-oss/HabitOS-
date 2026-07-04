package com.example.data

import kotlinx.coroutines.flow.Flow

class HabitRepository(private val habitDao: HabitDao) {
    val allHabits: Flow<List<Habit>> = habitDao.getAllHabits()
    val allLogs: Flow<List<HabitLog>> = habitDao.getAllLogs()
    val allChallenges: Flow<List<Challenge>> = habitDao.getAllChallenges()
    val allBadges: Flow<List<Badge>> = habitDao.getAllBadges()
    val allWeeklyReports: Flow<List<WeeklyReport>> = habitDao.getAllWeeklyReports()

    fun getLogsForDate(date: String): Flow<List<HabitLog>> = habitDao.getLogsForDate(date)

    fun getMoodForDate(date: String): Flow<MoodLog?> = habitDao.getMoodForDate(date)

    suspend fun insertHabit(habit: Habit): Long = habitDao.insertHabit(habit)

    suspend fun updateHabit(habit: Habit) = habitDao.updateHabit(habit)

    suspend fun deleteHabit(habit: Habit) = habitDao.deleteHabit(habit)

    suspend fun getHabitById(id: Int): Habit? = habitDao.getHabitById(id)

    suspend fun insertHabitLog(log: HabitLog) = habitDao.insertHabitLog(log)

    suspend fun deleteLog(habitId: Int, date: String) = habitDao.deleteLog(habitId, date)

    suspend fun insertMoodLog(moodLog: MoodLog) = habitDao.insertMoodLog(moodLog)

    suspend fun updateChallenge(challenge: Challenge) = habitDao.updateChallenge(challenge)

    suspend fun insertChallenge(challenge: Challenge) = habitDao.insertChallenge(challenge)

    suspend fun insertBadge(badge: Badge) = habitDao.insertBadge(badge)

    suspend fun insertWeeklyReport(report: WeeklyReport) = habitDao.insertWeeklyReport(report)
}
