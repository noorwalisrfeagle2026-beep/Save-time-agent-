package com.example.data.repository

import com.example.data.local.AgentFlowDao
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.WebhookEndpointEntity
import com.example.data.network.AgentAutomationClient
import com.example.data.network.AutomationExecutionResponse
import com.example.data.preferences.RunnerSettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.security.SecretVault
import kotlinx.coroutines.flow.Flow

class AgentFlowRepository(
    private val dao: AgentFlowDao,
    private val preferences: UserPreferencesRepository,
    private val client: AgentAutomationClient = AgentAutomationClient(),
) {
    val endpoints: Flow<List<WebhookEndpointEntity>> = dao.observeEndpoints()
    val activeEndpoint: Flow<WebhookEndpointEntity?> = dao.observeActiveEndpoint()
    val executionLogs: Flow<List<ExecutionLogEntity>> = dao.observeExecutionLogs()
    val runnerSettings: Flow<RunnerSettings> = preferences.runnerSettings

    suspend fun saveEndpoint(endpoint: WebhookEndpointEntity, makeActive: Boolean = true): Long {
        val securedEndpoint = endpoint.copy(
            authHeaderValue = SecretVault.encrypt(endpoint.authHeaderValue),
        )
        val id = if (securedEndpoint.id == 0L) {
            dao.insertEndpoint(securedEndpoint)
        } else {
            dao.updateEndpoint(securedEndpoint)
            securedEndpoint.id
        }
        if (makeActive) {
            dao.setActiveEndpoint(id)
        }
        return id
    }

    suspend fun activateEndpoint(id: Long) {
        dao.setActiveEndpoint(id)
    }

    suspend fun deleteEndpoint(id: Long) {
        dao.deleteEndpointAndReassignActive(id)
    }

    suspend fun updateRunnerSettings(userId: String, timeoutSeconds: Int, prettyJson: Boolean) {
        preferences.updateSettings(userId, timeoutSeconds, prettyJson)
    }

    suspend fun setPrettyJson(prettyJson: Boolean) {
        preferences.setPrettyJson(prettyJson)
    }

    fun previewPayloadJson(
        userId: String,
        task: String,
        targetUrlOrApp: String,
        languageTag: String,
    ): String = client.buildPayloadJson(
        userId = userId,
        task = task,
        targetUrlOrApp = targetUrlOrApp,
        languageTag = languageTag,
        pretty = true,
    )

    suspend fun executeAndLog(
        endpoint: WebhookEndpointEntity,
        userId: String,
        task: String,
        targetUrlOrApp: String,
        languageTag: String,
        timeoutSeconds: Int,
    ): AutomationExecutionResponse {
        val decryptedAuthValue = SecretVault.decrypt(endpoint.authHeaderValue)
        val response = client.runAutomation(
            webhookUrl = endpoint.url,
            userId = userId,
            task = task,
            targetUrlOrApp = targetUrlOrApp,
            languageTag = languageTag,
            authHeaderName = endpoint.authHeaderName,
            authHeaderValue = decryptedAuthValue,
            timeoutSeconds = timeoutSeconds,
        )

        dao.insertExecutionLog(
            ExecutionLogEntity(
                endpointName = endpoint.name,
                endpointUrl = endpoint.url,
                userId = userId,
                languageTag = languageTag,
                task = task,
                targetUrl = targetUrlOrApp,
                requestPayloadJson = response.requestPayloadJson,
                httpCode = response.httpCode,
                isSuccess = response.isSuccess,
                latencyMs = response.latencyMs,
                responseBody = response.rawBody,
                errorMessage = response.errorMessage,
            )
        )
        return response
    }

    suspend fun deleteLog(id: Long) {
        dao.deleteExecutionLogById(id)
    }

    suspend fun clearAllLogs() {
        dao.clearAllExecutionLogs()
    }
}
