package com.rudra.dialer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telecom.Call;
import android.telecom.VideoProfile;

public class CallActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Call call = CallService.currentCall;
        if (call == null) return;
        String a = intent.getAction();
        if ("answer".equals(a)) {
            call.answer(VideoProfile.STATE_AUDIO_ONLY);
        } else if ("decline".equals(a)) {
            if (call.getState() == Call.STATE_RINGING) call.reject(false, null);
            else call.disconnect();
        }
    }
}
