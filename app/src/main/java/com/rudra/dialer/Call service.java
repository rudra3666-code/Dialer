package com.rudra.dialer;
import com.rudra.dialer.activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;

public class CallService extends InCallService {

    public static final String ACTION_HANGUP = "com.rudra.dialer.HANGUP";
    public static final String ACTION_MUTE = "com.rudra.dialer.MUTE";
    public static final String ACTION_SPEAKER = "com.rudra.dialer.SPEAKER";
    private static final String CHANNEL = "ongoing_call";
    private static final int NOTIF_ID = 77;

    public static Call currentCall;
    public static CallService instance;

    private boolean muted = false;
    private boolean speaker = false;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String a = intent.getAction();
            if (ACTION_HANGUP.equals(a)) {
                hangUp();
            } else if (ACTION_MUTE.equals(a)) {
                toggleMute();
            } else if (ACTION_SPEAKER.equals(a)) {
                toggleSpeaker();
            }
        }
    };

    private final Call.Callback callback = new Call.Callback() {
        @Override
        public void onStateChanged(Call call, int state) {
            if (state == Call.STATE_DISCONNECTED) {
                clear();
            } else {
                showNotification();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        IntentFilter f = new IntentFilter();
        f.addAction(ACTION_HANGUP);
        f.addAction(ACTION_MUTE);
        f.addAction(ACTION_SPEAKER);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, f);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(receiver);
        } catch (Exception ignored) {
        }
        instance = null;
    }

    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);
        currentCall = call;
        call.registerCallback(callback);
        showNotification();

        Intent i = new Intent(this, CallActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("number", numberOf(call));
        i.putExtra("name", "");
        startActivity(i);
    }

    @Override
    public void onCallRemoved(Call call) {
        super.onCallRemoved(call);
        call.unregisterCallback(callback);
        clear();
    }

    public static String numberOf(Call call) {
        if (call == null || call.getDetails() == null || call.getDetails().getHandle() == null) {
            return "";
        }
        return call.getDetails().getHandle().getSchemeSpecificPart();
    }

    public void hangUp() {
        if (currentCall != null) {
            currentCall.disconnect();
        }
    }

    public void toggleMute() {
        muted = !muted;
        setMuted(muted);
    }

    public void toggleSpeaker() {
        speaker = !speaker;
        setAudioRoute(speaker ? CallAudioState.ROUTE_SPEAKER : CallAudioState.ROUTE_EARPIECE);
    }

    private void clear() {
        currentCall = null;
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.cancel(NOTIF_ID);
    }

    private PendingIntent action(String act, int code) {
        Intent i = new Intent(act);
        i.setPackage(getPackageName());
        return PendingIntent.getBroadcast(this, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void showNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Ongoing call",
                    NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(this, CallActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra("number", numberOf(currentCall));
        open.putExtra("name", "");
        PendingIntent openPi = PendingIntent.getActivity(this, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);

        b.setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle(numberOf(currentCall))
                .setContentText("Ongoing call")
                .setOngoing(true)
                .setUsesChronometer(true)
                .setContentIntent(openPi)
                .addAction(new Notification.Action.Builder(null, "Speaker",
                        action(ACTION_SPEAKER, 2)).build())
                .addAction(new Notification.Action.Builder(null, "Mute",
                        action(ACTION_MUTE, 3)).build())
                .addAction(new Notification.Action.Builder(null, "Hang up",
                        action(ACTION_HANGUP, 4)).build());

        nm.notify(NOTIF_ID, b.build());
    }
}
