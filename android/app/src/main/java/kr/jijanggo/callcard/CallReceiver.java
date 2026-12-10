package kr.jijanggo.callcard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;

public class CallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (!TelephonyManager.EXTRA_STATE_IDLE.equals(state)) return;
        final Context app = context.getApplicationContext();
        final PendingResult pr = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try { CallLogic.onCallEnded(app); } catch (Exception ignored) { }
            finally { pr.finish(); }
        }, 2500);
    }
}
