package com.rudra.dialer;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class CallActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView top, status, title, avatarView, audioText;
    private ImageView mute, speaker, hold;
    private LinearLayout buttons, pad;
    private String shown = "";

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            CallService service = CallService.instance;
            if (CallService.currentCall == null && service != null && !service.getCalls().isEmpty()) {
                CallService.currentCall = service.getCalls().get(0);
            }
            Call call = CallService.currentCall;
            if (call == null) {
                finish();
                return;
            }
            update(call);
            handler.postDelayed(this, 500);
        }
    };

    private void update(Call call) {
        String number = CallService.numberOf(call);
        if (!number.equals(shown)) {
            shown = number;
            String name = CallService.nameFor(this, number);
            title.setText(name.length() > 0 ? name : number);
            avatarView.setText(CallUi.avatar(this, name).getText());
        }
        String time = "";
        int state = call.getState();
        if (state == Call.STATE_ACTIVE) {
            long s = (System.currentTimeMillis() - call.getDetails().getConnectTimeMillis()) / 1000;
            time = String.format(Locale.US, " • %02d:%02d", s / 60, s % 60);
        }
        String label = state == Call.STATE_ACTIVE ? "Active Call"
                : state == Call.STATE_HOLDING ? "On Hold" : "Calling...";
        top.setText("Ongoing Call" + time);
        status.setText("●  " + label + time);
        paint(hold, CallUi.PAUSE, state == Call.STATE_HOLDING);

        CallService service = CallService.instance;
        if (service == null) return;
        paint(mute, CallUi.MIC, service.muted);
        CallAudioState audio = service.getCallAudioState();
        if (audio == null) return;
        int route = audio.getRoute();
        paint(speaker, CallUi.SPEAKER, route == CallAudioState.ROUTE_SPEAKER);
        audioText.setText(route == CallAudioState.ROUTE_BLUETOOTH ? "Bluetooth"
                : route == CallAudioState.ROUTE_SPEAKER ? "Speaker"
                : route == CallAudioState.ROUTE_WIRED_HEADSET ? "Headset" : "Earpiece");
    }

    private void paint(ImageView v, String icon, boolean on) {
        v.setImageDrawable(CallUi.icon(icon, on ? Color.BLACK : Color.WHITE));
        v.setBackground(CallUi.oval(on ? Color.WHITE : CallUi.GLASS));
    }

    private int dp(int v) {
        return CallUi.dp(this, v);
    }

    private ImageView cell(LinearLayout row, String icon, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        ImageView button = CallUi.circle(this, icon, CallUi.GLASS, 22);
        box.addView(button, new LinearLayout.LayoutParams(dp(72), dp(72)));
        TextView t = CallUi.text(this, label, 14, Color.WHITE);
        t.setPadding(0, dp(8), 0, 0);
        box.addView(t);
        TextView small = CallUi.text(this, "", 11, CallUi.GREY);
        box.addView(small);
        if (label.equals("Audio")) audioText = small;
        row.addView(box, new LinearLayout.LayoutParams(0, -2, 1f));
        return button;
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = CallUi.screen(this);
        top = CallUi.text(this, "", 14, CallUi.GREY);
        root.addView(top);
        avatarView = CallUi.avatar(this, "");
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(112), dp(112));
        ap.topMargin = dp(28);
        root.addView(avatarView, ap);
        title = CallUi.text(this, "", 30, Color.WHITE);
        title.setPadding(0, dp(16), 0, dp(4));
        root.addView(title);
        status = CallUi.text(this, "", 16, CallUi.GREY);
        root.addView(status);
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.VERTICAL);
        LinearLayout first = row(buttons);
        mute = cell(first, CallUi.MIC, "Mute");
        ImageView keypad = cell(first, CallUi.DOTS, "Keypad");
        speaker = cell(first, CallUi.SPEAKER, "Speaker");
        LinearLayout second = row(buttons);
        hold = cell(second, CallUi.PAUSE, "Hold");
        ImageView audio = cell(second, CallUi.BT, "Audio");
        ImageView addCall = cell(second, CallUi.ADD, "Add Call");
        root.addView(buttons, new LinearLayout.LayoutParams(-1, -2));

        pad = new LinearLayout(this);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setVisibility(View.GONE);
        LinearLayout line = null;
        String keys = "123456789*0#";
        for (int i = 0; i < keys.length(); i++) {
            if (i % 3 == 0) line = row(pad);
            final char c = keys.charAt(i);
            TextView key = CallUi.text(this, String.valueOf(c), 26, Color.WHITE);
            key.setOnClickListener(v -> {
                Call call = CallService.currentCall;
                if (call == null) return;
                call.playDtmfTone(c);
                handler.postDelayed(call::stopDtmfTone, 150);
            });
            line.addView(key, new LinearLayout.LayoutParams(0, dp(52), 1f));
        }
        TextView hide = CallUi.text(this, "Hide keypad", 14, CallUi.GREY);
        hide.setPadding(0, dp(8), 0, 0);
        hide.setOnClickListener(v -> {
            pad.setVisibility(View.GONE);
            buttons.setVisibility(View.VISIBLE);
        });
        pad.addView(hide);
        root.addView(pad, new LinearLayout.LayoutParams(-1, -2));

        keypad.setOnClickListener(v -> {
            buttons.setVisibility(View.GONE);
            pad.setVisibility(View.VISIBLE);
        });
        mute.setOnClickListener(v -> CallService.handle("mute"));
        speaker.setOnClickListener(v -> route(true));
        audio.setOnClickListener(v -> route(false));
        hold.setOnClickListener(v -> {
            Call call = CallService.currentCall;
            if (call == null) return;
            if (call.getState() == Call.STATE_HOLDING) call.unhold();
            else call.hold();
        });
        addCall.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));

        ImageView end = CallUi.circle(this, CallUi.END, CallUi.RED, 18);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(dp(76), dp(76));
        ep.topMargin = dp(28);
        root.addView(end, ep);
        root.addView(CallUi.text(this, "End Call", 14, Color.WHITE));
        end.setOnClickListener(v -> {
            CallService.handle("hangup");
            finish();
        });
        setContentView(root);
    }

    private void route(boolean speakerButton) {
        CallService service = CallService.instance;
        if (service == null || service.getCallAudioState() == null) return;
        int now = service.getCallAudioState().getRoute();
        int mask = service.getCallAudioState().getSupportedRouteMask();
        int next;
        if (speakerButton) {
            next = now == CallAudioState.ROUTE_SPEAKER
                    ? CallAudioState.ROUTE_WIRED_OR_EARPIECE : CallAudioState.ROUTE_SPEAKER;
        } else {
            boolean bluetooth = (mask & CallAudioState.ROUTE_BLUETOOTH) != 0;
            next = now != CallAudioState.ROUTE_BLUETOOTH && bluetooth
                    ? CallAudioState.ROUTE_BLUETOOTH : CallAudioState.ROUTE_WIRED_OR_EARPIECE;
        }
        service.setAudioRoute(next);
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
