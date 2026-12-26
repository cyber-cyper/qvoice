package com.riniso.qvoice.ui

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riniso.qvoice.R
import com.riniso.qvoice.download.DownloadPhase
import com.riniso.qvoice.download.PackItem
import com.riniso.qvoice.download.PackState
import com.riniso.qvoice.download.Problem
import com.riniso.qvoice.engine.SpeedEstimate
import com.riniso.qvoice.engine.SpeedTier
import com.riniso.qvoice.service.SpeechStats
import com.riniso.qvoice.service.TtsLocales
import com.riniso.qvoice.voices.ArchiveInstaller
import com.riniso.qvoice.voices.VoiceFamily
import com.riniso.qvoice.voices.VoiceManifest
import com.riniso.qvoice.voices.VoiceRelease
import java.util.Locale

/**
 * The voice library: voices on the phone (with Delete), voices to download
 * (with size, languages and licence), progress while downloading and
 * installing, and the questions asked before a download.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicesScreen(
    onBack: () -> Unit,
    languageFilter: String? = null,
    onClearLanguage: () -> Unit = {},
    vm: VoicesViewModel = viewModel(),
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val dialog by vm.dialog.collectAsStateWithLifecycle()
    var previewPackId by remember { mutableStateOf<String?>(null) }
    val previewState by vm.preview.state.collectAsStateWithLifecycle()
    val previewItem = items.firstOrNull { it.id == previewPackId && it.state is PackState.Installed }
    LaunchedEffect(previewItem) {
        if (previewItem == null) {
            vm.preview.stop()
            previewPackId = null
        } else {
            val active = vm.preview.state.value.choice
            if (active != null && previewItem.installed?.let { PreviewChoice.list(it).contains(active) } != true) vm.preview.stop()
        }
    }
    val free by vm.freeSpace.collectAsStateWithLifecycle()
    val speeds by vm.speeds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ENGLISH
    // Local controls are saveable but a new externally requested language starts a fresh search.
    var query by rememberSaveable(languageFilter) { mutableStateOf("") }
    var localLanguage by rememberSaveable(languageFilter) { mutableStateOf<String?>(null) }
    var status by rememberSaveable(languageFilter) { mutableStateOf(VoiceDiscovery.Status.ALL) }
    var fastOnly by rememberSaveable(languageFilter) { mutableStateOf(false) }
    var sort by rememberSaveable(languageFilter) { mutableStateOf(VoiceDiscovery.Sort.DEFAULT) }
    val language = languageFilter ?: localLanguage
    val entries = remember(items, speeds) {
        items.map { item ->
            val manifest = item.manifest
            VoiceDiscovery.Entry(
                id = item.id, name = manifest.displayName, languages = manifest.languages,
                searchFields = listOfNotNull(manifest.family.key, manifest.license.name, item.entry?.summary) +
                    manifest.speakers.flatMap { listOf(it.displayName, it.key) },
                installed = item.installed != null, downloadBytes = item.entry?.download?.size,
                speed = speeds[item.id]?.factor,
                basic = manifest.family == VoiceFamily.ESPEAK,
            )
        }
    }
    // Basic voices not yet added stay out of the unfiltered list (VoiceDiscovery.select);
    // the list says how many there are instead, and doesn't count them as hidden by filters.
    val hiddenBasic = remember(entries, query, language) {
        if (language == null && query.isBlank()) entries.count { it.basic && !it.installed } else 0
    }
    val visibleIds = remember(entries, query, language, status, fastOnly, sort, locale) {
        VoiceDiscovery.select(entries, query, language, status, fastOnly, sort, locale, SpeedEstimate.FAST_AT, SpeedEstimate.KEEPS_UP_AT).map { it.id }
    }
    val visible = remember(items, visibleIds) {
        val byId = items.associateBy { it.id }
        visibleIds.mapNotNull { byId[it] }
    }
    val clearFilters: () -> Unit = {
        query = ""
        localLanguage = null
        status = VoiceDiscovery.Status.ALL
        fastOnly = false
        sort = VoiceDiscovery.Sort.DEFAULT
        if (languageFilter != null) onClearLanguage()
    }
    val listState = rememberLazyListState()
    // A different request should start at the filter banner, not the old scroll position.
    LaunchedEffect(languageFilter) { listState.scrollToItem(0) }
    // Poll DownloadManager only while this screen is visible.
    LifecycleResumeEffect(Unit) {
        vm.startPolling()
        onPauseOrDispose { vm.stopPolling(); previewPackId = null }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.library_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        val installed = visible.filter { it.installed != null }
        val available = visible.filter { it.installed == null }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = readablePadding(padding, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (languageFilter != null) {
                    item {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    stringResource(R.string.library_language_filter, TtsLocales.localeFor(languageFilter).displayLanguage),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(stringResource(R.string.library_language_filter_detail), style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = onClearLanguage) {
                                    Text(stringResource(R.string.library_show_all))
                                }
                            }
                        }
                    }
                }
                item {
                    DiscoveryControls(
                        query = query, onQuery = { query = it.take(VoiceDiscovery.MAX_QUERY) },
                        status = status, onStatus = { status = it }, fastOnly = fastOnly,
                        onFastOnly = { fastOnly = it }, sort = sort, onSort = { sort = it },
                        language = localLanguage, entries = entries, locale = locale,
                        onLanguage = { localLanguage = it }, externalLanguage = languageFilter != null,
                        count = visible.size, total = items.size - hiddenBasic, onClear = clearFilters,
                    )
                }
                if (visible.isEmpty() && items.isNotEmpty()) {
                    item {
                        Text(stringResource(if (languageFilter != null && entries.none { VoiceLibraryLanguage.matches(languageFilter, it.languages) }) R.string.library_no_language_matches else R.string.library_discovery_empty), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                }
                if (free > 0) {
                    item {
                        Text(
                            stringResource(R.string.library_free_space, size(context, free)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (vm.catalogueStatus.unavailable) item { CatalogueUnreadableCard() }
                if (installed.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.library_installed_title)) }
                    items(installed, key = { it.id }) { item -> PackCard(item, speeds[item.id], vm, onPreview = { previewPackId = item.id }) }
                }
                if (available.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.library_available_title)) }
                    items(available, key = { it.id }) { item -> PackCard(item, speeds[item.id], vm, onPreview = { previewPackId = item.id }) }
                }
                if (hiddenBasic > 0 && status != VoiceDiscovery.Status.INSTALLED) {
                    item {
                        Text(
                            pluralStringResource(R.plurals.library_basic_hint, hiddenBasic, hiddenBasic),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    previewItem?.installed?.let { voice ->
        InstalledPreviewDialog(voice.manifest.displayName, remember(voice) { PreviewChoice.list(voice) },
            previewState, vm.preview::start, vm.preview::stop,
            onClose = { vm.preview.stop(); previewPackId = null })
    }
    dialog?.let { VoicesDialogs(it, vm) }
}

/**
 * Shown only when the voice list bundled in the APK can't be read (slice 33).
 * A card stating the catalogue's version, pack count and "online refresh not
 * available" (slice 31B4B2) was removed: it described internals, not anything
 * a user can act on, and pushed the voices down. The remote-catalogue code
 * stays dormant (docs/ARCHITECTURE.md, D-060).
 */
@Composable
private fun CatalogueUnreadableCard() {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.library_catalogue_status_title),
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.library_catalogue_unavailable), color = MaterialTheme.colorScheme.error)
            Text(stringResource(R.string.library_catalogue_recovery), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Controls affect the displayed list only; no downloads or voice settings are changed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoveryControls(
    query: String, onQuery: (String) -> Unit,
    status: VoiceDiscovery.Status, onStatus: (VoiceDiscovery.Status) -> Unit,
    fastOnly: Boolean, onFastOnly: (Boolean) -> Unit,
    sort: VoiceDiscovery.Sort, onSort: (VoiceDiscovery.Sort) -> Unit,
    language: String?, entries: List<VoiceDiscovery.Entry>, locale: Locale, onLanguage: (String?) -> Unit,
    externalLanguage: Boolean, count: Int, total: Int, onClear: () -> Unit,
) {
    var choosingLanguage by remember { mutableStateOf(false) }
    var choosingSort by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = query, onValueChange = onQuery, singleLine = true,
            label = { Text(stringResource(R.string.library_search)) },
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceDiscovery.Status.entries.forEach { option ->
                FilterChip(selected = status == option, onClick = { onStatus(option) }, label = {
                    Text(stringResource(when (option) {
                        VoiceDiscovery.Status.ALL -> R.string.library_filter_all
                        VoiceDiscovery.Status.INSTALLED -> R.string.library_filter_installed
                        VoiceDiscovery.Status.AVAILABLE -> R.string.library_filter_available
                    }))
                })
            }
            FilterChip(selected = fastOnly, onClick = { onFastOnly(!fastOnly) }, label = {
                Text(stringResource(R.string.library_filter_fast))
            })
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!externalLanguage) {
                OutlinedButton(onClick = { choosingLanguage = true }) {
                    Text(language?.let { VoiceDiscovery.languageLabel(it, locale) } ?: stringResource(R.string.library_filter_languages))
                }
            }
            OutlinedButton(onClick = { choosingSort = true }) {
                Text(stringResource(R.string.library_sort_label, discoverySortLabel(sort)))
            }
            TextButton(onClick = onClear) { Text(stringResource(R.string.library_clear_filters)) }
        }
        Text(stringResource(R.string.library_discovery_count, count, total), style = MaterialTheme.typography.bodySmall)
        if (fastOnly) Text(stringResource(R.string.library_filter_fast_detail), style = MaterialTheme.typography.bodySmall)
    }
    if (choosingLanguage && !externalLanguage) {
        LanguagePicker(
            entries = entries, selected = language, locale = locale,
            onPick = { onLanguage(it); choosingLanguage = false },
            onDismiss = { choosingLanguage = false },
        )
    }
    if (choosingSort) {
        AlertDialog(
            onDismissRequest = { choosingSort = false },
            title = { Text(stringResource(R.string.library_sort_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    VoiceDiscovery.Sort.entries.forEach { option ->
                        FilterChip(selected = sort == option,
                            onClick = { onSort(option); choosingSort = false },
                            label = { Text(discoverySortLabel(option)) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosingSort = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun discoverySortLabel(sort: VoiceDiscovery.Sort): String = stringResource(when (sort) {
    VoiceDiscovery.Sort.DEFAULT -> R.string.library_sort_default
    VoiceDiscovery.Sort.NAME -> R.string.library_sort_name
    VoiceDiscovery.Sort.DOWNLOAD_SIZE -> R.string.library_sort_size
    VoiceDiscovery.Sort.SPEED -> R.string.library_sort_speed
})

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
}

@Composable
private fun PackCard(item: PackItem, speed: SpeedEstimate?, vm: VoicesViewModel, onPreview: () -> Unit) {
    val context = LocalContext.current
    val m = item.manifest
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(m.displayName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            // New voices still being checked by native speakers (D-069): said
            // plainly, so a wrong word reads as "tell us", not as a broken app.
            if (VoiceRelease.isPreview(m)) {
                Text(stringResource(R.string.pack_preview), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary)
            }
            val voices = m.speakers.size.coerceAtLeast(1)
            Text(
                pluralStringResource(R.plurals.pack_voice_count, voices, voices) + " · " + languageSummary(m),
                style = MaterialTheme.typography.bodyMedium,
            )
            item.entry?.summary?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            val basic = m.family == VoiceFamily.ESPEAK
            val sizes = when {
                // Nothing to download, and its two small files aren't worth a size.
                basic -> if (item.installed == null) stringResource(R.string.pack_basic_no_download) else null
                item.installed != null && item.entry != null && item.state !is PackState.Installed ->
                    stringResource(R.string.pack_sizes_download, size(context, item.entry.download.size), size(context, item.entry.installedSize))
                item.installed != null -> item.entry?.let { stringResource(R.string.pack_size_installed, size(context, it.installedSize)) }
                item.entry != null ->
                    stringResource(R.string.pack_sizes_download, size(context, item.entry.download.size), size(context, item.entry.installedSize))
                else -> null
            }
            sizes?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Not for a Basic voice: eSpeak NG is instant on any phone, and its
            // hint times this phone's speed came out as "about 170x real time"
            // (owner's check, slice 51), a number that means nothing to anyone.
            if (!basic) speed?.let { SpeedLine(it) }
            PackStateRow(item, vm)
            // Not-installed packs used to say "No verified pre-download sample"
            // (slice 31C2): a line on every card about a feature that doesn't
            // exist yet. Removed in slice 33; samples before download are on
            // the roadmap ("Later").
            if (item.state is PackState.Installed && item.installed != null) {
                OutlinedButton(onClick = onPreview) { Text(stringResource(R.string.preview_open)) }
            }
            TextButton(onClick = { vm.onShowLicence(item) }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                Text(stringResource(R.string.action_licence, m.license.name))
            }
        }
    }
}

/**
 * "Fast on this phone · 2.8× real time" — measured once the voice has spoken
 * here, "Expected to…" before (predicted from the built-in voice's speed).
 */
@Composable
private fun SpeedLine(speed: SpeedEstimate) {
    val factor = SpeechStats.formatFactor(speed.factor)
    val (text, color) = when (speed.tier) {
        SpeedTier.FAST -> stringResource(
            if (speed.measured) R.string.speed_fast_measured else R.string.speed_fast_expected,
            factor,
        ) to MaterialTheme.colorScheme.primary
        SpeedTier.KEEPS_UP -> stringResource(
            if (speed.measured) R.string.speed_keeps_up_measured else R.string.speed_keeps_up_expected,
            factor,
        ) to MaterialTheme.colorScheme.onSurfaceVariant
        SpeedTier.SLOW -> stringResource(
            if (speed.measured) R.string.speed_slow_measured else R.string.speed_slow_expected,
            factor,
        ) to MaterialTheme.colorScheme.error
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackStateRow(item: PackItem, vm: VoicesViewModel) {
    val context = LocalContext.current
    when (val state = item.state) {
        PackState.Available -> Button(onClick = { vm.onDownload(item) }) {
            // A Basic voice is added on the spot (D-070), not downloaded.
            Text(stringResource(if (item.manifest.family == VoiceFamily.ESPEAK) R.string.action_add_basic else R.string.action_download))
        }

        is PackState.Downloading -> {
            if (state.phase == DownloadPhase.RUNNING && state.total > 0) {
                LinearProgressIndicator(
                    progress = { (state.downloaded.toDouble() / state.total).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            val label = when (state.phase) {
                DownloadPhase.QUEUED -> stringResource(R.string.state_queued)
                DownloadPhase.WAITING_FOR_NETWORK -> stringResource(R.string.state_waiting_network)
                DownloadPhase.WAITING_FOR_WIFI -> stringResource(R.string.state_waiting_wifi)
                DownloadPhase.RETRYING -> stringResource(R.string.state_retrying)
                else -> stringResource(R.string.state_downloading, size(context, state.downloaded), size(context, state.total))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.onCancel(item) }) { Text(stringResource(R.string.action_cancel)) }
            }
        }

        PackState.WaitingToInstall -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.state_waiting_install), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.onCancel(item) }) { Text(stringResource(R.string.action_cancel)) }
            }
        }

        is PackState.Installing -> {
            // Can't be cancelled: it is short, and stopping mid-way gains nothing.
            LinearProgressIndicator(progress = { state.fraction }, modifier = Modifier.fillMaxWidth())
            Text(
                if (state.phase == ArchiveInstaller.Phase.VERIFYING) {
                    stringResource(R.string.state_verifying)
                } else {
                    stringResource(R.string.state_installing, (state.fraction * 100).toInt())
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }

        is PackState.Installed -> Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(
                    when {
                        item.bundled -> R.string.pack_built_in
                        state.updateAvailable -> R.string.pack_update_available
                        else -> R.string.pack_installed
                    },
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (state.updateAvailable || !item.bundled) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (state.updateAvailable) {
                        Button(onClick = { vm.onDownload(item) }) { Text(stringResource(R.string.action_update)) }
                    }
                    if (!item.bundled) {
                        OutlinedButton(onClick = { vm.onDelete(item) }) { Text(stringResource(R.string.action_delete)) }
                    }
                }
            }
        }

        is PackState.Failed -> {
            Text(problemText(state.problem), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (item.entry != null) {
                    Button(onClick = { vm.onDownload(item) }) { Text(stringResource(R.string.action_retry)) }
                }
                TextButton(onClick = { vm.onDismissProblem(item) }) { Text(stringResource(R.string.action_dismiss)) }
            }
        }

        PackState.Deleting -> {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.state_deleting), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun VoicesDialogs(dialog: VoicesDialog, vm: VoicesViewModel) {
    val context = LocalContext.current
    when (dialog) {
        is VoicesDialog.SlowVoice -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            title = { Text(stringResource(R.string.dialog_slow_title)) },
            text = {
                Text(
                    stringResource(
                        if (dialog.speed.measured) R.string.dialog_slow_body_measured else R.string.dialog_slow_body_expected,
                        dialog.entry.manifest.displayName,
                        SpeechStats.formatFactor(dialog.speed.factor),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.onSlowVoiceChoice(dialog.entry, downloadAnyway = true) }) {
                    Text(stringResource(R.string.action_download_anyway))
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.onSlowVoiceChoice(dialog.entry, downloadAnyway = false) }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )

        is VoicesDialog.AcceptLicence -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            title = { Text(stringResource(R.string.dialog_accept_title, dialog.entry.manifest.displayName)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.dialog_accept_body))
                    Spacer(Modifier.height(12.dp))
                    Text(dialog.licenceText, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.onAcceptLicence(dialog.entry) }) { Text(stringResource(R.string.action_accept_and_download)) }
            },
            dismissButton = { TextButton(onClick = vm::dismissDialog) { Text(stringResource(R.string.action_cancel)) } },
        )

        is VoicesDialog.Metered -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            title = { Text(stringResource(R.string.dialog_metered_title)) },
            text = {
                Text(stringResource(R.string.dialog_metered_body, dialog.entry.manifest.displayName, size(context, dialog.entry.download.size)))
            },
            confirmButton = {
                TextButton(onClick = { vm.onMeteredChoice(dialog.entry, downloadNow = true) }) { Text(stringResource(R.string.action_download_now)) }
            },
            dismissButton = {
                TextButton(onClick = { vm.onMeteredChoice(dialog.entry, downloadNow = false) }) { Text(stringResource(R.string.action_wait_for_wifi)) }
            },
        )

        is VoicesDialog.NoSpace -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            title = { Text(stringResource(R.string.dialog_space_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.dialog_space_body,
                        dialog.entry.manifest.displayName,
                        size(context, dialog.needed),
                        size(context, dialog.free),
                    ),
                )
            },
            confirmButton = { TextButton(onClick = vm::dismissDialog) { Text(stringResource(R.string.action_close)) } },
        )

        is VoicesDialog.ConfirmDelete -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            title = { Text(stringResource(R.string.dialog_delete_title, dialog.item.manifest.displayName)) },
            text = { Text(stringResource(R.string.dialog_delete_body)) },
            confirmButton = {
                TextButton(onClick = { vm.onDeleteConfirmed(dialog.item) }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = vm::dismissDialog) { Text(stringResource(R.string.action_cancel)) } },
        )

        is VoicesDialog.Licence -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            title = { Text(dialog.name) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (dialog.holder.isNotBlank()) {
                        Text(stringResource(R.string.licence_credit, dialog.holder), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (dialog.url.isNotBlank()) {
                        Text(dialog.url, style = MaterialTheme.typography.bodySmall)
                    }
                    dialog.text?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::dismissDialog) { Text(stringResource(R.string.action_close)) } },
        )
    }
}

@Composable
private fun problemText(problem: Problem): String = stringResource(
    when (problem) {
        Problem.NO_SPACE -> R.string.problem_no_space
        Problem.NETWORK -> R.string.problem_network
        Problem.GONE -> R.string.problem_gone
        Problem.CATALOGUE_CHANGED -> R.string.problem_catalogue_changed
        Problem.NO_STORAGE -> R.string.problem_no_storage
        Problem.CHECKSUM -> R.string.problem_checksum
        Problem.INSTALL -> R.string.problem_install
        Problem.DOWNLOAD_SERVICE -> R.string.problem_download_service
    },
)

/** "English, Hindi, Spanish" — or the first five "and 26 more" for Supertonic. */
@Composable
private fun languageSummary(m: VoiceManifest): String {
    val names = m.languages
        .map { TtsLocales.parseTag(it)?.first ?: it }
        .distinct()
        .map { TtsLocales.localeFor(it).displayLanguage }
    return if (names.size <= 6) {
        names.joinToString(", ")
    } else {
        stringResource(R.string.pack_languages_more, names.take(5).joinToString(", "), names.size - 5)
    }
}

private fun size(context: Context, bytes: Long): String = Formatter.formatShortFileSize(context, bytes)


@Composable
private fun InstalledPreviewDialog(
    title: String, choices: List<PreviewChoice>, state: InstalledPreview.State,
    onPlay: (PreviewChoice) -> Unit, onStop: () -> Unit, onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(choices, query) {
        choices.filter { choice ->
            val language = TtsLocales.localeFor(choice.languageTag)
            listOf(choice.label, choice.languageTag, language.displayName, language.getDisplayName(language))
                .any { it.contains(query.trim(), ignoreCase = true) }
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.preview_title, title)) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text(stringResource(R.string.preview_detail), style = MaterialTheme.typography.bodySmall) }
                if (choices.isNotEmpty()) {
                    item {
                        OutlinedTextField(query, { query = it.take(100) }, singleLine = true,
                            label = { Text(stringResource(R.string.preview_search)) }, modifier = Modifier.fillMaxWidth())
                    }
                }
                val active = state.choice
                if (active != null) {
                    item {
                        val status = when (state.phase) {
                            InstalledPreview.Phase.CONNECTING -> R.string.preview_connecting
                            InstalledPreview.Phase.WAITING -> R.string.preview_waiting
                            InstalledPreview.Phase.PLAYING -> R.string.preview_playing
                            InstalledPreview.Phase.FAILED -> R.string.preview_failed
                            InstalledPreview.Phase.IDLE -> R.string.preview_waiting
                        }
                        Column {
                            Text(stringResource(status, active.label), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            if (state.phase != InstalledPreview.Phase.FAILED) {
                                Text(active.sample, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = onStop) { Text(stringResource(R.string.action_stop)) }
                            }
                        }
                    }
                }
                if (shown.isEmpty()) item { Text(stringResource(if (choices.isEmpty()) R.string.preview_unavailable else R.string.preview_no_matches)) }
                items(shown, key = { it.name }) { choice ->
                    Column {
                        Text(choice.label, style = MaterialTheme.typography.titleSmall)
                        Text(TtsLocales.localeFor(choice.languageTag).displayName, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onPlay(choice) }, enabled = active != choice || state.phase == InstalledPreview.Phase.FAILED) {
                            Text(stringResource(R.string.preview_play_named, choice.label))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_close)) } },
    )
}

/**
 * Choosing a language among 45+ (roadmap L4), laid out like Android's own
 * language settings: a search box, "Suggested" (the phone's languages, in
 * the order set in Settings), then all languages A–Z. Each row shows the
 * language in its own script with its name in the phone's language beside
 * it, so a Tamil speaker finds "தமிழ்" without knowing the English word,
 * and how many voice packs speak it.
 */
@Composable
private fun LanguagePicker(
    entries: List<VoiceDiscovery.Entry>, selected: String?, locale: Locale,
    onPick: (String?) -> Unit, onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val configuration = LocalConfiguration.current
    val phone = remember(configuration) {
        val list = configuration.locales
        (0 until list.size()).map { list[it].toLanguageTag() }
    }
    val options = remember(entries, locale, phone, query) { VoiceDiscovery.languageOptions(entries, locale, phone, query) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.library_language_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(VoiceDiscovery.MAX_QUERY) }, singleLine = true,
                    label = { Text(stringResource(R.string.library_language_search)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    if (query.isBlank()) {
                        item { LanguageRow(stringResource(R.string.library_language_any), null, selected == null) { onPick(null) } }
                    }
                    if (options.suggested.isNotEmpty()) {
                        item { LanguageHeader(stringResource(R.string.library_language_suggested)) }
                        items(options.suggested, key = { "s-" + it.code }) { o -> LanguageOptionRow(o, selected, onPick) }
                    }
                    if (options.others.isNotEmpty()) {
                        item { LanguageHeader(stringResource(R.string.library_language_all)) }
                        items(options.others, key = { "a-" + it.code }) { o -> LanguageOptionRow(o, selected, onPick) }
                    }
                    if (options.isEmpty) {
                        item {
                            Text(stringResource(R.string.library_language_none), style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun LanguageHeader(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() })
}

@Composable
private fun LanguageOptionRow(o: VoiceDiscovery.LanguageOption, selected: String?, onPick: (String?) -> Unit) {
    val packs = pluralStringResource(R.plurals.library_language_packs, o.packs, o.packs)
    // The local name only when it differs ("Hindi" under "हिन्दी", nothing under "English").
    val detail = if (o.local.equals(o.native, ignoreCase = true)) packs else "${o.local} · $packs"
    LanguageRow(o.native, detail, selected == o.code) { onPick(o.code) }
}

@Composable
private fun LanguageRow(title: String, detail: String?, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
