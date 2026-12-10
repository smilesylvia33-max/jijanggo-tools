package kr.jijanggo.callcard;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.telephony.TelephonyManager;

public class CallService extends Service {
    private CallReceiver receiver;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, Notifier.watch(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, Notifier.watch(this));
        }
        if (receiver == null) {
            receiver = new CallReceiver();
            IntentFilter f = new IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
            else registerReceiver(receiver, f);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (receiver != null) { try { unregisterReceiver(receiver); } catch (Exception ignored) { } receiver = null; }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}
