package kr.jijanggo.callcard;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.graphics.BitmapFactory;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    static final int RED = Color.parseColor("#C0392B");
    static final int GRAY = Color.parseColor("#6B7079");

    private Store s;
    private LinearLayout root;
    private TextView status, history;
    private EditText eCompany, eName, ePhone, eLink, eIn, eOut, eMiss;
    private ImageView preview;
    private CheckBox cAttach, cEnabled, cUnknown, cOnce, cMissed, cOutgoing, cStable;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Store(this);
        Notifier.channels(this);
        getWindow().setStatusBarColor(RED);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#F3F4F6"));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(40));
        sv.addView(root);
        setContentView(sv);

        TextView title = text("지장고 명함문자", 24, Color.BLACK, true);
        root.addView(title);
        TextView sub = text("통화가 끝나면 명함 문자를 보낼지 물어봐요. 전송은 직접 눌러요.", 14, GRAY, false);
        root.addView(sub);

        LinearLayout c0 = card("상태");
        status = text("", 14, Color.BLACK, false);
        c0.addView(status);
        cEnabled = check(c0, "사용하기", s.enabled());
        c0.addView(button("① 권한 허락하기", v -> askPermissions(), true));
        c0.addView(button("② 배터리 절약에서 빼기", v -> askBattery(), false));
        cStable = check(c0, "안정 모드 (알림줄에 '대기 중'이 항상 떠 있어요. 알림이 잘 안 뜰 때 켜세요)", s.stable());
        cStable.setOnCheckedChangeListener((x, on) -> { s.setFlag("stable", on); applyStable(); });
        c0.addView(button("시험해 보기 (가짜 번호로 알림 띄우기)", v -> {
            Notifier.ask(this, "010-0000-0000", Store.INCOMING);
            Toast.makeText(this, "알림줄을 내려서 확인해 보세요", Toast.LENGTH_LONG).show();
        }, false));

        LinearLayout c1 = card("내 정보");
        eCompany = field(c1, "상호 → {상호}", s.company(), false);
        eName = field(c1, "이름 → {이름}", s.name(), false);
        ePhone = field(c1, "연락처 → {연락처}", s.phone(), false);
        eLink = field(c1, "명함 링크 → {링크}", s.link(), false);
        c1.addView(button("명함 링크 열어 보기", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(eLink.getText().toString().trim()))); }
            catch (Exception e) { Toast.makeText(this, "링크를 열 수 없어요", Toast.LENGTH_SHORT).show(); }
        }, false));

        LinearLayout cImg = card("명함 그림");
        cAttach = check(cImg, "문자에 명함 그림 붙이기 (사진 문자로 보내요)", s.attachImage());
        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setMaxHeight(dp(360));
        cImg.addView(preview);
        cImg.addView(button("그림 바꾸기 (갤러리에서 고르기)", v -> {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
            pick.setType("image/*");
            try { startActivityForResult(Intent.createChooser(pick, "명함 그림 고르기"), 9); }
            catch (Exception e) { Toast.makeText(this, "갤러리를 열 수 없어요", Toast.LENGTH_SHORT).show(); }
        }, false));
        cImg.addView(button("기본 그림으로", v -> { ImageProvider.resetDefault(this); showPreview(); }, false));

        LinearLayout c2 = card("보낼 문구");
        c2.addView(text("{상호} {이름} {연락처} {링크} 자리는 위 내 정보로 바뀌어요", 13, GRAY, false));
        eIn = field(c2, "받은 전화", s.template(Store.INCOMING), true);
        eOut = field(c2, "건 전화", s.template(Store.OUTGOING), true);
        eMiss = field(c2, "부재중 전화", s.template(Store.MISSED), true);
        c2.addView(button("기본 문구로 되돌리기", v -> {
            eIn.setText(Store.D_IN); eOut.setText(Store.D_OUT); eMiss.setText(Store.D_MISS);
        }, false));

        LinearLayout c3 = card("언제 물어볼까요");
        cUnknown = check(c3, "연락처에 저장 안 된 번호만", s.unknownOnly());
        cOnce = check(c3, "같은 번호는 하루 한 번만", s.oncePerDay());
        cOutgoing = check(c3, "내가 건 전화도 (통화가 된 경우)", s.askOutgoing());
        cMissed = check(c3, "부재중·거절한 전화도", s.askMissed());

        root.addView(button("저장하기", v -> save(), true));

        LinearLayout c4 = card("최근 기록 (30일, 이 폰에만 저장)");
        history = text("", 13, Color.BLACK, false);
        c4.addView(history);

        TextView foot = text("지장고부동산중개법인(주) · 지장고 도구함", 12, GRAY, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(16), 0, 0);
        root.addView(foot);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void save() {
        s.put("company", eCompany.getText().toString().trim());
        s.put("name", eName.getText().toString().trim());
        s.put("phone", ePhone.getText().toString().trim());
        s.put("link", eLink.getText().toString().trim());
        s.put("t_in", eIn.getText().toString());
        s.put("t_out", eOut.getText().toString());
        s.put("t_miss", eMiss.getText().toString());
        s.setFlag("enabled", cEnabled.isChecked());
        s.setFlag("attachImage", cAttach.isChecked());
        s.setFlag("unknownOnly", cUnknown.isChecked());
        s.setFlag("oncePerDay", cOnce.isChecked());
        s.setFlag("askOutgoing", cOutgoing.isChecked());
        s.setFlag("askMissed", cMissed.isChecked());
        Toast.makeText(this, "저장했어요", Toast.LENGTH_SHORT).show();
        refresh();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 9 && res == RESULT_OK && data != null && data.getData() != null) {
            if (ImageProvider.setFrom(this, data.getData())) {
                Toast.makeText(this, "명함 그림을 바꿨어요", Toast.LENGTH_SHORT).show();
                showPreview();
            } else Toast.makeText(this, "그림을 가져오지 못했어요", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPreview() {
        ImageProvider.ensure(this);
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            preview.setImageBitmap(BitmapFactory.decodeFile(ImageProvider.file(this).getAbsolutePath(), o));
        } catch (Exception ignored) { }
    }

    private void applyStable() {
        Intent i = new Intent(this, CallService.class);
        if (s.stable()) {
            try { startForegroundService(i); } catch (Exception e) { Toast.makeText(this, "안정 모드를 켤 수 없어요", Toast.LENGTH_SHORT).show(); }
        } else {
            stopService(i);
        }
    }

    private String[] needed() {
        List<String> l = new ArrayList<>();
        l.add(Manifest.permission.READ_PHONE_STATE);
        l.add(Manifest.permission.READ_CALL_LOG);
        l.add(Manifest.permission.READ_CONTACTS);
        if (Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS);
        return l.toArray(new String[0]);
    }

    private boolean allGranted() {
        for (String p : needed()) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    private void askPermissions() {
        if (allGranted()) { Toast.makeText(this, "권한이 모두 허락되어 있어요", Toast.LENGTH_SHORT).show(); return; }
        requestPermissions(needed(), 7);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (!allGranted()) {
            Toast.makeText(this, "허락 안 된 권한이 있어요. 앱 정보 > 권한에서 직접 켜 주세요", Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) { }
        }
        refresh();
    }

    private boolean batteryFree() {
        PowerManager pm = getSystemService(PowerManager.class);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void askBattery() {
        if (batteryFree()) { Toast.makeText(this, "이미 배터리 절약에서 빠져 있어요", Toast.LENGTH_SHORT).show(); return; }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void refresh() {
        String st = (allGranted() ? "✔ 권한 허락됨" : "✖ 권한 필요 → ① 버튼") + "\n"
                + (batteryFree() ? "✔ 배터리 절약 예외" : "✖ 배터리 절약 중 → ② 버튼") + "\n"
                + (s.enabled() ? "✔ 사용 중" : "✖ 꺼져 있음");
        status.setText(st);
        history.setText(s.historyText());
        showPreview();
        if (s.stable()) applyStable();
    }

    // ---------- 화면 부품 ----------
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String t, int sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setPadding(0, dp(4), 0, dp(4));
        return v;
    }

    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(16));
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        c.setLayoutParams(lp);
        c.addView(text(title, 16, RED, true));
        root.addView(c);
        return c;
    }

    private EditText field(LinearLayout parent, String label, String value, boolean multi) {
        parent.addView(text(label, 13, GRAY, true));
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextSize(15);
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setSingleLine(true);
        }
        parent.addView(e);
        return e;
    }

    private CheckBox check(LinearLayout parent, String label, boolean on) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setTextSize(15);
        c.setChecked(on);
        c.setButtonTintList(android.content.res.ColorStateList.valueOf(RED));
        parent.addView(c);
        return c;
    }

    private Button button(String label, View.OnClickListener l, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (primary) { bg.setColor(RED); b.setTextColor(Color.WHITE); }
        else { bg.setColor(Color.parseColor("#F9EBEA")); b.setTextColor(RED); }
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }
}
