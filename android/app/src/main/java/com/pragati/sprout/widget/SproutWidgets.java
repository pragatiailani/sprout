package com.pragati.sprout.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import com.pragati.sprout.MainActivity;
import com.pragati.sprout.R;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Sprout's home screen widgets. The web app sends one JSON document with a card per widget
 * (see widgetData() in www/index.html); every widget draws its card with the same layout.
 * Water and mood buttons work without opening the app: they update the card here and queue
 * an action that the web app applies the next time it opens.
 */
public final class SproutWidgets {
    public static final String EXTRA_OPEN = "sprout_open";
    static final String ACTION_TAP = "com.pragati.sprout.widget.TAP";
    static final String EXTRA_ID = "sprout_action";
    private static final String PREFS = "sprout_widgets";
    private static final int[] BUTTONS = {R.id.w_a0, R.id.w_a1, R.id.w_a2, R.id.w_a3, R.id.w_a4};
    private static final Class<?>[] ALL = {Today.class, Next.class, Water.class, Mood.class, Quote.class, Fact.class, Word.class, Challenge.class, Good.class, Spark.class, Focus.class, Dreams.class, Jar.class, Week.class};

    private SproutWidgets() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static JSONObject data(Context c) {
        try {
            return new JSONObject(prefs(c).getString("data", "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    public static void saveData(Context c, String json) {
        prefs(c).edit().putString("data", json).apply();
        refreshAll(c);
    }

    private static synchronized void addAction(Context c, JSONObject action) {
        JSONArray list;
        try {
            list = new JSONArray(prefs(c).getString("actions", "[]"));
        } catch (JSONException e) {
            list = new JSONArray();
        }
        list.put(action);
        prefs(c).edit().putString("actions", list.toString()).apply();
    }

    public static synchronized JSONArray takeActions(Context c) {
        JSONArray list;
        try {
            list = new JSONArray(prefs(c).getString("actions", "[]"));
        } catch (JSONException e) {
            list = new JSONArray();
        }
        prefs(c).edit().putString("actions", "[]").apply();
        return list;
    }

    public static void addOpen(Context c, String target) {
        try {
            addAction(c, new JSONObject().put("type", "open").put("target", target));
        } catch (JSONException ignored) {
        }
    }

    public static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class<?> k : ALL) {
            String key = k.getSimpleName().toLowerCase(Locale.US);
            for (int id : m.getAppWidgetIds(new ComponentName(c, k))) render(c, m, id, key, k);
        }
    }

    private static int immutable() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }

    static void render(Context c, AppWidgetManager m, int widgetId, String key, Class<?> provider) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.sprout_widget);
        JSONObject data = data(c);
        JSONObject card = data.optJSONObject("cards") == null ? null : data.optJSONObject("cards").optJSONObject(key);
        boolean stale = !today().equals(data.optString("date"));
        String title = "Sprout", main = "Open Sprout once to fill this widget", sub = "";
        boolean big = false;
        String selected = null;

        if (card != null) {
            title = card.optString("title", title);
            main = card.optString("main", "");
            sub = card.optString("sub", "");
            big = card.optBoolean("big", false);
            if (key.equals("water")) {
                int goal = card.optInt("goal", 8);
                int g = today().equals(card.optString("gdate")) ? card.optInt("g", 0) : 0;
                main = g + " / " + goal;
                sub = g >= goal ? "Hydrated, nice!" : "glasses of water today";
                big = true;
            } else if (key.equals("mood")) {
                selected = today().equals(card.optString("mdate")) ? card.optString("cur", "") : "";
                JSONObject labels = card.optJSONObject("labels");
                main = selected.isEmpty() || labels == null ? "Tap a face" : "Feeling " + labels.optString(selected, selected).toLowerCase(Locale.US);
                sub = "";
            } else if (stale && card.optBoolean("day", false)) {
                main = "A new day \uD83C\uDF31";
                sub = "Open Sprout to start today";
                big = false;
            }
        }

        v.setTextViewText(R.id.w_title, title);
        v.setTextViewText(R.id.w_main, main);
        int size = card != null && card.has("size") && !big ? card.optInt("size", 16) : (big ? 30 : 16);
        v.setTextViewTextSize(R.id.w_main, TypedValue.COMPLEX_UNIT_SP, size);
        v.setTextViewText(R.id.w_sub, sub);
        v.setViewVisibility(R.id.w_sub, sub.isEmpty() ? View.GONE : View.VISIBLE);

        JSONArray actions = card == null ? null : card.optJSONArray("actions");
        int n = actions == null ? 0 : Math.min(actions.length(), BUTTONS.length);
        v.setViewVisibility(R.id.w_actions, n > 0 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < BUTTONS.length; i++) {
            if (i >= n) {
                v.setViewVisibility(BUTTONS[i], View.GONE);
                continue;
            }
            JSONObject a = actions.optJSONObject(i);
            String actionId = a.optString("id");
            boolean on = selected != null && actionId.equals("mood:" + selected);
            v.setViewVisibility(BUTTONS[i], View.VISIBLE);
            v.setTextViewText(BUTTONS[i], a.optString("l"));
            v.setInt(BUTTONS[i], "setBackgroundResource", on ? R.drawable.widget_btn_on : R.drawable.widget_btn);
            Intent tap = new Intent(c, provider).setAction(ACTION_TAP).putExtra(EXTRA_ID, actionId)
                    .setData(Uri.parse("sprout://widget/" + widgetId + "/" + i));
            v.setOnClickPendingIntent(BUTTONS[i], PendingIntent.getBroadcast(c, widgetId * 10 + i, tap,
                    PendingIntent.FLAG_UPDATE_CURRENT | immutable()));
        }

        Intent open = new Intent(c, MainActivity.class)
                .putExtra(EXTRA_OPEN, card == null ? "home" : card.optString("open", "home"))
                .setData(Uri.parse("sprout://open/" + widgetId))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, widgetId, open,
                PendingIntent.FLAG_UPDATE_CURRENT | immutable()));
        m.updateAppWidget(widgetId, v);
    }

    /** Applies a water or mood button tap to the stored card and queues it for the app. */
    static void handleTap(Context c, String actionId) {
        JSONObject data = data(c);
        JSONObject cards = data.optJSONObject("cards");
        if (cards == null || actionId == null) return;
        String day = today();
        try {
            if (actionId.startsWith("water")) {
                JSONObject w = cards.optJSONObject("water");
                if (w == null) return;
                int g = day.equals(w.optString("gdate")) ? w.optInt("g", 0) : 0;
                int delta = actionId.equals("water+") ? 1 : -1;
                if (g + delta < 0) return;
                w.put("g", g + delta).put("gdate", day);
                addAction(c, new JSONObject().put("type", "water").put("delta", delta).put("date", day));
            } else if (actionId.startsWith("mood:")) {
                JSONObject md = cards.optJSONObject("mood");
                if (md == null) return;
                String pick = actionId.substring(5);
                String cur = day.equals(md.optString("mdate")) ? md.optString("cur", "") : "";
                String next = pick.equals(cur) ? "" : pick;
                md.put("cur", next).put("mdate", day);
                addAction(c, new JSONObject().put("type", "mood").put("v", next).put("date", day));
            } else {
                return;
            }
        } catch (JSONException e) {
            return;
        }
        saveData(c, data.toString());
    }

    public abstract static class Base extends AppWidgetProvider {
        abstract String key();

        @Override
        public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            for (int id : ids) render(c, m, id, key(), getClass());
        }

        @Override
        public void onReceive(Context c, Intent intent) {
            if (ACTION_TAP.equals(intent.getAction())) handleTap(c, intent.getStringExtra(EXTRA_ID));
            else super.onReceive(c, intent);
        }
    }

    public static class Today extends Base { @Override String key() { return "today"; } }
    public static class Next extends Base { @Override String key() { return "next"; } }
    public static class Water extends Base { @Override String key() { return "water"; } }
    public static class Mood extends Base { @Override String key() { return "mood"; } }
    public static class Quote extends Base { @Override String key() { return "quote"; } }
    public static class Fact extends Base { @Override String key() { return "fact"; } }
    public static class Word extends Base { @Override String key() { return "word"; } }
    public static class Challenge extends Base { @Override String key() { return "challenge"; } }
    public static class Good extends Base { @Override String key() { return "good"; } }
    public static class Spark extends Base { @Override String key() { return "spark"; } }
    public static class Focus extends Base { @Override String key() { return "focus"; } }
    public static class Dreams extends Base { @Override String key() { return "dreams"; } }
    public static class Jar extends Base { @Override String key() { return "jar"; } }
    public static class Week extends Base { @Override String key() { return "week"; } }
}
