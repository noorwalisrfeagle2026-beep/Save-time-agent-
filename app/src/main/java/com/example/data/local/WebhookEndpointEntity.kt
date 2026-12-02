package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WebhookPlatform(val displayName: String) {
    N8N("n8n"),
    DIFY("Dify"),
    FASTAPI("FastAPI"),
    MAKE("Make"),
    CUSTOM("Custom"),
}

@Entity(tableName = "webhook_endpoints")
data class WebhookEndpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val platform: String = WebhookPlatform.N8N.name,
    val url: String,
    val authHeaderName: String = "",
    val authHeaderValue: String = "",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
