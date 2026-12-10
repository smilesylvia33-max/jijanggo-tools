package kr.jijanggo.callcard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(in.getAction())) return;
        if (new Store(c).stable()) {
            try { c.startForegroundService(new Intent(c, CallService.class)); } catch (Exception ignored) { }
        }
    }
}
