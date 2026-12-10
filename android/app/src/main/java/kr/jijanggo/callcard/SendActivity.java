package kr.jijanggo.callcard;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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
        Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(Store.digits(number))));
        sms.putExtra("sms_body", s.body(kind));
        try {
            startActivity(sms);
            s.log(number, kind, "문자 창 열기");
        } catch (Exception e) {
            Toast.makeText(this, "문자 앱을 열 수 없어요", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
