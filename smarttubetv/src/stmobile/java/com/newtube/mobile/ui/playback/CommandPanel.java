package com.newtube.mobile.ui.playback;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.*;
import android.view.*;
import android.widget.*;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.yuno.core.YunoCore;
import java.util.List;
import java.util.function.Consumer;

/** Push to talk only. Never falls back to a system cloud recognizer. */
final class CommandPanel implements RecognitionListener {
    static final int MIC_PERMISSION = 18317;
    private final Activity host;
    private final BottomSheetDialog dialog;
    private final TextView help;
    private final EditText input;
    private final Button mic;
    private final Consumer<String> action;
    private SpeechRecognizer recognizer;

    CommandPanel(Activity host, BottomSheetDialog dialog, LinearLayout box, Consumer<String> action) {
        this.host=host;
        this.dialog=dialog;
        this.action=action;
        TextView title=new TextView(host);
        title.setText("Local commands");
        title.setTextSize(22);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        box.addView(title);
        help=new TextView(host);
        help.setText("Try “rewind 30 seconds”, “speed 1.5”, “captions on”, “skip sponsor” or “equalizer”.");
        help.setPadding(0,14,0,14);
        box.addView(help);
        input=new EditText(host);
        input.setHint("Enter a playback command");
        input.setSingleLine();
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        input.setOnEditorActionListener((v,id,event)->{ run(); return true; });
        box.addView(input);
        LinearLayout buttons = new LinearLayout(host);
        buttons.setGravity(Gravity.END);
        mic=new Button(host);
        mic.setText("Speak");
        mic.setOnClickListener(v->listen());
        if (Build.VERSION.SDK_INT>=31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(host)) {
            buttons.addView(mic);
        } else {
            help.append("\nOn-device voice recognition is unavailable here.");
        }
        Button execute=new Button(host);
        execute.setText("Run");
        execute.setOnClickListener(v->run());
        buttons.addView(execute);
        box.addView(buttons);
        dialog.setOnDismissListener(d -> stop());
    }

    void stop() {
        if (recognizer!=null) {
            recognizer.cancel();
            recognizer.destroy();
            recognizer=null;
        }
    }
    void listen() {
        if (!dialog.isShowing() || Build.VERSION.SDK_INT<31) return;
        if (host.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) {
            host.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC_PERMISSION);
            return;
        }
        try {
            stop();
            recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(host);
            recognizer.setRecognitionListener(this);
            Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-US");
            intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            recognizer.startListening(intent);
            mic.setEnabled(false);
            help.setText("Listening on this device…");
        } catch (RuntimeException e) { onError(0); }
    }
    void denied() { help.setText("Microphone access is off. You can type a command."); }
    private void run() {
        if (!dialog.isShowing()) return;
        String result=YunoCore.request("command", input.getText().toString());
        if (result==null) {
            help.setText("I couldn’t match that command. Try “pause”, “next video”, “volume up” or “go back 10 seconds”.");
            return;
        }
        dialog.dismiss();
        action.accept(result);
    }
    @Override public void onResults(Bundle data) {
        if (!dialog.isShowing()) return;
        List<String> lines=data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        mic.setEnabled(true);
        if (lines==null || lines.isEmpty()) { onError(0); return; }
        input.setText(lines.get(0));
        run();
    }
    @Override public void onError(int code) {
        mic.setEnabled(true);
        help.setText("Voice input unavailable. Check the offline English speech pack or type a command.");
    }
    public void onReadyForSpeech(Bundle b) {}
    public void onBeginningOfSpeech() {}
    public void onEndOfSpeech() {}
    public void onRmsChanged(float db) {}
    public void onBufferReceived(byte[] b) {}
    public void onPartialResults(Bundle b) {}
    public void onEvent(int code, Bundle b) {}
}
