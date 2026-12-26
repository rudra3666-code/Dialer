package com.rudra.dialer;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.telecom.Call;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class IncomingCallActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String number;
    private String name;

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

    private int dp(int v) {
        return CallUi.dp(this, v);
    }

    private FrameLayout ringed(View inner, int size, int color) {
        FrameLayout frame = new FrameLayout(this);
        for (int i = 2; i >= 1; i--) {
            View ring = new View(this);
            GradientDrawable g = CallUi.oval(Color.TRANSPARENT);
            g.setStroke(dp(2), (color & 0x00FFFFFF) | (i == 1 ? 0x55000000 : 0x28000000));
            ring.setBackground(g);
            int s = dp(size + i * 24);
            frame.addView(ring, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        }
        frame.addView(inner, new FrameLayout.LayoutParams(dp(size), dp(size), Gravity.CENTER));
        return frame;
    }

    private LinearLayout column(View top, String label, int color, View.OnClickListener tap) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.addView(top);
        box.addView(CallUi.text(this, label, 14, color));
        box.setOnClickListener(tap);
        top.setOnClickListener(tap);
        return box;
    }

    private ImageView small(String icon) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(CallUi.icon(icon, CallUi.GREY));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        return v;
    }

    private void pair(LinearLayout root, View left, View right) {
        LinearLayout row = new LinearLayout(this);
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void declineAndOpen(Intent intent) {
        CallService.handle("hangup");
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No app found", Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        number = CallService.numberOf(CallService.currentCall);
        name = CallService.nameFor(this, number);
        String shown = name.length() > 0 ? name : number;

        LinearLayout root = CallUi.screen(this);
        root.addView(CallUi.text(this, "Incoming Call", 14, CallUi.GREY));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(170), dp(170));
        ap.topMargin = dp(12);
        root.addView(ringed(CallUi.avatar(this, name), 112, 0xFF3B8FD0), ap);
        root.addView(CallUi.text(this, shown, 30, Color.WHITE));
        root.addView(CallUi.text(this, "Incoming Call...", 16, CallUi.GREY));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        pair(root,
                column(small(CallUi.CLOCK), "Remind Me", CallUi.GREY, v -> declineAndOpen(
                        new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                                .putExtra(CalendarContract.Events.TITLE, "Call back " + shown)
                                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                                        System.currentTimeMillis() + 15 * 60 * 1000))),
                column(small(CallUi.MESSAGE), "Message", CallUi.GREY, v -> declineAndOpen(
                        new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))))));

        ImageView no = CallUi.circle(this, CallUi.END, CallUi.RED, 18);
        ImageView yes = CallUi.circle(this, CallUi.PHONE, CallUi.GREEN, 20);
        FrameLayout noFrame = new FrameLayout(this);
        noFrame.addView(no, new FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER));
        noFrame.setLayoutParams(new LinearLayout.LayoutParams(dp(128), dp(128)));
        FrameLayout yesFrame = ringed(yes, 76, CallUi.GREEN);
        yesFrame.setLayoutParams(new LinearLayout.LayoutParams(dp(128), dp(128)));

        LinearLayout decline = column(noFrame, "Decline", Color.WHITE, v -> {
            CallService.handle("hangup");
            finish();
        });
        LinearLayout accept = column(yesFrame, "Accept", Color.WHITE, v -> CallService.handle("answer"));
        no.setOnClickListener(v -> decline.performClick());
        yes.setOnClickListener(v -> accept.performClick());
        pair(root, decline, accept);
        setContentView(root);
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
