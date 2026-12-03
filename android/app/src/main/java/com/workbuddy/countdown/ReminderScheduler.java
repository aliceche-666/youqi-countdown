package com.workbuddy.countdown;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

/**
 * 统一的闹钟注册中心。App 在前台同步时与开机广播恢复时共用同一套逻辑，
 * 并把最近一次同步的原始数据持久化到 SharedPreferences，供重启后恢复。
 */
public final class ReminderScheduler {

    public static final String PREFS_NAME = "youqi_prefs";
    public static final String KEY_REMINDERS = "reminders_json";
    public static final String KEY_TODO_REMINDERS = "todo_reminders_json";

    private ReminderScheduler() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** App 同步倒数日提醒：持久化 + 注册系统闹钟。 */
    public static void scheduleAll(Context c, String json) {
        try {
            prefs(c).edit().putString(KEY_REMINDERS, json).apply();
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            JSONArray arr = new JSONArray(json);
            int max = 30;
            for (int i = 0; i < arr.length() && i < max; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean remind = o.optBoolean("remind", false);
                String id = o.optString("id", "e" + i);
                int reqCode = stableId(id);
                PendingIntent pi = pendingIntentFor(c, reqCode, o.optString("name", "倒数日"),
                        o.optString("occDate", o.optString("date", "")), o.optInt("lead", 0),
                        o.optString("anniv", ""));
                if (!remind) { am.cancel(pi); continue; }
                long trigger = computeTrigger(o);
                if (trigger <= 0) { am.cancel(pi); continue; }
                setAlarm(c, am, trigger, pi);
            }
        } catch (Exception ignored) {
            // 同步失败不应打断页面
        }
    }

    /** App 同步待办提醒：持久化 + 注册系统闹钟。 */
    public static void scheduleTodos(Context c, String json) {
        try {
            prefs(c).edit().putString(KEY_TODO_REMINDERS, json).apply();
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            JSONArray arr = new JSONArray(json);
            int max = 50;
            for (int i = 0; i < arr.length() && i < max; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "t" + i);
                int reqCode = 200000 + stableId("todo:" + id);
                PendingIntent pi = todoPendingIntent(c, reqCode, o.optString("name", "待办"));
                long trigger = o.optLong("remindAt", 0L);
                boolean done = o.optBoolean("done", false);
                if (done || trigger <= 0 || trigger <= System.currentTimeMillis()) {
                    am.cancel(pi);
                    continue;
                }
                setAlarm(c, am, trigger, pi);
            }
        } catch (Exception ignored) {
            // 同步失败不应打断页面
        }
    }

    /** 开机 / 升级后无需打开 App 即可恢复全部闹钟。 */
    public static void restore(Context c) {
        SharedPreferences p = prefs(c);
        String r = p.getString(KEY_REMINDERS, null);
        if (r != null) scheduleAll(c, r);
        String t = p.getString(KEY_TODO_REMINDERS, null);
        if (t != null) scheduleTodos(c, t);
    }

    private static PendingIntent todoPendingIntent(Context c, int reqCode, String name) {
        Intent intent = new Intent(c, ReminderReceiver.class);
        intent.setAction(ReminderReceiver.ACTION_REMIND);
        intent.putExtra(ReminderReceiver.EXTRA_ID, reqCode);
        intent.putExtra(ReminderReceiver.EXTRA_TITLE, "待办提醒");
        intent.putExtra(ReminderReceiver.EXTRA_TEXT, "该处理了：" + name);
        return broadcast(c, reqCode, intent);
    }

    private static PendingIntent pendingIntentFor(Context c, int reqCode, String name, String date,
                                                  int lead, String anniv) {
        Intent intent = new Intent(c, ReminderReceiver.class);
        intent.setAction(ReminderReceiver.ACTION_REMIND);
        intent.putExtra(ReminderReceiver.EXTRA_ID, reqCode);
        intent.putExtra(ReminderReceiver.EXTRA_TITLE, "倒数日提醒");
        String when = date + (lead > 0 ? (" · 提前" + lead + "天") : " · 就是今天");
        String annivText = (anniv == null || anniv.isEmpty()) ? "" : (" · " + anniv);
        intent.putExtra(ReminderReceiver.EXTRA_TEXT, name + annivText + when);
        return broadcast(c, reqCode, intent);
    }

    private static PendingIntent broadcast(Context c, int reqCode, Intent intent) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, reqCode, intent, flags);
    }

    private static long computeTrigger(JSONObject o) {
        long nextMs = o.optLong("nextTriggerMs", 0L);
        if (nextMs > 0) {
            return nextMs > System.currentTimeMillis() ? nextMs : 0;
        }
        String date = o.optString("date", "");
        String[] p = date.split("-");
        if (p.length != 3) return 0;
        int y, m, d;
        try {
            y = Integer.parseInt(p[0]); m = Integer.parseInt(p[1]); d = Integer.parseInt(p[2]);
        } catch (Exception e) { return 0; }

        String time = o.optString("time", "");
        int hh = 9, mm = 0;
        if (time.matches("([01]\\d|2[0-3]):[0-5]\\d")) {
            String[] tp = time.split(":");
            hh = Integer.parseInt(tp[0]); mm = Integer.parseInt(tp[1]);
        }

        int lead = o.optInt("lead", 0);
        if (lead < 0) lead = 0;
        if (lead > 30) lead = 30;

        Calendar now = Calendar.getInstance();
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hh);
        cal.set(Calendar.MINUTE, mm);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        boolean repeat = o.optBoolean("repeat", false);
        boolean monthly = o.optBoolean("monthly", false);
        if (repeat) {
            cal.set(Calendar.YEAR, now.get(Calendar.YEAR));
            cal.set(Calendar.MONTH, m - 1);
            cal.set(Calendar.DAY_OF_MONTH, d);
            cal.add(Calendar.DAY_OF_MONTH, -lead);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.YEAR, 1);
        } else if (monthly) {
            long nowMs = System.currentTimeMillis();
            for (int k = 0; k < 24; k++) {
                int yy = cal.get(Calendar.YEAR);
                int monthIdx = cal.get(Calendar.MONTH);
                int last = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
                cal.set(Calendar.DAY_OF_MONTH, Math.min(d, last));
                cal.add(Calendar.DAY_OF_MONTH, -lead);
                if (cal.getTimeInMillis() > nowMs) return cal.getTimeInMillis();
                cal.set(Calendar.YEAR, yy);
                cal.set(Calendar.MONTH, monthIdx + 1);
                cal.set(Calendar.DAY_OF_MONTH, 1);
                cal.set(Calendar.HOUR_OF_DAY, hh);
                cal.set(Calendar.MINUTE, mm);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
            }
            return 0;
        } else {
            cal.set(Calendar.YEAR, y);
            cal.set(Calendar.MONTH, m - 1);
            cal.set(Calendar.DAY_OF_MONTH, d);
            cal.add(Calendar.DAY_OF_MONTH, -lead);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) return 0;
        }
        return cal.getTimeInMillis();
    }

    private static void setAlarm(Context c, AlarmManager am, long trigger, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            boolean exact = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) exact = am.canScheduleExactAlarms();
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, trigger, pi);
        }
    }

    static int stableId(String id) {
        int h = 0;
        for (int i = 0; i < id.length(); i++) h = h * 31 + id.charAt(i);
        return 1000 + Math.abs(h % 100000);
    }
}
