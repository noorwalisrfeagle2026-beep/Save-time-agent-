package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAgentStatusColors
import com.example.ui.theme.MonoCodeTextStyle
import com.example.ui.viewmodel.AgentFlowMainUiState
import com.example.ui.viewmodel.ExecutionUiState
import com.example.util.isValidHttpUrl
import java.util.Locale

@Composable
fun AgentConsoleScreen(
    state: AgentFlowMainUiState,
    payloadPreview: String,
    onTaskChanged: (String) -> Unit,
    onTargetChanged: (String) -> Unit,
    onTogglePayloadPreview: () -> Unit,
    onRunClick: () -> Unit,
    onOpenTargetLink: (String) -> Unit,
    onQuickSaveWebhook: (String) -> Unit,
    onNavigateToEndpoints: () -> Unit,
    onTogglePrettyJson: () -> Unit,
    onCopyResponse: (String) -> Unit,
    onShareResponse: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = LocalAgentStatusColors.current
    val isRunning = state.draft.executionState is ExecutionUiState.Running
    val activeEndpoint = state.activeEndpoint
    var quickUrlInput by rememberSaveable { mutableStateOf("") }
    var quickUrlError by rememberSaveable { mutableStateOf(false) }

    val quickPrompts = listOf(
        stringResource(R.string.prompt_summarize),
        stringResource(R.string.prompt_extract),
        stringResource(R.string.prompt_translate),
        stringResource(R.string.prompt_audit),
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Telemetry Banner
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToEndpoints() }
                    .testTag("active_endpoint_banner"),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_agent_banner),
                        contentDescription = stringResource(R.string.console_banner_desc),
                        contentScale = ContentScale.Crop,
                        alpha = 0.42f,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE60F172A),
                                        Color(0x991E1B4B),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.active_endpoint_label).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                            )
                            val (statusText, statusBg, statusFg) = when {
                                isRunning -> Triple(
                                    stringResource(R.string.status_running),
                                    statusColors.warningContainer,
                                    statusColors.warning,
                                )
                                activeEndpoint != null -> Triple(
                                    stringResource(R.string.status_ready),
                                    statusColors.successContainer,
                                    statusColors.onSuccessContainer,
                                )
                                else -> Triple(
                                    stringResource(R.string.status_unconfigured),
                                    statusColors.warningContainer,
                                    statusColors.warning,
                                )
                            }
                            StatusPill(
                                text = statusText,
                                containerColor = statusBg,
                                contentColor = statusFg,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Webhook,
                                contentDescription = null,
                                tint = Color(0xFF22D3EE),
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeEndpoint?.name ?: stringResource(R.string.no_endpoint_configured),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeEndpoint?.url ?: stringResource(R.string.tap_to_configure),
                                    style = MonoCodeTextStyle,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (activeEndpoint != null) {
                                PlatformBadge(platformName = activeEndpoint.platform)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.user_id_label)}: ${state.settings.userId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE2E8F0),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.language_label)}: ${state.draft.selectedLanguageTag.uppercase(Locale.ROOT)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF67E8F9),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Inline Quick Webhook Setup if none configured yet
            AnimatedVisibility(visible = activeEndpoint == null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.quick_setup_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.quick_setup_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = quickUrlInput,
                            onValueChange = {
                                quickUrlInput = it
                                quickUrlError = false
                            },
                            label = { Text(stringResource(R.string.endpoint_url_label)) },
                            placeholder = { Text("https://n8n.example.com/webhook/agent") },
                            isError = quickUrlError,
                            supportingText = if (quickUrlError) {
                                { Text(stringResource(R.string.error_invalid_url)) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_webhook_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (!isValidHttpUrl(quickUrlInput)) {
                                        quickUrlError = true
                                    } else {
                                        onQuickSaveWebhook(quickUrlInput)
                                        quickUrlInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("quick_webhook_save_button"),
                            ) {
                                Text(stringResource(R.string.quick_setup_save_cta))
                            }
                            OutlinedButton(
                                onClick = onNavigateToEndpoints,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("quick_open_endpoints_button"),
                            ) {
                                Text(stringResource(R.string.nav_endpoints))
                            }
                        }
                    }
                }
            }

            // Task Input & Starter Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.draft.taskText,
                    onValueChange = onTaskChanged,
                    label = { Text(stringResource(R.string.task_hint)) },
                    placeholder = { Text(stringResource(R.string.task_placeholder)) },
                    minLines = 3,
                    maxLines = 6,
                    trailingIcon = {
                        if (state.draft.taskText.isNotEmpty()) {
                            IconButton(
                                onClick = { onTaskChanged("") },
                                modifier = Modifier.testTag("clear_task_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.clear_task),
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (!isRunning &&
                                event.type == KeyEventType.KeyDown &&
                                (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                                (event.isCtrlPressed || event.isMetaPressed)
                            ) {
                                onRunClick()
                                true
                            } else {
                                false
                            }
                        }
                        .testTag("task_input"),
                )

                Text(
                    text = stringResource(R.string.quick_prompts_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickPrompts.forEachIndexed { index, prompt ->
                        AssistChip(
                            onClick = { onTaskChanged(prompt) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = prompt,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 200.dp),
                                )
                            },
                            modifier = Modifier.testTag("quick_prompt_chip_$index"),
                        )
                    }
                }
            }

            // Target URL / App Input + Open Link
            OutlinedTextField(
                value = state.draft.targetText,
                onValueChange = onTargetChanged,
                label = { Text(stringResource(R.string.target_hint)) },
                placeholder = { Text(stringResource(R.string.target_placeholder)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Link, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_input"),
            )

            // Primary Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    enabled = !isRunning,
                    onClick = onRunClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("run_agent_button"),
                ) {
                    if (isRunning) {
                        val runningState = state.draft.executionState as ExecutionUiState.Running
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${stringResource(R.string.running)} (${stringResource(R.string.seconds_short, runningState.elapsedSeconds)})",
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.run_agent),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (state.draft.targetText.isNotBlank()) {
                    FilledTonalButton(
                        onClick = { onOpenTargetLink(state.draft.targetText) },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("open_link_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.open_link))
                    }
                }
            }

            // Expandable Request JSON Payload Preview
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onTogglePayloadPreview() }
                    .testTag("payload_preview_toggle"),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.request_payload_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Icon(
                            imageVector = if (state.draft.showPayloadPreview) {
                                Icons.Default.ExpandLess
                            } else {
                                Icons.Default.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedVisibility(visible = state.draft.showPayloadPreview) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = payloadPreview,
                                style = MonoCodeTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }

            // Live Webhook Response Inspector Card
            ResponseInspectorCard(
                executionState = state.draft.executionState,
                prettyJson = state.settings.prettyJson,
                onTogglePrettyJson = onTogglePrettyJson,
                onCopy = onCopyResponse,
                onShare = onShareResponse,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ResponseInspectorCard(
    executionState: ExecutionUiState,
    prettyJson: Boolean,
    onTogglePrettyJson: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    val statusColors = LocalAgentStatusColors.current

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("response_inspector_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.response_title),
                    style = MaterialTheme.typography.titleMedium,
                )

                when (executionState) {
                    is ExecutionUiState.Completed -> {
                        val resp = executionState.response
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                text = resp.httpCode?.let { "HTTP $it" } ?: stringResource(R.string.status_failed),
                                containerColor = if (resp.isSuccess) statusColors.successContainer else statusColors.errorContainer,
                                contentColor = if (resp.isSuccess) statusColors.onSuccessContainer else statusColors.error,
                            )
                            Text(
                                text = stringResource(R.string.ms_suffix, resp.latencyMs),
                                style = MonoCodeTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    is ExecutionUiState.ValidationError -> {
                        StatusPill(
                            text = stringResource(R.string.status_failed),
                            containerColor = statusColors.errorContainer,
                            contentColor = statusColors.error,
                        )
                    }
                    else -> Unit
                }
            }

            val displayText = when (executionState) {
                is ExecutionUiState.Idle -> stringResource(R.string.result_placeholder)
                is ExecutionUiState.Running -> stringResource(R.string.running)
                is ExecutionUiState.ValidationError -> stringResource(executionState.messageResId)
                is ExecutionUiState.Completed -> {
                    val resp = executionState.response
                    if (prettyJson) resp.prettyBody else resp.rawBody
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val content: @Composable () -> Unit = {
                    Text(
                        text = displayText,
                        style = if (executionState is ExecutionUiState.Completed) {
                            MonoCodeTextStyle
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = if (executionState is ExecutionUiState.ValidationError) {
                            statusColors.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .padding(14.dp)
                            .testTag("response_output_text"),
                    )
                }
                if (executionState is ExecutionUiState.Completed) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        content()
                    }
                } else {
                    content()
                }
            }

            if (executionState is ExecutionUiState.Completed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onTogglePrettyJson,
                        modifier = Modifier.testTag("toggle_pretty_json_button"),
                    ) {
                        Text(
                            text = if (prettyJson) {
                                stringResource(R.string.pretty_label)
                            } else {
                                stringResource(R.string.raw_label)
                            }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onCopy(displayText) },
                            modifier = Modifier.testTag("copy_response_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.copy_response),
                            )
                        }
                        IconButton(
                            onClick = { onShare(displayText) },
                            modifier = Modifier.testTag("share_response_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.share_output),
                            )
                        }
                    }
                }
            }
        }
    }
}
