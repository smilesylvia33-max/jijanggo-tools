package kr.jijanggo.callcard;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Store {
    public static final int INCOMING = 1, OUTGOING = 2, MISSED = 3;

    public static final String D_COMPANY = "지장고부동산중개법인(주)";
    public static final String D_NAME = "이사 김지영";
    public static final String D_PHONE = "010-8038-0049";
    public static final String D_LINK = "https://jijanggo-tools.vercel.app/card/";
    public static final String D_IN = "안녕하세요 {상호} {이름}입니다\n전화 주셔서 감사합니다\n제 명함과 사무소 안내 보내드려요\n{링크}";
    public static final String D_OUT = "안녕하세요 {상호} {이름}입니다\n통화 감사드립니다\n제 명함과 사무소 안내 보내드려요\n{링크}";
    public static final String D_MISS = "안녕하세요 {상호} {이름}입니다\n전화를 바로 받지 못해 죄송합니다\n확인하는 대로 다시 연락드릴게요\n{연락처}\n{링크}";

    private final SharedPreferences p;

    public Store(Context c) { p = c.getSharedPreferences("callcard", Context.MODE_PRIVATE); }

    public String get(String k, String d) { return p.getString(k, d); }
    public void put(String k, String v) { p.edit().putString(k, v).apply(); }
    public boolean flag(String k, boolean d) { return p.getBoolean(k, d); }
    public void setFlag(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }

    public String company() { return get("company", D_COMPANY); }
    public String name() { return get("name", D_NAME); }
    public String phone() { return get("phone", D_PHONE); }
    public String link() { return get("link", D_LINK); }

    public String template(int kind) {
        if (kind == OUTGOING) return get("t_out", D_OUT);
        if (kind == MISSED) return get("t_miss", D_MISS);
        return get("t_in", D_IN);
    }

    public String body(int kind) {
        return template(kind)
                .replace("{상호}", company())
                .replace("{이름}", name())
                .replace("{연락처}", phone())
                .replace("{링크}", link());
    }

    public static String kindLabel(int kind) {
        if (kind == OUTGOING) return "건 전화";
        if (kind == MISSED) return "부재중";
        return "받은 전화";
    }

    public boolean enabled() { return flag("enabled", true); }
    public boolean unknownOnly() { return flag("unknownOnly", true); }
    public boolean oncePerDay() { return flag("oncePerDay", true); }
    public boolean askMissed() { return flag("askMissed", true); }
    public boolean askOutgoing() { return flag("askOutgoing", true); }
    public boolean attachImage() { return flag("attachImage", true); }
    public boolean stable() { return flag("stable", false); }

    public long lastHandled() { return p.getLong("lastHandled", 0); }
    public void setLastHandled(long t) { p.edit().putLong("lastHandled", t).apply(); }

    private static String today() { return new SimpleDateFormat("yyyyMMdd", Locale.KOREA).format(new Date()); }

    public boolean askedToday(String number) { return today().equals(p.getString("ask_" + digits(number), "")); }
    public void markAsked(String number) { p.edit().putString("ask_" + digits(number), today()).apply(); }

    public static String digits(String n) { return n == null ? "" : n.replaceAll("[^0-9+]", ""); }

    public static String pretty(String n) {
        String d = digits(n);
        if (d.startsWith("+82")) d = "0" + d.substring(3);
        if (d.length() == 11) return d.substring(0, 3) + "-" + d.substring(3, 7) + "-" + d.substring(7);
        if (d.length() == 10 && d.startsWith("02")) return d.substring(0, 2) + "-" + d.substring(2, 6) + "-" + d.substring(6);
        if (d.length() == 10) return d.substring(0, 3) + "-" + d.substring(3, 6) + "-" + d.substring(6);
        if (d.length() == 9 && d.startsWith("02")) return d.substring(0, 2) + "-" + d.substring(2, 5) + "-" + d.substring(5);
        return d;
    }

    public void log(String number, int kind, String what) {
        try {
            JSONArray a = new JSONArray(p.getString("history", "[]"));
            JSONArray b = new JSONArray();
            long now = System.currentTimeMillis();
            long limit = now - 30L * 24 * 3600 * 1000;
            JSONObject o = new JSONObject();
            o.put("t", now); o.put("n", digits(number)); o.put("k", kind); o.put("w", what);
            b.put(o);
            for (int i = 0; i < a.length() && b.length() < 200; i++) {
                JSONObject x = a.getJSONObject(i);
                if (x.optLong("t") >= limit) b.put(x);
            }
            p.edit().putString("history", b.toString()).apply();
        } catch (Exception ignored) { }
    }

    public String historyText() {
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray a = new JSONArray(p.getString("history", "[]"));
            SimpleDateFormat f = new SimpleDateFormat("M/d HH:mm", Locale.KOREA);
            for (int i = 0; i < a.length() && i < 50; i++) {
                JSONObject x = a.getJSONObject(i);
                sb.append(f.format(new Date(x.optLong("t")))).append("  ")
                  .append(pretty(x.optString("n"))).append("  ")
                  .append(kindLabel(x.optInt("k"))).append("  ")
                  .append(x.optString("w")).append('\n');
            }
        } catch (Exception ignored) { }
        return sb.length() == 0 ? "아직 기록이 없어요" : sb.toString().trim();
    }
}
