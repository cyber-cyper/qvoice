package com.riniso.qvoice.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riniso.qvoice.R
import com.riniso.qvoice.reader.AudioExport
import com.riniso.qvoice.reader.DocumentTarget
import com.riniso.qvoice.reader.ReadAloud

/**
 * "Save as audio" (D-067): returns the action for the reader's menu. It opens
 * the system's "Save to" screen with a name from the text's first words;
 * once the user picks a place, reading pauses (the engine does one job at a
 * time) and the export starts. Its progress, result or problem shows in
 * [AudioExportDialog].
 */
@Composable
fun rememberSaveAsAudio(reader: ReadAloud, export: AudioExport): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(DocumentTarget.MIME_TYPE)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val state = reader.state.value
        reader.pause()
        export.start(
            pieces = state.paragraphs.mapIndexed { i, text -> AudioExport.Piece(text, reader.localeOf(i)) },
            rate = state.rate,
            target = DocumentTarget(context.contentResolver, uri),
        )
    }
    val fallback = stringResource(R.string.export_default_name)
    return {
        val first = reader.state.value.paragraphs.firstOrNull().orEmpty()
        try {
            launcher.launch(AudioExport.suggestedName(first, fallback))
        } catch (_: ActivityNotFoundException) {
            // A phone without a documents UI (some kiosk builds): nothing to save with.
        }
    }
}

@Composable
fun AudioExportDialog(export: AudioExport) {
    val state by export.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Unlike reading (which goes on with the screen off, ReadAloudService),
    // an export has no foreground service, so the screen stays on while it
    // runs: a phone that sleeps may stop the app halfway through a long text.
    val view = LocalView.current
    val running = state is AudioExport.State.Running
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }
    when (val s = state) {
        AudioExport.State.Idle -> Unit
        is AudioExport.State.Running -> AlertDialog(
            // Not dismissed by a stray tap or Back: only Cancel stops it.
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(stringResource(R.string.export_running_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                    Text(
                        listOfNotNull(
                            stringResource(R.string.export_running_progress, s.done, s.paragraphs),
                            s.minutesLeft?.let { pluralStringResource(R.plurals.export_minutes_left, it, it) },
                        ).joinToString(" · "),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    Text(stringResource(R.string.export_keep_open), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = export::cancel) { Text(stringResource(R.string.export_cancel)) } },
        )
        is AudioExport.State.Finished -> AlertDialog(
            onDismissRequest = export::dismiss,
            title = { Text(stringResource(R.string.export_done_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.name)
                    if (s.skipped > 0) {
                        Text(pluralStringResource(R.plurals.export_skipped, s.skipped, s.skipped), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    shareAudio(context, Uri.parse(s.location))
                    export.dismiss()
                }) { Text(stringResource(R.string.export_share)) }
            },
            dismissButton = { TextButton(onClick = export::dismiss) { Text(stringResource(R.string.export_close)) } },
        )
        is AudioExport.State.Failed -> AlertDialog(
            onDismissRequest = export::dismiss,
            title = { Text(stringResource(R.string.export_failed_title)) },
            text = {
                Text(
                    stringResource(
                        when (s.failure) {
                            AudioExport.Failure.NO_VOICE -> R.string.export_failed_no_voice
                            AudioExport.Failure.ENGINE -> R.string.export_failed_engine
                            AudioExport.Failure.ENCODER -> R.string.export_failed_encoder
                            AudioExport.Failure.TARGET -> R.string.export_failed_target
                        },
                    ),
                )
            },
            confirmButton = { TextButton(onClick = export::dismiss) { Text(stringResource(R.string.export_close)) } },
        )
    }
}

/**
 * The share sheet for the saved file. The document's read permission came
 * with "Save to"; the grant flag passes it on to the app the user picks.
 */
private fun shareAudio(context: Context, uri: Uri) {
    val send = Intent(Intent.ACTION_SEND)
        .setType(DocumentTarget.MIME_TYPE)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.export_share)))
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
        // The provider didn't let the grant be passed on: the file is saved all the same.
    }
}
