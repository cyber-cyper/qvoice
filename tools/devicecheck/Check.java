package com.riniso.qvoice.devicecheck;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import java.io.File;
import java.util.Locale;

/**
 * Renders one text with QVoice through Android's public TextToSpeech API, as
 * any app would, into files/<id>.wav. Extras: id, text, lang (BCP-47) and,
 * optionally, voice (part of a voice name). The result is one line in the
 * log under QVCHECK, which run.py waits for: "<id> done", or "<id> failed: why".
 * With the extra clip it only copies that text ("clip done"): adb can type
 * nothing but plain English letters, so run.py pastes the rest.
 */
public class Check extends Activity {
    private TextToSpeech tts;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        start(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        start(intent);
    }

    private void start(final Intent intent) {
        String clip = intent.getStringExtra("clip");
        if (clip != null) {
            ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("check", clip));
            result("clip", "done");
            return;
        }
        if (tts != null) tts.shutdown();
        // A new connection each time, like a freshly opened app.
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                final String id = intent.getStringExtra("id");
                if (status != TextToSpeech.SUCCESS) { result(id, "failed: init " + status); return; }
                try { render(id, intent); } catch (RuntimeException e) { result(id, "failed: " + e); }
            }
        }, "com.riniso.qvoice.debug");
    }

    private void render(String id, Intent intent) {
        Locale locale = Locale.forLanguageTag(intent.getStringExtra("lang"));
        int language = tts.setLanguage(locale);
        if (language < TextToSpeech.LANG_AVAILABLE) { result(id, "failed: language " + language); return; }
        String wanted = intent.getStringExtra("voice");
        if (wanted != null) {
            android.speech.tts.Voice found = null;
            for (android.speech.tts.Voice v : tts.getVoices()) if (v.getName().contains(wanted)) { found = v; break; }
            if (found == null || tts.setVoice(found) != TextToSpeech.SUCCESS) { result(id, "failed: no voice " + wanted); return; }
        }
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String u) {}
            @Override public void onDone(String u) { result(u, "done"); }
            @Override public void onError(String u) { result(u, "failed: error"); }
            @Override public void onError(String u, int code) { result(u, "failed: error " + code); }
        });
        String name = tts.getVoice() == null ? "?" : tts.getVoice().getName();
        Log.i("QVCHECK", id + " voice " + name);
        int queued = tts.synthesizeToFile(intent.getStringExtra("text"), new Bundle(), new File(getFilesDir(), id + ".wav"), id);
        if (queued != TextToSpeech.SUCCESS) result(id, "failed: not queued");
    }

    private void result(String id, String what) {
        Log.i("QVCHECK", id + " " + what);
    }
}
