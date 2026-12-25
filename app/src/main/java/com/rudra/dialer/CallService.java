package com.rudra.dialer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;
import android.telecom.VideoProfile;

public class CallService extends InCallService {

    public static Call currentCall;
    public static CallService instance;
    public boolean muted = false;
    public boolean speaker = false;

    private final Call.Callback callback = new Call.Callback() {
        @Override
        public void onStateChanged(Call call, int state) {
            if (state != Call.STATE_DISCONNECTED) notifyCall();
        }
    };

    @Override
    public void onCallAdded(Call call) {
        instance = this;
        currentCall = call;
        muted = false;
        speaker = false;
        call.registerCallback(callback);
        notifyCall();
        startActivity(screen(call));
    }

    @Override
    public void onCallRemoved(Call call) {
        call.unregisterCallback(callback);
        if (call == currentCall) {
            currentCall = null;
            getSystemService(NotificationManager.class).cancel(77);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    private Intent screen(Call call) {
        boolean ringing = call.getState() == Call.STATE_RINGING;
        Intent i = new Intent(this, ringing ? IncomingCallActivity.class : CallActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return i;
    }

    public static String numberOf(Call call) {
        if (call == null || call.getDetails().getHandle() == null) return "Unknown";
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
        if (currentCall != null) currentCall.answer(VideoProfile.STATE_AUDIO_ONLY);
    }

    public void hangUp() {
        if (currentCall == null) return;
        if (currentCall.getState() == Call.STATE_RINGING) currentCall.reject(false, null);
        else currentCall.disconnect();
    }

    public void toggleMute() {
        muted = !muted;
        setMuted(muted);
    }

    public void toggleSpeaker() {
        speaker = !speaker;
        setAudioRoute(speaker ? CallAudioState.ROUTE_SPEAKER : CallAudioState.ROUTE_WIRED_OR_EARPIECE);
    }

    public static void handle(String action) {
        if (instance == null) return;
        if ("answer".equals(action)) instance.answer();
        if ("hangup".equals(action)) instance.hangUp();
        if ("mute".equals(action)) instance.toggleMute();
        if ("speaker".equals(action)) instance.toggleSpeaker();
    }

    private Notification.Action button(String label, String action, int code) {
        Intent i = new Intent(this, CallReceiver.class).setAction(action);
        PendingIntent p = PendingIntent.getBroadcast(this, code, i, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, label, p).build();
    }

    private void notifyCall() {
        if (currentCall == null) return;
        boolean ringing = currentCall.getState() == Call.STATE_RINGING;
        String channel = ringing ? "incoming" : "ongoing";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(channel, channel,
                ringing ? NotificationManager.IMPORTANCE_HIGH : NotificationManager.IMPORTANCE_LOW));

        String number = numberOf(currentCall);
        String name = nameFor(this, number);
        Notification.Builder b = new Notification.Builder(this, channel)
                .setSmallIcon(R.drawable.ic_call)
                .setContentTitle(name.length() > 0 ? name : number)
                .setContentText(ringing ? "Incoming call" : "Ongoing call")
                .setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, ringing ? 1 : 2,
                        screen(currentCall), PendingIntent.FLAG_IMMUTABLE));
        if (ringing) {
            b.addAction(button("Answer", "answer", 3));
            b.addAction(button("Decline", "hangup", 4));
        } else {
            b.addAction(button("Speaker", "speaker", 5));
            b.addAction(button("Mute", "mute", 6));
            b.addAction(button("Hang up", "hangup", 4));
        }
        nm.notify(77, b.build());
    }
}
