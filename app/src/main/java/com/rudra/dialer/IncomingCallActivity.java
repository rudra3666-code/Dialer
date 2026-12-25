package com.rudra.dialer;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class IncomingCallActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable watch = new Runnable() {
        @Override
        public void run() {
            Call call = CallService.currentCall;
            if (call == null) {
                finish();
            } else if (call.getState() != Call.STATE_RINGING) {
                startActivity(new Intent(IncomingCallActivity.this, CallActivity.class));
                finish();
            } else {
                handler.postDelayed(this, 300);
            }
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String number = CallService.numberOf(CallService.currentCall);
        String name = CallService.nameFor(this, number);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.parseColor("#1C3A5E"));
        root.setPadding(dp(16), dp(80), dp(16), dp(64));
        root.addView(text("Incoming call", 16));
        root.addView(text(name.length() > 0 ? name + "\n" + number : number, 32));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
        root.addView(text("Swipe up or tap", 14));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setClipChildren(false);
        root.setClipChildren(false);
        row.addView(button("Decline", "#EF4444", "hangup"), size());
        row.addView(button("Accept", "#10B981", "answer"), size());
        root.addView(row);
        setContentView(root);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams size() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(84), dp(84));
        p.setMargins(dp(40), dp(24), dp(40), 0);
        return p;
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView button(String label, String color, String action) {
        TextView t = text(label, 14);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor(color));
        t.setBackground(g);
        t.setOnClickListener(v -> CallService.handle(action));
        t.setOnTouchListener(new View.OnTouchListener() {
            float start;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) start = e.getRawY();
                float up = start - e.getRawY();
                if (e.getAction() == MotionEvent.ACTION_MOVE && up > 0) v.setTranslationY(-up);
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    v.setTranslationY(0);
                    if (up > dp(60) || Math.abs(up) < dp(8)) v.performClick();
                }
                return true;
            }
        });
        return t;
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(watch);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(watch);
    }
}
