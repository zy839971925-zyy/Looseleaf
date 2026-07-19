package com.looseleaf.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.domain.model.DarkMode
import com.looseleaf.ui.screen.settings.AiSettingsDefaults
import com.looseleaf.ui.theme.LooseleafTokens

/**
 * Settings: appearance, AI config (API key / base URL / model), and about.
 * Appearance behavior is unchanged; AI fields persist via [SettingsViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            database = LooseleafApp.getDatabase()
        )
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = LooseleafTokens.screenPadding),
            contentPadding = PaddingValues(vertical = LooseleafTokens.contentSpacing),
            verticalArrangement = Arrangement.spacedBy(LooseleafTokens.contentSpacing)
        ) {
            item {
                SettingsSection(stringResource(R.string.settings_appearance_section)) {
                    ThemeModeDropdown(
                        selected = uiState.themeMode,
                        onChanged = viewModel::setThemeMode
                    )
                    SettingSlider(
                        label = stringResource(R.string.settings_font_size),
                        min = 14f,
                        max = 22f,
                        value = uiState.fontSize,
                        onChanged = viewModel::setFontSize
                    )
                    SettingSwitch(
                        label = stringResource(R.string.settings_reduced_motion),
                        checked = uiState.reducedMotion,
                        onCheckedChange = viewModel::setReducedMotion
                    )
                }
            }

            item {
                SettingsSection(stringResource(R.string.settings_ai_section)) {
                    SettingInfo(
                        label = stringResource(R.string.settings_ai_api_key),
                        value = if (uiState.isAiConfigured) {
                            stringResource(R.string.settings_ai_status_configured)
                        } else {
                            stringResource(R.string.settings_ai_status_missing)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.aiApiKey,
                        onValueChange = viewModel::setAiApiKey,
                        label = { Text(stringResource(R.string.settings_ai_api_key)) },
                        placeholder = {
                            Text(stringResource(R.string.settings_ai_api_key_placeholder))
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.aiBaseUrl,
                        onValueChange = viewModel::setAiBaseUrl,
                        label = { Text(stringResource(R.string.settings_ai_base_url)) },
                        placeholder = {
                            Text(stringResource(R.string.settings_ai_base_url_placeholder))
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AiModelDropdown(
                        selected = uiState.aiModel,
                        availableModels = uiState.availableAiModels,
                        onChanged = viewModel::setAiModel
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AiConnectivityRow(
                        status = uiState.aiConnectivityStatus,
                        errorText = uiState.aiConnectivityError,
                        onTest = viewModel::testAiConnectivity
                    )
                }
            }

            item {
                SettingsSection(stringResource(R.string.settings_about_section)) {
                    SettingInfo(
                        label = stringResource(R.string.settings_version),
                        value = "1.0.2-beta"
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(LooseleafTokens.contentSpacing)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeModeDropdown(
    selected: DarkMode,
    onChanged: (DarkMode) -> Unit
) {
    val options = listOf(
        DarkMode.AUTO to stringResource(R.string.settings_theme_auto),
        DarkMode.LIGHT to stringResource(R.string.settings_theme_light),
        DarkMode.DARK to stringResource(R.string.settings_theme_dark)
    )
    val selectedLabel = options.first { it.first == selected }.second
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = stringResource(R.string.settings_theme_mode),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (mode, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onChanged(mode)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiModelDropdown(
    selected: String,
    availableModels: List<String>,
    onChanged: (String) -> Unit
) {
    val modelLabels = mapOf(
        "deepseek-v4-flash" to stringResource(R.string.ai_model_deepseek_v4_flash),
        "deepseek-v4-pro" to stringResource(R.string.ai_model_deepseek_v4_pro)
    )
    val displayModels = if (availableModels.isNotEmpty()) availableModels else AiSettingsDefaults.MODELS
    val selectedLabel = modelLabels[selected] ?: selected
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = stringResource(R.string.settings_ai_model),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                displayModels.forEach { model ->
                    DropdownMenuItem(
                        text = { Text(modelLabels[model] ?: model) },
                        onClick = {
                            onChanged(model)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingSlider(
    label: String,
    min: Float,
    max: Float,
    value: Float,
    onChanged: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Slider(
            value = value,
            onValueChange = onChanged,
            valueRange = min..max,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "${value.toInt()}${stringResource(R.string.settings_font_size_unit)}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SettingInfo(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun AiConnectivityRow(
    status: AiConnectivityStatus,
    errorText: String?,
    onTest: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onTest,
            enabled = status != AiConnectivityStatus.TESTING
        ) {
            if (status == AiConnectivityStatus.TESTING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(ctx.getString(R.string.settings_ai_test_connectivity))
        }
        when (status) {
            AiConnectivityStatus.SUCCESS -> Text(
                ctx.getString(R.string.settings_ai_connectivity_success),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
            AiConnectivityStatus.ERROR -> Column(horizontalAlignment = Alignment.End) {
                Text(
                    ctx.getString(R.string.settings_ai_connectivity_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                if (!errorText.isNullOrBlank()) {
                    Text(
                        errorText,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }
            else -> { /* IDLE or TESTING — no extra text */ }
        }
    }
}
