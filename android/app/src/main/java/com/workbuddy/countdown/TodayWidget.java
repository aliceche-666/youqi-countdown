package com.workbuddy.countdown;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** 桌面小组件：显示最近倒数日 / 待办，点击打开 App。 */
public class TodayWidget extends AppWidgetProvider {

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, TodayWidget.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews views = build(c);
        for (int id : ids) m.updateAppWidget(id, views);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (intent != null && (Intent.ACTION_DATE_CHANGED.equals(intent.getAction())
                || Intent.ACTION_TIME_CHANGED.equals(intent.getAction()))) {
            refresh(c);
        }
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] appWidgetIds) {
        RemoteViews views = build(c);
        for (int id : appWidgetIds) m.updateAppWidget(id, views);
    }

    private static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_layout);

        String num = "—", unit = "天", name = "", sub = "", date = "";
        try {
            SharedPreferences p = c.getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE);
            String raw = p.getString("widget_data", null);
            if (raw != null) {
                JSONObject o = new JSONObject(raw);
                date = o.optString("date", "");
                JSONObject item = o.optJSONObject("item");
                if (item != null && item.length() > 0) {
                    int d = daysFromIso(item.optString("iso", ""));
                    num = d > 0 ? String.valueOf(d) : (d == 0 ? "今天" : "0");
                    unit = d > 0 ? "天" : "";
                    name = item.optString("name", "");
                    String meta = item.optString("meta", "");
                    if (!meta.isEmpty()) sub = meta;
                }
                JSONObject todo = o.optJSONObject("todo");
                if (todo != null && todo.length() > 0) {
                    int td = daysFromIso(todo.optString("iso", ""));
                    String tname = todo.optString("name", "");
                    String tail = "待办 " + tname + (td > 0 ? " · " + td + "天" : (td == 0 ? " · 今天" : ""));
                    sub = sub.isEmpty() ? tail : (sub + "  |  " + tail);
                }
                int pending = o.optInt("pending", 0);
                if (pending > 0 && todo == null) sub = "待办 " + pending + " 项待完成";
            }
        } catch (Exception ignored) { }

        if (date.isEmpty()) {
            date = new SimpleDateFormat("M月d日", Locale.getDefault()).format(new Date());
        }
        v.setTextViewText(R.id.wg_num, num);
        v.setTextViewText(R.id.wg_unit, unit);
        v.setTextViewText(R.id.wg_name, name);
        v.setTextViewText(R.id.wg_sub, sub);
        v.setTextViewText(R.id.wg_date, date);

        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(R.id.wg_root, PendingIntent.getActivity(c, 7001, open, flags));

        Intent clear = new Intent(c, ReminderReceiver.class);
        clear.setAction(ReminderReceiver.ACTION_CLEAR_NOTIFS);
        v.setOnClickPendingIntent(R.id.wg_clear,
                PendingIntent.getBroadcast(c, 7002, clear, flags));
        return v;
    }

    private static int daysFromIso(String iso) {
        if (iso == null || !iso.matches("\\d{4}-\\d{2}-\\d{2}")) return 0;
        try {
            String[] p = iso.split("-");
            Calendar t = Calendar.getInstance();
            t.set(Calendar.HOUR_OF_DAY, 0); t.set(Calendar.MINUTE, 0);
            t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
            Calendar d = Calendar.getInstance();
            d.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 0, 0, 0);
            d.set(Calendar.MILLISECOND, 0);
            return Math.round((d.getTimeInMillis() - t.getTimeInMillis()) / 86400000f);
        } catch (Exception e) { return 0; }
    }
}
