package com.riniso.qvoice.listening

import android.content.Intent
import android.os.Bundle
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riniso.qvoice.ui.QVoiceTheme

/**
 * The blind listening test of roadmap R6: QVoice's Tamil voice against
 * Google's, sentence by sentence, as A and B (D-065). Debug builds only: its
 * own launcher icon ("QVoice listening test") from src/debug's manifest.
 * Plain English text in code on purpose: a test tool for the owner, not part
 * of the app users get.
 */
class ListeningTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QVoiceTheme {
                ListeningScreen(onShare = ::share)
            }
        }
    }

    private fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "QVoice listening test")
            .putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, "Send the results"))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ListeningScreen(onShare: (String) -> Unit, vm: ListeningViewModel = viewModel()) {
    Scaffold(topBar = { TopAppBar(title = { Text("Listening test") }) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (vm.stage) {
                ListeningViewModel.Stage.SETUP, ListeningViewModel.Stage.RECORDING -> {
                    item { SetupCard(vm) }
                }
                ListeningViewModel.Stage.LISTENING -> {
                    item {
                        Text(
                            "Listen to A and B for each sentence, as often as you like. Choose the one that sounds " +
                                "more natural and correct, or \"Same\". Tick a box if a voice said a word wrongly.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    itemsIndexed(vm.sentences) { i, text -> TrialCard(vm, i, text) }
                    item {
                        val left = vm.answers.count { it.choice == null }
                        Button(onClick = vm::finish, modifier = Modifier.fillMaxWidth()) {
                            Text(if (left == 0) "Finish and show results" else "Finish ($left not answered)")
                        }
                    }
                }
                ListeningViewModel.Stage.DONE -> {
                    item { Text(vm.lastReport, style = MaterialTheme.typography.bodySmall) }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onShare(vm.allReports()) }) { Text("Send all results") }
                            OutlinedButton(onClick = vm::nextListener) { Text("Next listener") }
                        }
                    }
                }
            }
            item { Text("") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupCard(vm: ListeningViewModel) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(vm.status, style = MaterialTheme.typography.bodyMedium)
            Text("QVoice voice", style = MaterialTheme.typography.titleSmall)
            VoiceChips(vm.qvoiceVoices, vm.qvoiceVoice) { vm.qvoiceVoice = it }
            Text("Compare with", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((pkg, label) in vm.engines) {
                    FilterChip(selected = pkg == vm.otherEngine, onClick = { vm.chooseOtherEngine(pkg) }, label = { Text(label) })
                }
            }
            VoiceChips(vm.otherVoices, vm.otherVoice) { vm.otherVoice = it }
            Text("${vm.sentences.size} sentences", style = MaterialTheme.typography.titleSmall)
            if (editing) {
                OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("One sentence per line (QTune quotes work well)") })
                TextButton(onClick = { vm.setSentences(draft); editing = false }) { Text("Use these sentences") }
            } else {
                TextButton(onClick = { draft = vm.sentences.joinToString("\n"); editing = true }) { Text("Edit sentences") }
            }
            Button(onClick = vm::record, enabled = vm.canRecord, modifier = Modifier.fillMaxWidth()) {
                Text(if (vm.stage == ListeningViewModel.Stage.RECORDING) "Recording…" else "Record both voices")
            }
            OutlinedTextField(vm.listener, { vm.listener = it }, Modifier.fillMaxWidth(), label = { Text("Listener's name") }, singleLine = true)
            Button(
                onClick = vm::startListener,
                enabled = vm.stage == ListeningViewModel.Stage.SETUP && vm.recorded,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Start listening") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceChips(voices: List<Voice>, chosen: Voice?, onChoose: (Voice) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (v in voices) {
            FilterChip(selected = v.name == chosen?.name, onClick = { onChoose(v) }, label = { Text(v.name.substringAfter('#')) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrialCard(vm: ListeningViewModel, i: Int, text: String) {
    val a = vm.answers[i]
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${i + 1}. $text", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.play(i, true) }) { Text("Play A") }
                OutlinedButton(onClick = { vm.play(i, false) }) { Text("Play B") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((choice, label) in listOf(
                    ListeningTest.Choice.A to "A better",
                    ListeningTest.Choice.SAME to "Same",
                    ListeningTest.Choice.B to "B better",
                )) {
                    FilterChip(selected = a.choice == choice, onClick = { vm.answer(i, a.copy(choice = choice)) }, label = { Text(label) })
                }
            }
            FlowRow(verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(a.aWrong, { vm.answer(i, a.copy(aWrong = it)) })
                    Text("A said a word wrongly")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(a.bWrong, { vm.answer(i, a.copy(bWrong = it)) })
                    Text("B said a word wrongly")
                }
            }
        }
    }
}
