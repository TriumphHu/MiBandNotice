package dev.xiaomiband.wechatrelay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.text.format.DateFormat;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class WechatNotificationListener extends NotificationListenerService {
    static final String PREFS = "relay_preferences";
    static final String KEY_GROUPS = "target_groups";
    static final String KEY_ENABLED = "relay_enabled";
    static final String KEY_SCHEDULE_ENABLED = "schedule_enabled";
    static final String KEY_START_MINUTE = "schedule_start_minute";
    static final String KEY_END_MINUTE = "schedule_end_minute";
    static final String KEY_WINDOWS = "schedule_windows";
    static final String KEY_LAST_DIAGNOSTIC = "last_diagnostic";
    private static final String WECHAT_PACKAGE = "com.tencent.mm";
    private static final String CHANNEL_ID = "matched_wechat_groups";
    private static final int MAX_RECENT_FINGERPRINTS = 100;
    private static volatile boolean connected;

    private final Map<String, Boolean> recentFingerprints =
            new LinkedHashMap<String, Boolean>(MAX_RECENT_FINGERPRINTS + 1, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > MAX_RECENT_FINGERPRINTS;
                }
            };

    static boolean isConnected() {
        return connected;
    }

    static List<RelaySchedule.Window> loadTimeWindows(SharedPreferences preferences) {
        return RelaySchedule.parseWindows(
                preferences.getString(KEY_WINDOWS, null),
                preferences.getInt(KEY_START_MINUTE, RelaySchedule.DEFAULT_START_MINUTE),
                preferences.getInt(KEY_END_MINUTE, RelaySchedule.DEFAULT_END_MINUTE));
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        connected = true;
    }

    @Override
    public void onListenerDisconnected() {
        connected = false;
        NotificationListenerService.requestRebind(
                new ComponentName(this, WechatNotificationListener.class));
        super.onListenerDisconnected();
    }

    @Override
    public void onDestroy() {
        connected = false;
        super.onDestroy();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!WECHAT_PACKAGE.equals(sbn.getPackageName())) {
            return;
        }

        Notification source = sbn.getNotification();
        Bundle extras = source.extras;
        String title = read(extras, Notification.EXTRA_TITLE);
        String text = read(extras, Notification.EXTRA_TEXT);
        String subText = read(extras, Notification.EXTRA_SUB_TEXT);
        String bigText = read(extras, Notification.EXTRA_BIG_TEXT);
        String conversationTitle = read(extras, Notification.EXTRA_CONVERSATION_TITLE);

        saveDiagnostic(
                title,
                text,
                subText,
                bigText,
                conversationTitle,
                source,
                sbn.getPostTime());

        SharedPreferences preferences = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(KEY_ENABLED, true)) {
            return;
        }

        if (preferences.getBoolean(KEY_SCHEDULE_ENABLED, false)) {
            LocalTime now = LocalTime.now();
            if (!RelaySchedule.isWithinAnyWindow(
                    now.getHour() * 60 + now.getMinute(),
                    loadTimeWindows(preferences))) {
                return;
            }
        }

        Set<String> targets = GroupMatcher.parseTargets(preferences.getString(KEY_GROUPS, ""));
        String matchedGroup = GroupMatcher.findMatch(
                targets, title, subText, conversationTitle, text);
        if (matchedGroup == null) {
            return;
        }

        String fingerprint = sbn.getKey() + '\n' + source.when + '\n' + title + '\n' + text;
        synchronized (recentFingerprints) {
            if (recentFingerprints.put(fingerprint, Boolean.TRUE) != null) {
                return;
            }
        }

        String body = firstNonEmpty(text, bigText, "收到一条新消息");
        postRelayNotification(matchedGroup, body, source.contentIntent);
    }

    private void saveDiagnostic(
            String title,
            String text,
            String subText,
            String bigText,
            String conversationTitle,
            Notification source,
            long sourcePostTime
    ) {
        String diagnostic = "sourcePostAt: " + formatTime(sourcePostTime)
                + "\nlistenerCallbackAt: " + formatTime(System.currentTimeMillis())
                + "\ntitle: " + emptyMarker(title)
                + "\ntext: " + emptyMarker(text)
                + "\nsubText: " + emptyMarker(subText)
                + "\nconversationTitle: " + emptyMarker(conversationTitle)
                + "\nbigText: " + emptyMarker(bigText)
                + "\ncategory: " + emptyMarker(source.category)
                + "\nchannelId: " + emptyMarker(source.getChannelId());

        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_DIAGNOSTIC, diagnostic)
                .apply();

    }

    private void postRelayNotification(
            String groupName,
            String body,
            PendingIntent sourceContentIntent
    ) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.relay_channel_name),
                NotificationManager.IMPORTANCE_HIGH);
        channel.enableVibration(true);
        channel.setDescription(getString(R.string.relay_channel_description));
        manager.createNotificationChannel(channel);

        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(groupName)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setTimeoutAfter(60_000L);
        if (sourceContentIntent != null) {
            builder.setContentIntent(sourceContentIntent);
        }

        int notificationId = (int) (System.currentTimeMillis() & 0x7fffffff);
        manager.notify(notificationId, builder.build());
    }

    private static String read(Bundle extras, String key) {
        CharSequence value = extras.getCharSequence(key);
        return value == null ? "" : value.toString().trim();
    }

    private static String firstNonEmpty(String first, String second, String fallback) {
        if (!TextUtils.isEmpty(first)) {
            return first;
        }
        if (!TextUtils.isEmpty(second)) {
            return second;
        }
        return fallback;
    }

    private static String emptyMarker(String value) {
        return TextUtils.isEmpty(value) ? "<空>" : value;
    }

    private static String formatTime(long timeMillis) {
        return DateFormat.format("yyyy-MM-dd HH:mm:ss.SSS", timeMillis).toString();
    }
}
