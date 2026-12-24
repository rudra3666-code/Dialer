package com.rudra.dialer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;
import android.telecom.VideoProfile;

public class CallService extends InCallService {

    public static final String ACTION_HANGUP = "com.rudra.dialer.HANGUP";
    public static final String ACTION_MUTE = "com.rudra.dialer.MUTE";
    public static final String ACTION_SPEAKER = "com.rudra.dialer.SPEAKER";
    public static final String ACTION_ANSWER = "com.rudra.dialer.ANSWER";
    private static final String CHANNEL = "ongoing_call";
    private static final String CHANNEL_RING = "incoming_call";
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
            } else if (ACTION_ANSWER.equals(a)) {
                answer();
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
        f.addAction(ACTION_ANSWER);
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

        boolean ringing = call.getState() == Call.STATE_RINGING;
        Intent i = new Intent(this, ringing ? IncomingCallActivity.class : CallActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("number", numberOf(call));
        i.putExtra("name", nameFor(this, numberOf(call)));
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

    public static String nameFor(Context ctx, String number) {
        if (number == null || number.length() < 3) return "";
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    Uri.encode(number));
            Cursor c = ctx.getContentResolver().query(uri,
                    new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
            String name = "";
            if (c != null) {
                if (c.moveToFirst()) name = c.getString(0);
                c.close();
            }
            return name == null ? "" : name;
        } catch (Exception e) {
            return "";
        }
    }

    public void answer() {
        if (currentCall != null) {
            currentCall.answer(VideoProfile.STATE_AUDIO_ONLY);
        }
    }

    public void hangUp() {
        if (currentCall != null) {
            if (currentCall.getState() == Call.STATE_RINGING) {
                currentCall.reject(false, null);
            } else {
                currentCall.disconnect();
            }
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
        if (currentCall == null) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Ongoing call",
                    NotificationManager.IMPORTANCE_LOW));
            nm.createNotificationChannel(new NotificationChannel(CHANNEL_RING, "Incoming call",
                    NotificationManager.IMPORTANCE_HIGH));
        }

        String number = numberOf(currentCall);
        String name = nameFor(this, number);
        String title = name.length() > 0 ? name : number;
        boolean ringing = currentCall.getState() == Call.STATE_RINGING;

        Intent open = new Intent(this, ringing ? IncomingCallActivity.class : CallActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra("number", number);
        open.putExtra("name", name);
        PendingIntent openPi = PendingIntent.getActivity(this, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, ringing ? CHANNEL_RING : CHANNEL)
                : new Notification.Builder(this);

        b.setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle(title)
                .setContentText(ringing ? "Incoming call" : "Ongoing call")
                .setOngoing(true)
                .setContentIntent(openPi);

        if (ringing) {
            b.addAction(new Notification.Action.Builder(null, "Answer",
                    action(ACTION_ANSWER, 5)).build());
            b.addAction(new Notification.Action.Builder(null, "Decline",
                    action(ACTION_HANGUP, 4)).build());
        } else {
            b.setUsesChronometer(true);
            b.addAction(new Notification.Action.Builder(null, "Speaker",
                    action(ACTION_SPEAKER, 2)).build());
            b.addAction(new Notification.Action.Builder(null, "Mute",
                    action(ACTION_MUTE, 3)).build());
            b.addAction(new Notification.Action.Builder(null, "Hang up",
                    action(ACTION_HANGUP, 4)).build());
        }

        nm.notify(NOTIF_ID, b.build());
    }
}
