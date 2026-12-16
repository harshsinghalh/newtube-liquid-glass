package com.newtube.mobile.ui.playback;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.audiofx.Equalizer;
import android.view.Gravity;
import android.widget.*;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import java.util.Locale;

/** Bound exclusively to the current Media3 session. Saved gains are keyed by centre frequency. */
final class SessionEqualizer implements Player.Listener {
    private final SharedPreferences prefs;
    private ExoPlayer player;
    private Equalizer effect;
    private int session;

    SessionEqualizer(Context ctx) { prefs = ctx.getSharedPreferences("yuno_eq", 0); }
    void bind(ExoPlayer next) {
        if (player != null) player.removeListener(this);
        release();
        player = next;
        if (next != null) {
            next.addListener(this);
            onAudioSessionIdChanged(next.getAudioSessionId());
        }
    }
    @Override public void onAudioSessionIdChanged(int id) {
        if (id != session) release();
        session = id;
        if (prefs.getBoolean("enabled", false)) connect();
    }
    private void release() {
        if (effect != null) effect.release();
        session=0;
        effect=null;
    }
    private boolean connect() {
        if (session<=0) return false;
        try {
            if (effect == null) effect = new Equalizer(0,session);
            short[] limit = effect.getBandLevelRange();
            for (short b=0;b<effect.getNumberOfBands();b++) {
                int value=prefs.getInt("hz"+effect.getCenterFreq(b),0);
                effect.setBandLevel(b,(short)Math.max(limit[0],Math.min(limit[1],value)));
            }
            effect.setEnabled(prefs.getBoolean("enabled",false));
            return effect.hasControl();
        } catch (RuntimeException error) {
            int active=session;
            release();
            session=active;
            return false;
        }
    }
    void populate(LinearLayout body) {
        Context c=body.getContext();
        float d=c.getResources().getDisplayMetrics().density;
        if (!connect()) {
            TextView message=new TextView(c);
            message.setText("Equalizer unavailable for this audio session. Try again during local playback.");
            message.setPadding(40,40,40,40);
            body.addView(message);
            return;
        }
        Equalizer eq=effect;
        Switch power=new Switch(c);
        power.setText("Equalizer");
        power.setTextSize(20);
        power.setMinHeight((int)(56*d));
        power.setChecked(eq.getEnabled());
        power.setOnCheckedChangeListener((v,on)->{
            if (effect!=eq) return;
            try {
                eq.setEnabled(on);
                prefs.edit().putBoolean("enabled",on).apply();
            } catch (RuntimeException unavailable) { power.setEnabled(false); }
        });
        body.addView(power);
        short[] limits=eq.getBandLevelRange();
        Button flat=new Button(c);
        flat.setText("Reset to flat");
        java.util.List<SeekBar> bars = new java.util.ArrayList<>();
        for (short b=0;b<eq.getNumberOfBands();b++) {
            final short band=b;
            int hz=eq.getCenterFreq(b);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = new TextView(c);
            label.setText(hz<1000000 ? hz/1000+" Hz" : String.format(Locale.getDefault(),"%.1f kHz",hz/1e6));
            row.addView(label,(int)(75*d),-2);
            SeekBar bar=new SeekBar(c);
            bars.add(bar);
            bar.setContentDescription(label.getText());
            bar.setMax(limits[1]-limits[0]);
            row.addView(bar,new LinearLayout.LayoutParams(0,(int)(48*d),1));
            TextView level=new TextView(c);
            row.addView(level,(int)(66*d),-2);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b) {}
                public void onStopTrackingTouch(SeekBar b) {}
                public void onProgressChanged(SeekBar b,int progress,boolean user){
                    if (effect!=eq) return;
                    short gain=(short)(limits[0]+progress);
                    level.setText(String.format(Locale.getDefault(),"%+.1f dB",gain/100f));
                    try {
                        eq.setBandLevel(band,gain);
                        prefs.edit().putInt("hz"+hz,gain).apply();
                        if (user && !power.isChecked()) power.setChecked(true);
                    } catch (RuntimeException unavailable) { b.setEnabled(false); }
                }
            });
            short gain=eq.getBandLevel(b);
            level.setText(String.format(Locale.getDefault(),"%+.1f dB",gain/100f));
            bar.setProgress(gain-limits[0]);
            body.addView(row);
        }
        flat.setOnClickListener(v->{ for (SeekBar b:bars) b.setProgress(-limits[0]); });
        body.addView(flat);
    }
}
