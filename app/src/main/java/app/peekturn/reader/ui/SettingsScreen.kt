package app.peekturn.reader.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.peekturn.reader.R
import app.peekturn.reader.learning.ExplanationLanguage
import app.peekturn.reader.learning.defaultExplanationPrompt
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.LlmProfile
import app.peekturn.reader.model.ModelConfig
import app.peekturn.reader.model.SentenceSpeechProvider
import app.peekturn.reader.speech.AUDIO_SOURCE_NOTICE
import app.peekturn.reader.speech.PronunciationPlayer
import app.peekturn.reader.speech.SpeechReport
import app.peekturn.reader.speech.SpeechState
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSave: ((AppSettings) -> AppSettings) -> Unit,
    onTestConnection: suspend (ModelConfig) -> Result<String>,
    speech: PronunciationPlayer,
    onExplanationCacheBytes: suspend () -> Long,
    onClearExplanationCache: suspend () -> Unit,
    onNarrationCacheBytes: suspend () -> Long,
    onClearNarrationCache: suspend () -> Unit,
    onDeveloperLogExport: suspend () -> String,
    onDeveloperLogClear: suspend () -> Unit,
    developerLogUpdates: kotlinx.coroutines.flow.StateFlow<Long>,
    floatingLookupActive: Boolean,
    onFloatingLookup: () -> Unit,
    openModelSettings: Boolean = false,
    onModelSettingsOpened: () -> Unit = {}
) {
    var editingProfile by remember { mutableStateOf<LlmProfile?>(null) }
    var addingProfile by remember { mutableStateOf(false) }
    var deletingProfile by remember { mutableStateOf<LlmProfile?>(null) }
    var pronunciationOpen by rememberSaveable { mutableStateOf(false) }
    var floatingLookupConsent by remember { mutableStateOf(false) }
    var explanationCacheOpen by rememberSaveable { mutableStateOf(false) }
    var narrationCacheOpen by rememberSaveable { mutableStateOf(false) }
    var developerLogsOpen by rememberSaveable { mutableStateOf(false) }
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
    var customPromptOpen by rememberSaveable { mutableStateOf(false) }
    val unnamedProfile = stringResource(R.string.settings_unnamed_profile)
    val glass = LocalLiquidGlass.current
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    LaunchedEffect(openModelSettings, settings.activeProfileId) {
        if (openModelSettings) {
            val profile = settings.profiles.firstOrNull { it.id == settings.activeProfileId }
            addingProfile = profile == null
            editingProfile = profile ?: LlmProfile(UUID.randomUUID().toString(), ModelConfig(name = ""))
            onModelSettingsOpened()
        }
    }
    val playback by speech.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(speech, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) speech.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); speech.stop() }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .widthIn(max = 640.dp)
            .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Text(
            stringResource(R.string.settings_interface_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsGroup {
            AppearancePreference(settings.appTheme) { value -> onSave { latest -> latest.copy(appTheme = value) } }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
            LanguagePreference(settings.uiLanguage) { value -> onSave { latest -> latest.copy(uiLanguage = value) } }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.design_lookup_group),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsGroup {
            SettingsDisclosure(
                stringResource(R.string.floating_lookup_title),
                stringResource(if (floatingLookupActive) R.string.floating_lookup_on else R.string.floating_lookup_off),
                icon = PeekturnIcons.FloatingLens,
                trailing = {
                    SettingsStatusPill(
                        active = floatingLookupActive,
                        label = stringResource(
                            if (floatingLookupActive) R.string.floating_lookup_status_on
                            else R.string.floating_lookup_status_off
                        )
                    )
                },
                onClick = { if (floatingLookupActive) onFloatingLookup() else floatingLookupConsent = true }
            )
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
            SettingsDisclosure(
                stringResource(R.string.settings_pronunciation),
                stringResource(if (settings.accent == "US") R.string.settings_us_english else R.string.settings_uk_english),
                icon = PeekturnIcons.Headphones
            ) { pronunciationOpen = true }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_ai_profiles), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(
                onClick = {
                    addingProfile = true
                    editingProfile = LlmProfile(UUID.randomUUID().toString(), ModelConfig(name = ""))
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(PeekturnIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.settings_add))
            }
        }
        if (settings.profiles.isNotEmpty()) {
            SettingsGroup(Modifier.selectableGroup()) {
                settings.profiles.forEachIndexed { index, profile ->
                    ProfilePreference(
                        title = profile.config.name.ifBlank { unnamedProfile },
                        subtitle = listOfNotNull(
                            profile.config.model.takeIf { it.isNotBlank() },
                            if (profile.config.apiKey.isBlank()) stringResource(R.string.settings_not_configured) else null
                        ).joinToString(" · "),
                        selected = profile.id == settings.activeProfileId,
                        onSelect = {
                            onSave { latest ->
                                if (latest.profiles.any { it.id == profile.id }) latest.copy(activeProfileId = profile.id) else latest
                            }
                        },
                        onEdit = { addingProfile = false; editingProfile = profile },
                        onDelete = { deletingProfile = profile }
                    )
                    if (index < settings.profiles.lastIndex) {
                        HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.design_storage_group),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsGroup {
            SettingsDisclosure(
                stringResource(R.string.settings_explanation_cache),
                stringResource(R.string.settings_explanation_cache_summary),
                icon = PeekturnIcons.Storage
            ) { explanationCacheOpen = true }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
            SettingsDisclosure(
                stringResource(R.string.settings_narration_cache),
                stringResource(R.string.settings_narration_cache_summary),
                icon = PeekturnIcons.Audio
            ) { narrationCacheOpen = true }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
            SettingsDisclosure(
                stringResource(R.string.developer_logs_title),
                stringResource(R.string.developer_logs_summary),
                icon = PeekturnIcons.Diagnostics
            ) { developerLogsOpen = true }
        }
        Spacer(Modifier.height(12.dp))
        SettingsGroup {
            AdvancedSection(
                expanded = advancedOpen,
                hasCustomEn = settings.customExplanationPromptEn.isNotBlank(),
                hasCustomZh = settings.customExplanationPromptZh.isNotBlank(),
                onToggle = { advancedOpen = !advancedOpen },
                onOpenCustomPrompt = { customPromptOpen = true }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_reading_location),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
    }
    if (floatingLookupConsent) {
        val needsOverlayPermission = !Settings.canDrawOverlays(LocalContext.current)
        AlertDialog(
            onDismissRequest = { floatingLookupConsent = false },
            shape = MaterialTheme.shapes.large,
            containerColor = glass.glassFillStrong,
            title = { Text(stringResource(R.string.floating_lookup_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (needsOverlayPermission) Text(stringResource(R.string.floating_lookup_overlay_steps))
                    Text(stringResource(R.string.floating_lookup_consent))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    floatingLookupConsent = false
                    onFloatingLookup()
                }) { Text(stringResource(R.string.floating_lookup_start)) }
            },
            dismissButton = {
                TextButton(onClick = { floatingLookupConsent = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        )
    }
    if (pronunciationOpen) {
        Dialog(onDismissRequest = { pronunciationOpen = false }) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                modal = true,
                elevation = 8.dp
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PronunciationSection(settings, playback, speech, onSave)
                    TextButton(onClick = { pronunciationOpen = false }, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.shell_close))
                    }
                }
            }
        }
    }
    if (explanationCacheOpen) {
        ExplanationCacheDialog(
            onLoadBytes = onExplanationCacheBytes,
            onClear = onClearExplanationCache,
            onDismiss = { explanationCacheOpen = false }
        )
    }
    if (narrationCacheOpen) {
        NarrationCacheDialog(
            onLoadBytes = onNarrationCacheBytes,
            onClear = onClearNarrationCache,
            onDismiss = { narrationCacheOpen = false }
        )
    }
    if (developerLogsOpen) {
        DeveloperLogDialog(
            onExport = onDeveloperLogExport,
            onClear = onDeveloperLogClear,
            updates = developerLogUpdates,
            onDismiss = { developerLogsOpen = false }
        )
    }
    if (customPromptOpen) {
        CustomSystemPromptDialog(
            initialEn = settings.customExplanationPromptEn,
            initialZh = settings.customExplanationPromptZh,
            onSave = { en, zh ->
                onSave { latest ->
                    latest.copy(
                        customExplanationPromptEn = en,
                        customExplanationPromptZh = zh
                    )
                }
                customPromptOpen = false
            },
            onRestoreDefault = { language ->
                onSave { latest ->
                    when (language) {
                        ExplanationLanguage.English -> latest.copy(customExplanationPromptEn = "")
                        ExplanationLanguage.Chinese -> latest.copy(customExplanationPromptZh = "")
                    }
                }
            },
            onDismiss = { customPromptOpen = false }
        )
    }
    editingProfile?.let { profile ->
        ModelConfigurationDialog(
            initial = profile.config,
            onDismiss = { editingProfile = null },
            onSave = { config ->
                val isNew = addingProfile
                onSave { latest ->
                    if (isNew) latest.copy(profiles = latest.profiles + profile.copy(config = config), activeProfileId = profile.id)
                    else latest.copy(profiles = latest.profiles.map { if (it.id == profile.id) it.copy(config = config) else it })
                }
                editingProfile = null
            },
            onTestConnection = onTestConnection
        )
    }
    deletingProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            shape = MaterialTheme.shapes.large,
            containerColor = glass.glassFillStrong,
            title = { Text(stringResource(R.string.settings_delete_profile_title, profile.config.name.ifBlank { unnamedProfile })) },
            confirmButton = {
                TextButton(onClick = {
                    onSave { latest -> latest.copy(profiles = latest.profiles.filterNot { it.id == profile.id }) }
                    deletingProfile = null
                }) { Text(stringResource(R.string.settings_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) { Text(stringResource(R.string.settings_cancel)) }
            }
        )
    }
}

@Composable
private fun AdvancedSection(
    expanded: Boolean,
    hasCustomEn: Boolean,
    hasCustomZh: Boolean,
    onToggle: () -> Unit,
    onOpenCustomPrompt: () -> Unit
) {
    val customStatus = when {
        hasCustomEn && hasCustomZh -> stringResource(R.string.settings_custom_prompt_custom_langs, "EN, ZH")
        hasCustomEn -> stringResource(R.string.settings_custom_prompt_custom_langs, "EN")
        hasCustomZh -> stringResource(R.string.settings_custom_prompt_custom_langs, "ZH")
        else -> stringResource(R.string.settings_custom_prompt_default)
    }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .heightIn(min = 64.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassIconBadge(icon = PeekturnIcons.Sliders)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.settings_advanced), style = MaterialTheme.typography.titleMedium)
                if (!expanded) {
                    Text(
                        stringResource(R.string.settings_custom_prompt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                if (expanded) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
        if (expanded) {
            HorizontalDivider(
                Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(LocalLiquidGlass.current.glassFillSubtle)
                    .clickable(role = Role.Button, onClick = onOpenCustomPrompt)
                    .heightIn(min = 60.dp)
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.settings_custom_prompt),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.width(10.dp))
                SettingsStatusPill(
                    active = hasCustomEn || hasCustomZh,
                    label = customStatus
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    PeekturnIcons.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomSystemPromptDialog(
    initialEn: String,
    initialZh: String,
    onSave: (en: String, zh: String) -> Unit,
    onRestoreDefault: (ExplanationLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultEn = remember { defaultExplanationPrompt(ExplanationLanguage.English) }
    val defaultZh = remember { defaultExplanationPrompt(ExplanationLanguage.Chinese) }
    var selectedLanguage by rememberSaveable { mutableStateOf(ExplanationLanguage.English) }
    var enDraft by rememberSaveable(initialEn) { mutableStateOf(initialEn.ifBlank { defaultEn }) }
    var zhDraft by rememberSaveable(initialZh) { mutableStateOf(initialZh.ifBlank { defaultZh }) }

    val activeDefault = if (selectedLanguage == ExplanationLanguage.English) defaultEn else defaultZh
    val activeDraft = if (selectedLanguage == ExplanationLanguage.English) enDraft else zhDraft
    val activeSaved = if (selectedLanguage == ExplanationLanguage.English) initialEn else initialZh
    val isActiveCustom = activeDraft.trim().let { it.isNotEmpty() && it != activeDefault.trim() }
    val canRestore = activeSaved.isNotBlank() || isActiveCustom

    fun normalize(draft: String, fallback: String): String {
        val trimmed = draft.trim()
        return if (trimmed.isEmpty() || trimmed == fallback.trim()) "" else trimmed
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        LiquidGlassCard(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .imePadding()
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(24.dp),
            modal = true,
            elevation = 8.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_custom_prompt),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge
                    )
                    SettingsStatusPill(
                        active = isActiveCustom,
                        label = stringResource(
                            if (isActiveCustom) R.string.settings_custom_prompt_custom
                            else R.string.settings_custom_prompt_default
                        )
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        ExplanationLanguage.English to R.string.settings_custom_prompt_en,
                        ExplanationLanguage.Chinese to R.string.settings_custom_prompt_zh
                    ).forEach { (language, labelRes) ->
                        FilterChip(
                            selected = selectedLanguage == language,
                            onClick = { selectedLanguage = language },
                            label = { Text(stringResource(labelRes), maxLines = 1) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = activeDraft,
                    onValueChange = { updated ->
                        if (selectedLanguage == ExplanationLanguage.English) enDraft = updated
                        else zhDraft = updated
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = {
                            if (selectedLanguage == ExplanationLanguage.English) enDraft = defaultEn
                            else zhDraft = defaultZh
                            onRestoreDefault(selectedLanguage)
                        },
                        enabled = canRestore,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.settings_custom_prompt_restore_default))
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.settings_cancel))
                    }
                    Button(
                        onClick = {
                            onSave(
                                normalize(enDraft, defaultEn),
                                normalize(zhDraft, defaultZh)
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.settings_custom_prompt_save))
                    }
                }
            }
        }
    }
}

/**
 * Translucent Liquid Glass group carrying related settings rows on one shared rounded surface,
 * with delicate specular rim borders and soft inset dividers.
 */
@Composable
private fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(20.dp), strong = false, elevation = 3.dp),
        content = content
    )
}

@Composable
private fun ExplanationCacheDialog(
    onLoadBytes: suspend () -> Long,
    onClear: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var bytes by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { bytes = runCatching { onLoadBytes() }.getOrNull() }
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            modal = true,
            elevation = 8.dp
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.settings_explanation_cache), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.settings_explanation_cache_detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(
                        R.string.settings_explanation_cache_usage,
                        bytes?.let { android.text.format.Formatter.formatShortFileSize(context, it) }
                            ?: stringResource(R.string.settings_explanation_cache_calculating)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (cleared) {
                    Text(
                        stringResource(R.string.settings_explanation_cache_cleared),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = {
                        clearing = true
                        cleared = false
                        scope.launch {
                            try {
                                onClear()
                                bytes = 0L
                                cleared = true
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                // A failed delete leaves the existing entries visible; keep the button usable.
                            } finally {
                                clearing = false
                            }
                        }
                    },
                    enabled = !clearing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    if (clearing) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.settings_explanation_cache_clear))
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.shell_close))
                }
            }
        }
    }
}

@Composable
private fun NarrationCacheDialog(
    onLoadBytes: suspend () -> Long,
    onClear: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var bytes by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { bytes = runCatching { onLoadBytes() }.getOrNull() }
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            modal = true,
            elevation = 8.dp
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.settings_narration_cache), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.settings_narration_cache_detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(
                        R.string.settings_narration_cache_usage,
                        bytes?.let { android.text.format.Formatter.formatShortFileSize(context, it) }
                            ?: stringResource(R.string.settings_narration_cache_calculating)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (cleared) {
                    Text(
                        stringResource(R.string.settings_narration_cache_cleared),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = {
                        clearing = true
                        cleared = false
                        scope.launch {
                            try {
                                onClear()
                                bytes = 0L
                                cleared = true
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                // A failed clear leaves the existing entries visible; keep the button usable.
                            } finally {
                                clearing = false
                            }
                        }
                    },
                    enabled = !clearing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    if (clearing) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.settings_narration_cache_clear))
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.shell_close))
                }
            }
        }
    }
}

/**
 * The copied report is exactly what [onExport] returned for this opening: refreshed on demand,
 * never a stale placeholder. The text scrolls and stays selectable while Copy and Close remain
 * pinned below it, so a narrow screen or large font cannot hide the action.
 */
@Composable
private fun DeveloperLogDialog(
    onExport: suspend () -> String,
    onClear: suspend () -> Unit,
    updates: kotlinx.coroutines.flow.StateFlow<Long>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipLabel = stringResource(R.string.developer_logs_clip_label)
    val clearButtonLabel = stringResource(R.string.developer_logs_clear)
    val clearSuccessLabel = stringResource(R.string.developer_logs_cleared)
    val clearErrorLabel = stringResource(R.string.developer_logs_clear_error)
    var report by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    var copyFailed by remember { mutableStateOf(false) }
    var copying by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    var clearFailed by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    LaunchedEffect(attempt, updates) {
        updates.collect {
            if (report != null) delay(500L)
            loading = report == null
            try {
                val exported = onExport()
                report = exported
                failed = exported.isBlank()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                loading = false
            }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        LiquidGlassCard(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(0.94f).fillMaxHeight(0.86f),
            shape = RoundedCornerShape(24.dp),
            modal = true,
            elevation = 8.dp
        ) {
            Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.developer_logs_title), style = MaterialTheme.typography.titleLarge)
                Surface(
                    Modifier.weight(1f).fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                        when {
                            loading -> Column(
                                Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                                Text(
                                    stringResource(R.string.developer_logs_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            failed -> Text(
                                stringResource(R.string.developer_logs_error),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            else -> SelectionContainer {
                                Text(
                                    report.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (copied) {
                    Text(
                        stringResource(R.string.developer_logs_copied),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (copyFailed) {
                    Text(
                        stringResource(R.string.developer_logs_copy_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (cleared) {
                    Text(
                        clearSuccessLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (clearFailed) {
                    Text(
                        clearErrorLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                clearing = true
                                cleared = false
                                clearFailed = false
                                try {
                                    onClear()
                                    report = onExport()
                                    cleared = true
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    clearFailed = true
                                } finally {
                                    clearing = false
                                }
                            }
                        },
                        enabled = !clearing,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(clearButtonLabel)
                    }
                    if (failed) {
                        TextButton(onClick = { attempt++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.developer_logs_retry))
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.shell_close))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                copying = true
                                copied = false
                                copyFailed = false
                                try {
                                    val exported = onExport()
                                    check(exported.isNotBlank())
                                    val clipboard = checkNotNull(context.getSystemService(ClipboardManager::class.java))
                                    clipboard.setPrimaryClip(ClipData.newPlainText(clipLabel, exported))
                                    report = exported
                                    copied = true
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    copyFailed = true
                                } finally {
                                    copying = false
                                }
                            }
                        },
                        enabled = !loading && !copying && !failed && !report.isNullOrBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.developer_logs_copy))
                    }
                }
            }
        }
    }
}

private const val PREVIEW_WORD = "hello"
private const val PREVIEW_SENTENCE = "A little further, one page at a time."

/** The one shared source for phrases, examples, previews and narration; a word keeps its own route. */
private val sentenceProviderChoices = listOf(
    Triple(SentenceSpeechProvider.MICROSOFT, R.string.settings_source_microsoft, R.string.settings_source_microsoft_detail),
    Triple(SentenceSpeechProvider.BAIDU, R.string.settings_source_baidu, R.string.settings_source_baidu_detail),
    Triple(SentenceSpeechProvider.ANDROID, R.string.settings_source_android, R.string.settings_source_android_detail)
)

/**
 * Concise controls first (toggle, accent, word/sentence previews); the source explanation and the
 * system speech entry point stay one tap away. Failures are never hidden inside the expansion.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PronunciationSection(
    settings: AppSettings,
    playback: SpeechState,
    speech: PronunciationPlayer,
    onSave: ((AppSettings) -> AppSettings) -> Unit
) {
    var details by rememberSaveable { mutableStateOf(false) }
    val wordPreview = playback.playing && playback.text == PREVIEW_WORD
    val sentencePreview = playback.playing && playback.text == PREVIEW_SENTENCE
    val previewMinWidth = 120.dp * LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings_pronunciation), style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("US", "UK").forEach { accent ->
                FilterChip(
                    selected = settings.accent == accent,
                    onClick = {
                        speech.stop()
                        onSave { latest -> latest.copy(accent = accent) }
                    },
                    label = { Text(stringResource(if (accent == "US") R.string.settings_us_english else R.string.settings_uk_english)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }
        }
        Text(stringResource(R.string.settings_sentence_source), style = MaterialTheme.typography.titleSmall)
        Column(Modifier.fillMaxWidth().selectableGroup()) {
            sentenceProviderChoices.forEach { (provider, label, detail) ->
                SentenceProviderChoice(
                    label = stringResource(label),
                    detail = stringResource(detail),
                    selected = settings.sentenceSpeechProvider == provider
                ) {
                    speech.stop()
                    onSave { latest -> latest.copy(sentenceSpeechProvider = provider) }
                }
            }
        }
        if (settings.sentenceSpeechProvider == SentenceSpeechProvider.ANDROID) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.settings_source_android_system_voice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { speech.openSystemSettings() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.settings_system_speech_settings))
                }
            }
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PreviewAction(stringResource(R.string.settings_word), wordPreview, Modifier.widthIn(min = previewMinWidth).weight(1f)) {
                if (wordPreview) speech.stop() else speech.speakWord(PREVIEW_WORD, settings.accent)
            }
            PreviewAction(stringResource(R.string.settings_sentence), sentencePreview, Modifier.widthIn(min = previewMinWidth).weight(1f)) {
                if (sentencePreview) speech.stop()
                else speech.speakExample(PREVIEW_SENTENCE, settings.accent, settings.sentenceSpeechProvider)
            }
        }
        playback.error?.let { message -> Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        playback.notice?.let { message -> Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
        playback.diagnostic?.let { report -> SpeechReport(report) }
        playback.credit?.let { AudioAttribution(it) }
        TextButton(onClick = { details = !details }, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(if (details) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (details) R.string.settings_hide_audio_details else R.string.settings_audio_details))
        }
        if (details) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(AUDIO_SOURCE_NOTICE),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { speech.openSystemSettings() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (playback.error != null) R.string.settings_install_voice else R.string.settings_system_speech_settings))
                }
            }
        }
    }
}

@Composable
private fun SentenceProviderChoice(
    label: String,
    detail: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PreviewAction(label: String, playing: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            if (playing) PeekturnIcons.Stop else PeekturnIcons.Speaker,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(if (playing) stringResource(R.string.settings_stop) else label, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModelConfigurationDialog(
    initial: ModelConfig,
    onDismiss: () -> Unit,
    onSave: (ModelConfig) -> Unit,
    onTestConnection: suspend (ModelConfig) -> Result<String>
) {
    // Never save credentials in instance-state bundles or display them in provider errors.
    var draft by remember(initial) { mutableStateOf(initial) }
    var temperatureDraft by remember(initial) { mutableStateOf(initial.temperature.toString()) }
    var advancedOpen by remember(initial) {
        mutableStateOf(
            initial.name.isBlank() || initial.endpoint.isBlank() || initial.model.isBlank() ||
                !ModelConfig.validTemperature(initial.temperature)
        )
    }
    var testing by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var testFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val temperature = temperatureDraft.trim().replace(',', '.').toDoubleOrNull()?.takeIf { ModelConfig.validTemperature(it) }
    val canSave = temperature != null && draft.name.isNotBlank() && draft.endpoint.isNotBlank() && draft.model.isNotBlank()
    val ready = canSave && draft.apiKey.isNotBlank()
    fun update(config: ModelConfig) { draft = config; resultMessage = null }
    fun updateTemperature(text: String) { temperatureDraft = text; resultMessage = null }
    val failedMessage = stringResource(R.string.settings_connection_test_failed)
    val incompleteMessage = stringResource(R.string.settings_connection_test_incomplete)
    val advancedState = stringResource(if (advancedOpen) R.string.model_advanced_expanded else R.string.model_advanced_collapsed)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        LiquidGlassCard(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .imePadding()
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            modal = true,
            elevation = 8.dp
        ) {
            Column {
                Text(
                    stringResource(R.string.settings_ai_profile),
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.headlineMedium
                )
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            draft.name.ifBlank { stringResource(R.string.settings_unnamed_profile) },
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (draft.model.isNotBlank()) Text(draft.model, style = MaterialTheme.typography.bodyMedium)
                        if (draft.endpoint.isNotBlank()) Text(
                            stringResource(R.string.model_endpoint_summary, draft.endpoint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        draft.apiKey,
                        { update(draft.copy(apiKey = it)) },
                        label = { Text(stringResource(R.string.settings_api_key)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !testing,
                        shape = RoundedCornerShape(14.dp),
                        supportingText = { Text(stringResource(R.string.model_key_help)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)
                    )
                    TextButton(
                        onClick = { advancedOpen = !advancedOpen },
                        enabled = !testing,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { stateDescription = advancedState },
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.model_advanced_settings),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.model_advanced_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(if (advancedOpen) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown, contentDescription = null)
                    }
                    if (advancedOpen) {
                        Text(
                            stringResource(R.string.model_compatible_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            draft.name,
                            { update(draft.copy(name = it)) },
                            label = { Text(stringResource(R.string.settings_profile_name)) },
                            supportingText = { Text(stringResource(R.string.model_name_help)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !testing,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            draft.endpoint,
                            { update(draft.copy(endpoint = it)) },
                            label = { Text(stringResource(R.string.settings_base_url)) },
                            supportingText = { Text(stringResource(R.string.model_endpoint_help)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !testing,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                                keyboardType = KeyboardType.Uri
                            )
                        )
                        OutlinedTextField(
                            draft.model,
                            { update(draft.copy(model = it)) },
                            label = { Text(stringResource(R.string.settings_model_identifier)) },
                            supportingText = { Text(stringResource(R.string.model_identifier_help)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !testing,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                                keyboardType = KeyboardType.Ascii
                            )
                        )
                        OutlinedTextField(
                            temperatureDraft,
                            { updateTemperature(it) },
                            label = { Text(stringResource(R.string.settings_temperature)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !testing,
                            shape = RoundedCornerShape(14.dp),
                            isError = temperature == null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        Text(
                            stringResource(R.string.settings_temperature_detail),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (temperature == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        stringResource(R.string.settings_test_charge_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val chosenTemperature = temperature ?: return@OutlinedButton
                            testing = true
                            resultMessage = null
                            val config = draft.copy(
                                temperature = chosenTemperature,
                                name = draft.name.trim(),
                                endpoint = draft.endpoint.trim(),
                                model = draft.model.trim()
                            )
                            scope.launch {
                                try {
                                    val result = onTestConnection(config)
                                    testFailed = result.isFailure
                                    val message = result.fold({ it }, { it.message ?: failedMessage })
                                    resultMessage = message.replace(config.apiKey, "[redacted]").take(1000)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    testFailed = true
                                    resultMessage = incompleteMessage
                                } finally {
                                    testing = false
                                }
                            }
                        },
                        enabled = ready && !testing,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        if (testing) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(if (testing) R.string.settings_testing_connection else R.string.settings_test_connection))
                    }
                    resultMessage?.let {
                        Text(it, color = if (testFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(4.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.settings_cancel))
                    }
                    Button(
                        onClick = {
                            val chosenTemperature = temperature ?: return@Button
                            onSave(
                                draft.copy(
                                    temperature = chosenTemperature,
                                    name = draft.name.trim(),
                                    endpoint = draft.endpoint.trim(),
                                    model = draft.model.trim()
                                )
                            )
                        },
                        enabled = canSave && !testing,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.settings_save_profile))
                    }
                }
            }
        }
    }
}
