package com.rudra.dialer;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class CallActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int seconds = 0;
    private TextView timerView;
    private boolean speakerOn = false;
    private boolean muteOn = false;
    private AudioManager audio;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            seconds++;
            timerView.setText(String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60));
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        String number = getIntent().getStringExtra("number");
        String name = getIntent().getStringExtra("name");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.parseColor("#1C3A5E"));
        root.setPadding(48, 160, 48, 96);

        timerView = new TextView(this);
        timerView.setText("00:00");
        timerView.setTextSize(16);
        timerView.setTextColor(Color.parseColor("#B0C4DE"));
        timerView.setGravity(Gravity.CENTER);
        root.addView(timerView);

        TextView nameView = new TextView(this);
        boolean hasName = name != null && name.length() > 0;
        nameView.setText(hasName ? name : number);
        nameView.setTextSize(32);
        nameView.setTextColor(Color.WHITE);
        nameView.setGravity(Gravity.CENTER);
        nameView.setPadding(0, 16, 0, 0);
        root.addView(nameView);

        if (hasName) {
            TextView numView = new TextView(this);
            numView.setText(number);
            numView.setTextSize(16);
            numView.setTextColor(Color.parseColor("#B0C4DE"));
            numView.setGravity(Gravity.CENTER);
            root.addView(numView);
        }

        View space = new View(this);
        root.addView(space, new LinearLayout.LayoutParams(10, 0, 1f));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);

        final TextView speaker = circle("Speaker", Color.parseColor("#33FFFFFF"));
        speaker.setOnClickListener(v -> {
            speakerOn = !speakerOn;
            audio.setMode(AudioManager.MODE_IN_COMMUNICATION);
            audio.setSpeakerphoneOn(speakerOn);
            paint(speaker, speakerOn);
        });

        final TextView keypad = circle("Keypad", Color.parseColor("#33FFFFFF"));

        final TextView mute = circle("Mute", Color.parseColor("#33FFFFFF"));
        mute.setOnClickListener(v -> {
            muteOn = !muteOn;
            audio.setMicrophoneMute(muteOn);
            paint(mute, muteOn);
        });

        buttons.addView(speaker, btnParams());
        buttons.addView(keypad, btnParams());
        buttons.addView(mute, btnParams());
        root.addView(buttons);

        TextView end = circle("End", Color.parseColor("#FF3B30"));
        end.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(200, 200);
        ep.topMargin = 80;
        ep.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(end, ep);

        setContentView(root);
        handler.postDelayed(tick, 1000);
    }

    private LinearLayout.LayoutParams btnParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(200, 200);
        p.setMargins(24, 0, 24, 0);
        return p;
    }

    private TextView circle(String label, int color) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(13);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        t.setBackground(g);
        return t;
    }

    private void paint(TextView t, boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(on ? Color.WHITE : Color.parseColor("#33FFFFFF"));
        t.setBackground(g);
        t.setTextColor(on ? Color.BLACK : Color.WHITE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(tick);
        audio.setSpeakerphoneOn(false);
        audio.setMicrophoneMute(false);
    }
}
