package com.riniso.qvoice.ui

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.riniso.qvoice.AppGraph
import com.riniso.qvoice.QVoiceApp
import com.riniso.qvoice.R
import com.riniso.qvoice.reader.PendingReaderLaunch
import com.riniso.qvoice.reader.ReadAloud
import com.riniso.qvoice.reader.ReaderLaunchPolicy
import com.riniso.qvoice.reader.SharedText
import com.riniso.qvoice.service.TextLanguage
import com.riniso.qvoice.service.TtsLocales
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.concurrent.thread

/**
 * The reader, opened by "Read aloud" on a text selection in any app
 * (ACTION_PROCESS_TEXT), by sharing text or a text file to QVoice
 * (ACTION_SEND), from Home (with nothing to read yet it offers a paste
 * field; with a text, "Continue listening" opens it reading,
 * via Home’s own UI callback), from its launcher shortcuts ("Read copied text"
 * offers a confirmation before reading the clipboard), or from the reading
 * notification. Reading itself happens in AppGraph.readAloud, which also
 * remembers the text and place across restarts (ReaderMemory); this only
 * shows and drives it.
 *
 * One instance, in a task of its own (singleTask with its own affinity, see
 * the manifest): the notification and Home then return to the same reader,
 * and leaving it for the app the text came from doesn't leave the reader
 * stacked on top of that app.
 *
 * Exported by design, like every share target: any app may hand it text,
 * and all it does with the text is show it and read it aloud.
 */
class ReaderActivity : ComponentActivity() {

    private val graph by lazy { (application as QVoiceApp).graph }

    /**
     * Why a text handed over wasn't read (a bare web address, a file that
     * isn't text, an empty or private clipboard): above the reader's text,
     * or in the paste field when it holds none.
     */
    private val notice = mutableStateOf<ShareNotice?>(null)

    /** Bumped by every share, so a slow file read can't overwrite a newer share. */
    private var shares = 0
    private val pendingLaunch = PendingReaderLaunch<Intent>()
    private val launchHandled = mutableStateOf(false)

    /** The reader's text size (QVoiceSettings.readerTextScale), read once and kept in step with the menu. */
    private val textScale by lazy { mutableStateOf(graph.settings.readerTextScale) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val reader = graph.readAloud // Starts the process-wide asynchronous restore.
        pendingLaunch.replace(
            intent, intent.action, fresh = savedInstanceState == null,
            forceLoad = savedInstanceState?.getBoolean(PENDING_SHARE) == true,
        )
        lifecycleScope.launch {
            graph.readerReady.first { it }
            if (isFinishing || isDestroyed) return@launch
            pendingLaunch.take()?.let { request ->
                // Restored activities never autoplay. An unconsumed share may
                // still load silently after recreation, even if memory exists.
                if (request.fresh || request.forceLoad || reader.state.value.status == ReadAloud.Status.EMPTY) {
                    handle(request.payload, play = request.fresh)
                }
            }
            launchHandled.value = true
        }
        setContent {
            QVoiceTheme {
                if (!launchHandled.value) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.reader_restoring))
                    }
                } else ReaderScreen(
                    reader = reader,
                    notice = notice.value,
                    onDismissNotice = { notice.value = null },
                    onConfirmClipboard = { confirmClipboard(allowSensitive = false) },
                    onReadClipboardAnyway = { confirmClipboard(allowSensitive = true) },
                    onClose = { finish() },
                    onOpenVoices = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .putExtra(MainActivity.EXTRA_SCREEN, MainActivity.Screen.VOICES.name)
                                .putExtra(VoiceLibraryLanguage.EXTRA_LANGUAGE, languageToGet()),
                        )
                    },
                    voiceLanguages = graph.voiceLanguages,
                    missingLanguage = { language -> language.missing(graph.voiceLanguages.value, graph::offeredLanguages) },
                    voicesFor = ::voicesFor,
                    onChooseVoice = { row ->
                        graph.settings.makeDefault(row.voiceName, row.languageTag, row.language)
                        graph.readAloud.voiceChanged()
                    },
                    textScale = textScale.value,
                    onTextScale = { scale ->
                        graph.settings.readerTextScale = scale
                        textScale.value = scale
                    },
                    export = graph.audioExport,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Only a new text replaces the intent kept for after a process death:
        // the notification, Home and the shortcut must not replay an action
        // when the screen is recreated.
        if (fileOf(intent) != null || textOf(intent) != null) setIntent(intent)
        if (launchHandled.value) handle(intent, play = true)
        else pendingLaunch.replace(intent, intent.action, fresh = true)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(PENDING_SHARE, pendingLaunch.hasPendingShareFor(intent))
    }

    override fun onStop() {
        super.onStop()
        // A confirmation belongs to this visible visit, never a later resume.
        pendingLaunch.onHidden()
        clearClipboardOffer()
    }

    private fun clearClipboardOffer() {
        if (notice.value == ShareNotice.CLIPBOARD_CONFIRM || notice.value == ShareNotice.CLIPBOARD_SENSITIVE) {
            notice.value = null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Closed while reading: the reading goes on in the background, with
        // its notification (ReadAloudService), as with any audio app. Closed
        // while paused or done: the listening session ends here.
        if (isFinishing && graph.readAloud.state.value.status != ReadAloud.Status.PLAYING) graph.readAloud.stop()
    }

    /**
     * Every voice for [locale]'s language, the one the engine picks for it
     * (the language's default for this region) marked: the voice reading it.
     */
    private fun voicesFor(locale: Locale): List<VoiceRow> {
        val language = TtsLocales.toIso2Language(locale.language) ?: return emptyList()
        val current = graph.selector.defaultFor(language, TtsLocales.toIso2Region(locale.country))?.name
        return VoiceRow.listFor(language, graph.exposedVoices, current, graph::speedEstimate)
    }

    /**
     * The language to show in the library: what the current paragraph is in
     * when no installed voice reads it, or what the text is in when only
     * voices of other languages do; null otherwise (all languages).
     */
    private fun languageToGet(): String? {
        val s = graph.readAloud.state.value
        val paragraph = s.paragraphs.getOrNull(s.index) ?: return null
        if (graph.readAloud.localeOf(s.index) != null) return s.language.missing(graph.voiceLanguages.value, graph::offeredLanguages)
        return TextLanguage.toGet(paragraph, graph.offeredLanguages)
    }

    private fun handle(intent: Intent, play: Boolean) {
        clearClipboardOffer()
        when (ReaderLaunchPolicy.route(intent.action, fresh = play)) {
            ReaderLaunchPolicy.Route.OPEN -> return
            ReaderLaunchPolicy.Route.OFFER_CLIPBOARD -> {
                // Static launcher shortcuts are public intents too. Never read on launch or focus.
                notice.value = ShareNotice.CLIPBOARD_CONFIRM
                return
            }
            ReaderLaunchPolicy.Route.SHARE -> Unit
        }
        val file = fileOf(intent)
        if (file == null) {
            textOf(intent)?.let {
                shares++
                load(it, play)
            }
            return
        }
        // A shared file: its content, not the text that may come with it
        // (often just its name). Read off the main thread: it comes through
        // the sharing app's content provider.
        val share = ++shares
        thread(name = "qvoice-share", isDaemon = true) {
            val text = readFile(file)
            runOnUiThread {
                // Superseded by a newer share, or the reader was closed meanwhile.
                if (share != shares || isFinishing || isDestroyed) return@runOnUiThread
                val sharedText = textOf(intent)
                when {
                    text != null -> load(text, play)
                    sharedText != null -> load(sharedText, play)
                    else -> notice.value = ShareNotice.UNREADABLE_FILE
                }
            }
        }
    }

    /**
     * A new text replaces the reader's; a share that can't be read (a web
     * address alone, an unreadable file) only says why: the text the reader
     * holds, and its reading, carry on.
     */
    private fun load(text: CharSequence, play: Boolean) {
        if (isOnlyALink(text)) {
            notice.value = ShareNotice.LINK_ONLY
            return
        }
        notice.value = null
        graph.readAloud.load(text, play = play)
    }

    /** Only the matching current UI button may read; no queued read on focus or resume. */
    private fun confirmClipboard(allowSensitive: Boolean) {
        val expected = if (allowSensitive) ShareNotice.CLIPBOARD_SENSITIVE else ShareNotice.CLIPBOARD_CONFIRM
        val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false
        if (!ReaderLaunchPolicy.canConfirmClipboard(notice.value == expected, hasWindowFocus(), locked)) return
        notice.value = null
        shares++ // Do not let an older, still-running shared file replace this deliberate action.
        when (val clip = ClipboardText.read(this, allowSensitive)) {
            is ClipboardText.Result.Text -> {
                load(clip.text, play = true)
            }
            ClipboardText.Result.Sensitive -> notice.value = ShareNotice.CLIPBOARD_SENSITIVE
            ClipboardText.Result.Empty -> notice.value = ShareNotice.CLIPBOARD_EMPTY
        }
    }

    /** The file's text, or null if it can't be read or isn't text. */
    private fun readFile(uri: Uri): String? = try {
        contentResolver.openInputStream(uri)?.use { SharedText.decode(SharedText.readUpTo(it)) }
            ?.takeIf { SharedText.looksLikeText(it) }
    } catch (e: Exception) {
        // SecurityException (no read grant), FileNotFoundException, IOException.
        Log.w(AppGraph.TAG, "Read aloud: couldn't read the shared file", e)
        null
    }

    companion object {
        private const val PENDING_SHARE = "reader.pendingShare"
        /**
         * The text a selection or a share hands over; null for any other
         * launch (from Home: the reader then keeps what it had). A share's
         * subject, when it isn't already in the text, is read first.
         */
        fun textOf(intent: Intent): CharSequence? {
            val text = when (intent.action) {
                Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
                Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
                else -> null
            }?.takeIf { it.isNotBlank() } ?: return null
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()
            return if (intent.action == Intent.ACTION_SEND && !subject.isNullOrEmpty() && !text.contains(subject)) {
                "$subject\n\n$text"
            } else {
                text
            }
        }

        /** A shared file (Intent.EXTRA_STREAM of a text share), or null. */
        fun fileOf(intent: Intent): Uri? {
            if (intent.action != Intent.ACTION_SEND) return null
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
        }

        private val LINK = Regex("\\s*https?://\\S+\\s*")

        /**
         * Chrome and most apps share a web page as its address alone, or as a
         * title line and the address; reading the address aloud helps no one.
         */
        fun isOnlyALink(text: CharSequence): Boolean {
            if (LINK.matches(text)) return true
            val lines = text.lines().filter { it.isNotBlank() }
            return lines.size == 2 && lines[0].length <= MAX_TITLE && LINK.matches(lines[1])
        }

        private const val MAX_TITLE = 150
    }
}
