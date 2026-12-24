package com.riniso.qvoice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riniso.qvoice.R
import com.riniso.qvoice.engine.Pronunciation
import com.riniso.qvoice.settings.PronunciationStore
import java.util.Locale

/**
 * Pronunciation (roadmap R9, D-066): "say this word like that", for every app
 * that speaks with QVoice, TalkBack included. Add (with Listen before
 * saving), then each saved correction can be heard in context (the word as
 * written, spoken through the engine so the correction applies) or deleted.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PronunciationScreen(onBack: () -> Unit, vm: PronunciationViewModel = viewModel()) {
    var word by rememberSaveable { mutableStateOf("") }
    var sayAs by rememberSaveable { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf<String?>(null) }
    var matchCase by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf(false) }
    val locale = Locale.getDefault()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pron_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Same width rule as Help: a comfortable column on tablets and in landscape.
                contentPadding = readablePadding(padding, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text(stringResource(R.string.pron_intro), style = MaterialTheme.typography.bodyMedium) }
                item {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.pron_add_title), style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.semantics { heading() })
                            OutlinedTextField(
                                value = word, onValueChange = { word = it.take(PronunciationStore.MAX_WORD); error = false },
                                label = { Text(stringResource(R.string.pron_word)) }, singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = sayAs, onValueChange = { sayAs = it.take(PronunciationStore.MAX_SAY_AS); error = false },
                                label = { Text(stringResource(R.string.pron_say_as)) },
                                supportingText = { Text(stringResource(R.string.pron_say_as_hint)) },
                                singleLine = true, modifier = Modifier.fillMaxWidth(),
                            )
                            if (vm.languages.size > 1) {
                                Text(stringResource(R.string.pron_language), style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = language == null, onClick = { language = null },
                                        label = { Text(stringResource(R.string.pron_all_languages)) })
                                    for (code in vm.languages) {
                                        FilterChip(selected = language == code, onClick = { language = code },
                                            label = { Text(VoiceDiscovery.languageLabel(code, locale)) })
                                    }
                                }
                            }
                            // Off by default: "Nithin" should also fix "NITHIN". On for short
                            // capitalised words that clash with ordinary ones ("US" vs "us").
                            Row(
                                Modifier.fillMaxWidth().toggleable(value = matchCase, role = Role.Checkbox, onValueChange = { matchCase = it }),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = matchCase, onCheckedChange = null)
                                Text(stringResource(R.string.pron_match_case), style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(start = 8.dp))
                            }
                            if (error) Text(stringResource(R.string.pron_error), color = MaterialTheme.colorScheme.error)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.listen(sayAs, language) }, enabled = vm.ready && sayAs.isNotBlank()) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Text(stringResource(R.string.pron_listen))
                                }
                                Button(
                                    onClick = {
                                        vm.save(word, sayAs, language, matchCase) { ok ->
                                            if (ok) { word = ""; sayAs = ""; matchCase = false } else error = true
                                        }
                                    },
                                    enabled = word.isNotBlank() && sayAs.isNotBlank(),
                                ) { Text(stringResource(R.string.pron_save)) }
                            }
                        }
                    }
                }
                item {
                    Text(stringResource(R.string.pron_saved_title), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() })
                }
                if (vm.entries.isEmpty()) {
                    item { Text(stringResource(R.string.pron_empty), style = MaterialTheme.typography.bodyMedium) }
                }
                items(vm.entries, key = { it.word.lowercase() + "|" + it.language }) { entry ->
                    EntryRow(entry, locale, ready = vm.ready, onListen = { vm.listen(entry.word, entry.language) }, onDelete = { vm.remove(entry) })
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: Pronunciation, locale: Locale, ready: Boolean, onListen: () -> Unit, onDelete: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.pron_entry, entry.word, entry.sayAs), style = MaterialTheme.typography.bodyLarge)
                Text(
                    listOfNotNull(
                        entry.language?.let { VoiceDiscovery.languageLabel(it, locale) } ?: stringResource(R.string.pron_all_languages),
                        if (entry.matchCase) stringResource(R.string.pron_match_case_short) else null,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Speaks the word as written: the engine applies the saved correction, so this is what apps will hear.
            IconButton(onClick = onListen, enabled = ready) {
                Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.pron_listen_entry, entry.word))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.pron_delete_entry, entry.word))
            }
        }
    }
}
