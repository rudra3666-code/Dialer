package com.rudra.dialer;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class CallActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timer;
    private TextView title;
    private TextView speaker;
    private TextView mute;
    private GridLayout pad;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            Call call = CallService.currentCall;
            if (call == null) {
                finish();
                return;
            }
            if (call.getState() == Call.STATE_ACTIVE) {
                long s = (System.currentTimeMillis() - call.getDetails().getConnectTimeMillis()) / 1000;
                timer.setText(String.format(Locale.US, "%02d:%02d", s / 60, s % 60));
            } else {
                timer.setText("Calling...");
            }
            String number = CallService.numberOf(call);
            String name = CallService.nameFor(CallActivity.this, number);
            title.setText(name.length() > 0 ? name + "\n" + number : number);
            if (CallService.instance != null) {
                paint(speaker, CallService.instance.speaker);
                paint(mute, CallService.instance.muted);
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.parseColor("#1C3A5E"));
        root.setPadding(dp(16), dp(64), dp(16), dp(48));

        timer = text("", 16);
        title = text("", 30);
        root.addView(timer);
        root.addView(title);
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        pad = new GridLayout(this);
        pad.setColumnCount(3);
        pad.setVisibility(View.GONE);
        for (char c : "123456789*0#".toCharArray()) {
            TextView key = circle(String.valueOf(c), 24);
            key.setOnClickListener(v -> {
                Call call = CallService.currentCall;
                if (call == null) return;
                call.playDtmfTone(c);
                handler.postDelayed(call::stopDtmfTone, 150);
            });
            add(pad, key, 64);
        }
        root.addView(pad);

        LinearLayout row = new LinearLayout(this);
        speaker = circle("Speaker", 13);
        speaker.setOnClickListener(v -> CallService.handle("speaker"));
        TextView keypad = circle("Keypad", 13);
        keypad.setOnClickListener(v -> pad.setVisibility(
                pad.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
        mute = circle("Mute", 13);
        mute.setOnClickListener(v -> CallService.handle("mute"));
        add(row, speaker, 80);
        add(row, keypad, 80);
        add(row, mute, 80);
        root.addView(row);

        TextView end = circle("End", 16);
        ((GradientDrawable) end.getBackground()).setColor(Color.parseColor("#EF4444"));
        end.setOnClickListener(v -> {
            CallService.handle("hangup");
            finish();
        });
        add(root, end, 80);
        setContentView(root);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void add(android.view.ViewGroup parent, View child, int size) {
        android.view.ViewGroup.MarginLayoutParams p = parent instanceof GridLayout
                ? new GridLayout.LayoutParams()
                : new LinearLayout.LayoutParams(dp(size), dp(size));
        p.width = dp(size);
        p.height = dp(size);
        p.setMargins(dp(14), dp(10), dp(14), dp(10));
        parent.addView(child, p);
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView circle(String label, int size) {
        TextView t = text(label, size);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor("#33FFFFFF"));
        t.setBackground(g);
        return t;
    }

    private void paint(TextView t, boolean on) {
        ((GradientDrawable) t.getBackground()).setColor(on ? Color.WHITE : Color.parseColor("#33FFFFFF"));
        t.setTextColor(on ? Color.BLACK : Color.WHITE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }
}
