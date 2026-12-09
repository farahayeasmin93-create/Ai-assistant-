package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val imageUri: String? = null,
    val agentMode: String = "CORE",
    val actionSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String,
    val title: String,
    val detail: String,
    val status: String, // "EXECUTED", "CANCELLED", "NEEDS_PERMISSION", "FAILED"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_routines")
data class AutomationRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerPhrase: String,
    val commandPrompt: String,
    val iconName: String = "bolt",
    val isBuiltIn: Boolean = false
)
