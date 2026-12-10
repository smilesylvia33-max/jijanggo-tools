package kr.jijanggo.callcard;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CallLog;
import android.provider.ContactsContract;

public class CallLogic {
    public static void onCallEnded(Context c) {
        Store s = new Store(c);
        if (!s.enabled()) return;
        if (c.checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return;
        String number = null; int type = 0; long date = 0, dur = 0;
        try (Cursor cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                new String[]{CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION},
                null, null, CallLog.Calls.DATE + " DESC")) {
            if (cur == null || !cur.moveToFirst()) return;
            number = cur.getString(0); type = cur.getInt(1); date = cur.getLong(2); dur = cur.getLong(3);
        }
        long end = date + dur * 1000;
        if (System.currentTimeMillis() - end > 5 * 60 * 1000) return;
        if (date <= s.lastHandled()) return;
        s.setLastHandled(date);
        if (number == null || Store.digits(number).length() < 8) return;

        int kind;
        if (type == CallLog.Calls.INCOMING_TYPE) kind = Store.INCOMING;
        else if (type == CallLog.Calls.OUTGOING_TYPE) {
            if (dur <= 0 || !s.askOutgoing()) return;
            kind = Store.OUTGOING;
        } else if (type == CallLog.Calls.MISSED_TYPE || type == CallLog.Calls.REJECTED_TYPE) {
            if (!s.askMissed()) return;
            kind = Store.MISSED;
        } else return;

        if (s.unknownOnly() && isContact(c, number)) return;
        if (s.oncePerDay() && s.askedToday(number)) return;
        s.markAsked(number);
        Notifier.ask(c, number, kind);
    }

    static boolean isContact(Context c, String number) {
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return false;
        Uri u = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
        try (Cursor cur = c.getContentResolver().query(u, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null)) {
            return cur != null && cur.moveToFirst();
        } catch (Exception e) { return false; }
    }
}
