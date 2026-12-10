package kr.jijanggo.callcard;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SkipReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        c.getSystemService(NotificationManager.class).cancel(in.getIntExtra("nid", 0));
        new Store(c).log(in.getStringExtra("number"), in.getIntExtra("kind", Store.INCOMING), "안 보냄");
    }
}
