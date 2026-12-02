package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val endpointName: String,
    val endpointUrl: String,
    val userId: String,
    val languageTag: String,
    val task: String,
    val targetUrl: String,
    val requestPayloadJson: String,
    val httpCode: Int?,
    val isSuccess: Boolean,
    val latencyMs: Long,
    val responseBody: String,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)
