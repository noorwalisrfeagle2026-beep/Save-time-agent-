package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WebhookEndpointEntity::class, ExecutionLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AgentFlowDatabase : RoomDatabase() {
    abstract fun agentFlowDao(): AgentFlowDao

    companion object {
        @Volatile
        private var INSTANCE: AgentFlowDatabase? = null

        fun getInstance(context: Context): AgentFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgentFlowDatabase::class.java,
                    "agentflow_db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
