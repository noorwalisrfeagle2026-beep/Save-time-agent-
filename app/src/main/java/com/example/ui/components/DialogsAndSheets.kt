package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.WebhookEndpointEntity
import com.example.data.local.WebhookPlatform
import com.example.data.network.AgentAutomationClient
import com.example.data.preferences.RunnerSettings
import com.example.security.SecretVault
import com.example.ui.theme.LocalAgentStatusColors
import com.example.ui.theme.MonoCodeTextStyle
import com.example.util.isValidHttpUrl
import kotlin.math.roundToInt

@Composable
fun EndpointEditorDialog(
    existingEndpoint: WebhookEndpointEntity?,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        platform: WebhookPlatform,
        url: String,
        authHeaderName: String,
        authHeaderValue: String,
        makeActive: Boolean,
    ) -> Unit,
) {
    var name by remember(existingEndpoint) { mutableStateOf(existingEndpoint?.name.orEmpty()) }
    var platform by remember(existingEndpoint) {
        mutableStateOf(
            existingEndpoint?.platform?.let { raw ->
                WebhookPlatform.entries.firstOrNull { it.name == raw }
            } ?: WebhookPlatform.N8N
        )
    }
    var url by remember(existingEndpoint) { mutableStateOf(existingEndpoint?.url.orEmpty()) }
    var authHeaderName by remember(existingEndpoint) {
        mutableStateOf(existingEndpoint?.authHeaderName.orEmpty())
    }
    var authHeaderValue by remember(existingEndpoint) {
        mutableStateOf(
            existingEndpoint?.authHeaderValue?.let { SecretVault.decrypt(it) }.orEmpty()
        )
    }
    var urlError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingEndpoint == null) {
                    stringResource(R.string.add_endpoint)
                } else {
                    stringResource(R.string.edit)
                },
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.endpoint_platform_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WebhookPlatform.entries.forEach { item ->
                        FilterChip(
                            selected = platform == item,
                            onClick = { platform = item },
                            label = { Text(item.displayName) },
                            modifier = Modifier.testTag("platform_chip_${item.name.lowercase()}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.endpoint_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("endpoint_name_input"),
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        urlError = false
                    },
                    label = { Text(stringResource(R.string.endpoint_url_label)) },
                    placeholder = { Text("https://n8n.example.com/webhook/agent") },
                    isError = urlError,
                    supportingText = if (urlError) {
                        { Text(stringResource(R.string.error_invalid_url)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("endpoint_url_input"),
                )

                OutlinedTextField(
                    value = authHeaderName,
                    onValueChange = { input ->
                        authHeaderName = input.filter { !it.isWhitespace() }
                    },
                    label = { Text(stringResource(R.string.auth_header_name_label)) },
                    placeholder = { Text("Authorization") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_header_name_input"),
                )

                OutlinedTextField(
                    value = authHeaderValue,
                    onValueChange = { authHeaderValue = it },
                    label = { Text(stringResource(R.string.auth_header_value_label)) },
                    placeholder = { Text("Bearer sk-...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_header_value_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isValidHttpUrl(url)) {
                        urlError = true
                        return@Button
                    }
                    onSave(
                        existingEndpoint?.id ?: 0L,
                        name,
                        platform,
                        url,
                        authHeaderName,
                        authHeaderValue,
                        existingEndpoint?.isActive ?: true,
                    )
                },
                modifier = Modifier.testTag("save_endpoint_button"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_endpoint_button"),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
fun RunnerSettingsDialog(
    settings: RunnerSettings,
    onDismiss: () -> Unit,
    onSave: (userId: String, timeoutSeconds: Int, prettyJson: Boolean) -> Unit,
) {
    var userId by remember(settings) { mutableStateOf(settings.userId) }
    var timeout by remember(settings) { mutableFloatStateOf(settings.timeoutSeconds.toFloat()) }
    var prettyJson by remember(settings) { mutableStateOf(settings.prettyJson) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = userId,
                    onValueChange = { userId = it },
                    label = { Text(stringResource(R.string.user_id_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_user_id_input"),
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.timeout_label),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${timeout.roundToInt()}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = timeout,
                        onValueChange = { timeout = it },
                        valueRange = 5f..120f,
                        modifier = Modifier.testTag("settings_timeout_slider"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.pretty_json_label),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = prettyJson,
                        onCheckedChange = { prettyJson = it },
                        modifier = Modifier.testTag("settings_pretty_json_switch"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(userId, timeout.roundToInt(), prettyJson) },
                modifier = Modifier.testTag("save_settings_button"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionDetailSheet(
    log: ExecutionLogEntity,
    prettyJson: Boolean,
    onDismiss: () -> Unit,
    onCopyResponse: (String) -> Unit,
    onLoadInConsole: (ExecutionLogEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statusColors = LocalAgentStatusColors.current
    val formattedResponse = remember(log.responseBody, prettyJson) {
        if (prettyJson) AgentAutomationClient.tryFormatJson(log.responseBody) else log.responseBody
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.endpointName,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = log.endpointUrl,
                        style = MonoCodeTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = log.httpCode?.toString() ?: stringResource(R.string.status_failed),
                    containerColor = if (log.isSuccess) statusColors.successContainer else statusColors.errorContainer,
                    contentColor = if (log.isSuccess) statusColors.onSuccessContainer else statusColors.error,
                )
            }

            Text(
                text = log.task,
                style = MaterialTheme.typography.bodyLarge,
            )

            Text(
                text = stringResource(R.string.request_payload_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = log.requestPayloadJson,
                        style = MonoCodeTextStyle,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.response_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedResponse,
                        style = MonoCodeTextStyle,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onCopyResponse(formattedResponse) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_copy_button"),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_response))
                }
                Button(
                    onClick = { onLoadInConsole(log) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_rerun_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.rerun_in_console))
                }
            }
        }
    }
}
