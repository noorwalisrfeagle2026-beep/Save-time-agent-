package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentFlowDao {

    @Query("SELECT * FROM webhook_endpoints ORDER BY isActive DESC, createdAt DESC")
    fun observeEndpoints(): Flow<List<WebhookEndpointEntity>>

    @Query("SELECT * FROM webhook_endpoints WHERE isActive = 1 LIMIT 1")
    fun observeActiveEndpoint(): Flow<WebhookEndpointEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEndpoint(endpoint: WebhookEndpointEntity): Long

    @Update
    suspend fun updateEndpoint(endpoint: WebhookEndpointEntity)

    @Query("DELETE FROM webhook_endpoints WHERE id = :id")
    suspend fun deleteEndpointById(id: Long)

    @Query("UPDATE webhook_endpoints SET isActive = 0")
    suspend fun clearAllActiveFlags()

    @Query("UPDATE webhook_endpoints SET isActive = 1 WHERE id = :id")
    suspend fun markEndpointActive(id: Long)

    @Query("SELECT id FROM webhook_endpoints ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestEndpointId(): Long?

    @Query("SELECT COUNT(*) FROM webhook_endpoints WHERE isActive = 1")
    suspend fun countActiveEndpoints(): Int

    @Transaction
    suspend fun setActiveEndpoint(id: Long) {
        clearAllActiveFlags()
        markEndpointActive(id)
    }

    @Transaction
    suspend fun deleteEndpointAndReassignActive(id: Long) {
        deleteEndpointById(id)
        if (countActiveEndpoints() == 0) {
            getLatestEndpointId()?.let { fallbackId ->
                markEndpointActive(fallbackId)
            }
        }
    }

    @Query("SELECT * FROM execution_logs ORDER BY timestamp DESC")
    fun observeExecutionLogs(): Flow<List<ExecutionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExecutionLog(log: ExecutionLogEntity): Long

    @Query("DELETE FROM execution_logs WHERE id = :id")
    suspend fun deleteExecutionLogById(id: Long)

    @Query("DELETE FROM execution_logs")
    suspend fun clearAllExecutionLogs()
}
