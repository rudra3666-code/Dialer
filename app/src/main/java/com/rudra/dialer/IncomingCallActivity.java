package com.rudra.dialer;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class IncomingCallActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done = false;

    private final Runnable watch = new Runnable() {
        @Override
        public void run() {
            if (CallService.currentCall == null) {
                finish();
                return;
            }
            if (CallService.currentCall.getState() != android.telecom.Call.STATE_RINGING) {
                moveOn();
                return;
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);

        final String number = getIntent().getStringExtra("number");
        final String name = getIntent().getStringExtra("name");
        boolean hasName = name != null && name.length() > 0;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.parseColor("#1C3A5E"));
        root.setPadding(48, 200, 48, 120);

        TextView label = new TextView(this);
        label.setText("Incoming call");
        label.setTextSize(16);
        label.setTextColor(Color.parseColor("#B0C4DE"));
        label.setGravity(Gravity.CENTER);
        root.addView(label);

        TextView nameView = new TextView(this);
        nameView.setText(hasName ? name : number);
        nameView.setTextSize(34);
        nameView.setTextColor(Color.WHITE);
        nameView.setGravity(Gravity.CENTER);
        nameView.setPadding(0, 24, 0, 0);
        root.addView(nameView);

        if (hasName) {
            TextView numView = new TextView(this);
            numView.setText(number);
            numView.setTextSize(18);
            numView.setTextColor(Color.parseColor("#B0C4DE"));
            numView.setGravity(Gravity.CENTER);
            root.addView(numView);
        }

        View space = new View(this);
        root.addView(space, new LinearLayout.LayoutParams(10, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);

        TextView decline = swipeButton("Decline", "#FF3B30", false);
        TextView accept = swipeButton("Accept", "#34C759", true);

        FrameLayout left = new FrameLayout(this);
        left.addView(decline, new FrameLayout.LayoutParams(220, 220, Gravity.CENTER));
        FrameLayout right = new FrameLayout(this);
        right.addView(accept, new FrameLayout.LayoutParams(220, 220, Gravity.CENTER));

        row.addView(left, new LinearLayout.LayoutParams(0, 600, 1f));
        row.addView(right, new LinearLayout.LayoutParams(0, 600, 1f));
        root.addView(row);

        setContentView(root);
        handler.postDelayed(watch, 500);
    }

    private TextView swipeButton(String text, String color, final boolean accept) {
        final TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor(color));
        t.setBackground(g);

        t.setOnTouchListener(new View.OnTouchListener() {
            float startY;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startY = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dy = e.getRawY() - startY;
                        if (dy < 0) v.setTranslationY(dy);
                        return true;
                    case MotionEvent.ACTION_UP:
                        float moved = startY - e.getRawY();
                        if (moved > 200 || Math.abs(moved) < 10) {
                            decide(accept);
                        } else {
                            v.animate().translationY(0).setDuration(150).start();
                        }
                        return true;
                }
                return false;
            }
        });
        return t;
    }

    private void decide(boolean accept) {
        if (done) return;
        done = true;
        if (CallService.instance != null) {
            if (accept) {
                CallService.instance.answer();
            } else {
                CallService.instance.hangUp();
            }
        }
        if (accept) {
            moveOn();
        } else {
            finish();
        }
    }

    private void moveOn() {
        android.content.Intent i = new android.content.Intent(this, CallActivity.class);
        i.putExtra("number", getIntent().getStringExtra("number"));
        i.putExtra("name", getIntent().getStringExtra("name"));
        startActivity(i);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(watch);
    }
}
