package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val passwordHash: String,
    val nickname: String,
    val lastLoginTime: Long = System.currentTimeMillis()
)

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val summary: String,
    val wordCount: Int = 0,
    val status: String = "写作中", // e.g., "大纲中", "写作中", "已完结"
    val createdTime: Long = System.currentTimeMillis()
)

@Entity(tableName = "volumes")
data class Volume(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val orderIndex: Int
)

@Entity(tableName = "chapters")
data class Chapter(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val volumeId: Long,
    val projectId: Long,
    val title: String,
    val content: String = "",
    val status: String = "草稿", // "未写", "草稿", "已完成"
    val orderIndex: Int,
    val wordCount: Int = 0,
    val lastEditedTime: Long = System.currentTimeMillis(),
    val isLocked: Boolean = false,
    val tags: String = "", // Comma-separated keywords
    val notes: String = "" // User private comments/reminders
)

@Entity(tableName = "character_profiles")
data class CharacterProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val avatarUrl: String? = null,
    val summary: String = "",
    val personality: String = "",
    val cultivation: String = "", // For xianxia/ranking/power classification
    val sect: String = "", // Affiliated group/faction
    val label: String = "" // Custom tags or flags
)

@Entity(tableName = "worldview_nodes")
data class WorldviewNode(
    @PrimaryKey val id: String, // String UUID for node identification (connecting lines easily)
    val projectId: Long,
    val mapType: String, // "OUTLINE" | "CHARACTER" | "SECT" | "WORLDVIEW" | "TIMELINE"
    val label: String,
    val detail: String = "",
    val x: Float = 150f,
    val y: Float = 150f,
    val parentId: String? = null, // Connection helper
    val colorHex: String? = null, // Special node themes
    val iconName: String? = null, // Visual icon representation
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_configs")
data class AIConfig(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val configName: String,
    val baseUrl: String,
    val apiKey: String,
    val modelName: String,
    val temperature: Float = 0.7f,
    val maxTokens: Int = 2048,
    val isEnabled: Boolean = false
)

@Entity(tableName = "sync_records")
data class SyncRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val syncTime: Long = System.currentTimeMillis(),
    val syncType: String, // "UPLOAD" | "DOWNLOAD"
    val status: String, // "SUCCESS" | "FAILED"
    val details: String = ""
)

@Entity(tableName = "punch_in_records")
data class PunchInRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val dateStr: String, // format "yyyy-MM-dd"
    val wordCount: Int,
    val lastUpdateTime: Long = System.currentTimeMillis()
)

