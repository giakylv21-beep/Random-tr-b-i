package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pick_history")
data class PickHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val aiLabel: String,
    val appearance: String,
    val seatPosition: String,
    val subject: String,
    val className: String,
    val status: String,
    val pickMode: String,
    val peopleCountInFrame: Int,
    val warmupQuestion: String,
    val avatarPath: String?,
    val createdAt: Long = System.currentTimeMillis(),
)
