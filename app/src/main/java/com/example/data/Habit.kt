package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val difficulty: String, // "Easy", "Medium", "Hard"
    val originalDifficulty: String, // To restore after user is not Tired
    val category: String, // "Health", "Sleep", "Learning", "Fitness", "General"
    val targetValue: String, // e.g., "2L", "7000 Steps", "8 Hours"
    val frequency: String = "Daily", // "Daily", "Weekly"
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val habitId: Int,
    val date: String, // YYYY-MM-DD
    val isCompleted: Boolean
)

@Entity(tableName = "mood_logs")
data class MoodLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // YYYY-MM-DD
    val mood: String // "Happy", "Normal", "Sad", "Tired"
)

@Entity(tableName = "challenges")
data class Challenge(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val iconName: String,
    val durationDays: Int = 30,
    val isActive: Boolean = false,
    val startDate: String? = null,
    val progress: Int = 0 // Number of active completions during this challenge
)

@Entity(tableName = "badges")
data class Badge(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val iconName: String,
    val earnedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "weekly_reports")
data class WeeklyReport(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val weekStartDate: String,
    val weekEndDate: String,
    val completedCount: Int,
    val longestStreak: Int,
    val productivityScore: Int,
    val aiRecommendation: String,
    val generatedAt: Long = System.currentTimeMillis()
)
