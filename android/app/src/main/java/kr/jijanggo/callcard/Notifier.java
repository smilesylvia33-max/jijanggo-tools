package kr.jijanggo.callcard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

public class Notifier {
    static final String CH_ASK = "ask";
    static final String CH_WATCH = "watch";

    static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel a = new NotificationChannel(CH_ASK, "명함 문자 묻기", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("통화가 끝나면 명함 문자를 보낼지 묻습니다");
        nm.createNotificationChannel(a);
        NotificationChannel w = new NotificationChannel(CH_WATCH, "안정 모드 대기", NotificationManager.IMPORTANCE_MIN);
        nm.createNotificationChannel(w);
    }

    static int id(String number) { return Math.abs(Store.digits(number).hashCode()) % 100000 + 100; }

    static void ask(Context c, String number, int kind) {
        channels(c);
        int nid = id(number);
        Intent send = new Intent(c, SendActivity.class)
                .putExtra("number", number).putExtra("kind", kind).putExtra("nid", nid)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent ps = PendingIntent.getActivity(c, nid, send,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent skip = new Intent(c, SkipReceiver.class)
                .putExtra("number", number).putExtra("kind", kind).putExtra("nid", nid);
        PendingIntent pk = PendingIntent.getBroadcast(c, nid, skip,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CH_ASK)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("명함 문자 보낼까요?")
                .setContentText(Store.pretty(number) + " · " + Store.kindLabel(kind))
                .setContentIntent(ps)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_RECOMMENDATION)
                .addAction(new Notification.Action.Builder(null, "보내기", ps).build())
                .addAction(new Notification.Action.Builder(null, "안 보냄", pk).build())
                .build();
        try { c.getSystemService(NotificationManager.class).notify(nid, n); } catch (SecurityException ignored) { }
    }

    static Notification watch(Context c) {
        channels(c);
        PendingIntent open = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(c, CH_WATCH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("지장고 명함문자 대기 중")
                .setContentText("통화가 끝나면 명함 문자를 물어봐요")
                .setContentIntent(open)
                .setOngoing(true)
                .build();
    }
}
