package kr.jijanggo.callcard;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Telephony;
import android.widget.Toast;

public class SendActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        String number = in.getStringExtra("number");
        int kind = in.getIntExtra("kind", Store.INCOMING);
        getSystemService(NotificationManager.class).cancel(in.getIntExtra("nid", 0));
        Store s = new Store(this);
        String body = s.body(kind);
        String digits = Store.digits(number);
        boolean done = false;

        if (s.attachImage()) {
            try {
                ImageProvider.ensure(this);
                Intent mms = new Intent(Intent.ACTION_SEND);
                mms.setType("image/jpeg");
                mms.putExtra(Intent.EXTRA_STREAM, ImageProvider.URI);
                mms.setClipData(ClipData.newRawUri("card", ImageProvider.URI));
                mms.putExtra("address", digits);
                mms.putExtra("sms_body", body);
                mms.putExtra(Intent.EXTRA_TEXT, body);
                mms.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                String pkg = Telephony.Sms.getDefaultSmsPackage(this);
                if (pkg != null) mms.setPackage(pkg);
                startActivity(mms);
                s.log(number, kind, "그림 문자 창 열기");
                done = true;
            } catch (Exception ignored) { }
        }
        if (!done) {
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(digits)));
            sms.putExtra("sms_body", body);
            try {
                startActivity(sms);
                s.log(number, kind, "문자 창 열기");
            } catch (Exception e) {
                Toast.makeText(this, "문자 앱을 열 수 없어요", Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}
