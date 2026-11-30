package dev.xiaomiband.wechatrelay;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final String TEST_CHANNEL_ID = "relay_test";
    private static final int NOTIFICATION_PERMISSION_REQUEST = 100;

    private SharedPreferences preferences;
    private EditText groupsInput;
    private Switch enabledSwitch;
    private Switch scheduleSwitch;
    private LinearLayout timeWindowsContainer;
    private Button addTimeWindowButton;
    private final List<RelaySchedule.Window> timeWindows = new ArrayList<>();
    private TextView statusView;
    private TextView diagnosticView;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable diagnosticRefresh = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            refreshDiagnostic();
            refreshHandler.postDelayed(this, 1_000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(
                WechatNotificationListener.PREFS, Context.MODE_PRIVATE);
        setContentView(createContentView());
        loadPreferences();
        if (enabledSwitch.isChecked()) {
            RelayKeepAliveService.start(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        diagnosticRefresh.run();
    }

    @Override
    protected void onPause() {
        refreshHandler.removeCallbacks(diagnosticRefresh);
        super.onPause();
    }

    private View createContentView() {
        int spacing = dp(16);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(spacing, spacing, spacing, spacing);

        TextView title = text("微信群手环提醒", 24, true);
        content.addView(title);

        statusView = text("", 15, false);
        statusView.setPadding(0, dp(8), 0, dp(8));
        content.addView(statusView);

        enabledSwitch = new Switch(this);
        enabledSwitch.setText("启用转发");
        content.addView(enabledSwitch, fullWidth());

        groupsInput = new EditText(this);
        groupsInput.setHint("群名，每行一个");
        groupsInput.setGravity(android.view.Gravity.TOP);
        groupsInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        groupsInput.setMinLines(4);
        groupsInput.setMaxLines(8);
        content.addView(groupsInput, fullWidth());

        TextView scheduleTitle = text("每日转发时间", 18, true);
        scheduleTitle.setPadding(0, dp(16), 0, dp(8));
        content.addView(scheduleTitle);

        scheduleSwitch = new Switch(this);
        scheduleSwitch.setText("限定每日转发时段");
        content.addView(scheduleSwitch, fullWidth());

        timeWindowsContainer = new LinearLayout(this);
        timeWindowsContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(timeWindowsContainer, fullWidth());

        addTimeWindowButton = button("添加时间段");
        addTimeWindowButton.setOnClickListener(view -> {
            timeWindows.add(new RelaySchedule.Window(
                    RelaySchedule.DEFAULT_START_MINUTE, RelaySchedule.DEFAULT_END_MINUTE));
            updateTimeControls();
        });
        content.addView(addTimeWindowButton, fullWidth());

        scheduleSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                updateTimeControls());
        content.addView(text("关闭时全天转发。支持跨午夜，起止时间相同也表示全天。", 14, false),
                fullWidth());

        Button save = button("保存设置");
        save.setOnClickListener(view -> savePreferences());
        content.addView(save, fullWidth());

        Button notificationAccess = button("打开通知读取权限");
        notificationAccess.setOnClickListener(view ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        content.addView(notificationAccess, fullWidth());

        Button notificationSettings = button("打开本应用通知设置");
        notificationSettings.setOnClickListener(view -> openNotificationSettings());
        content.addView(notificationSettings, fullWidth());

        Button test = button("发送测试通知");
        test.setOnClickListener(view -> sendTestNotification());
        content.addView(test, fullWidth());

        TextView diagnosticTitle = text("最近一条微信通知", 18, true);
        diagnosticTitle.setPadding(0, dp(16), 0, dp(8));
        content.addView(diagnosticTitle);

        diagnosticView = text("尚未读取到微信通知", 14, false);
        diagnosticView.setTypeface(Typeface.MONOSPACE);
        diagnosticView.setTextIsSelectable(true);
        content.addView(diagnosticView, fullWidth());

        TextView privacy = text("无网络权限，群名和诊断信息仅保存在本机。", 13, false);
        privacy.setPadding(0, dp(16), 0, dp(16));
        content.addView(privacy);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(content);
        return scrollView;
    }

    private void loadPreferences() {
        groupsInput.setText(preferences.getString(
                WechatNotificationListener.KEY_GROUPS, ""));
        enabledSwitch.setChecked(preferences.getBoolean(
                WechatNotificationListener.KEY_ENABLED, true));
        timeWindows.clear();
        timeWindows.addAll(WechatNotificationListener.loadTimeWindows(preferences));
        scheduleSwitch.setChecked(preferences.getBoolean(
                WechatNotificationListener.KEY_SCHEDULE_ENABLED, false));
        updateTimeControls();
    }

    private void showTimePicker(RelaySchedule.Window window, boolean startTime) {
        int selectedMinute = startTime ? window.startMinute : window.endMinute;
        View pickerView = getLayoutInflater().inflate(R.layout.dialog_time_picker, null);
        TimePicker picker = pickerView.findViewById(R.id.time_picker);
        picker.setIs24HourView(true);
        picker.setHour(selectedMinute / 60);
        picker.setMinute(selectedMinute % 60);
        new AlertDialog.Builder(this)
                .setTitle(startTime ? R.string.schedule_start_title : R.string.schedule_end_title)
                .setView(pickerView)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    picker.clearFocus();
                    int minute = picker.getHour() * 60 + picker.getMinute();
                    if (startTime) {
                        window.startMinute = minute;
                    } else {
                        window.endMinute = minute;
                    }
                    updateTimeControls();
                })
                .show();
    }

    private void updateTimeControls() {
        timeWindowsContainer.removeAllViews();
        boolean enabled = scheduleSwitch.isChecked();
        addTimeWindowButton.setEnabled(enabled);
        for (int index = 0; index < timeWindows.size(); index++) {
            RelaySchedule.Window window = timeWindows.get(index);
            LinearLayout windowView = new LinearLayout(this);
            windowView.setOrientation(LinearLayout.VERTICAL);

            LinearLayout header = new LinearLayout(this);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.addView(text(getString(R.string.schedule_window_number, index + 1), 16, true),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Button remove = button("删除");
            remove.setEnabled(enabled);
            remove.setOnClickListener(view -> {
                timeWindows.remove(window);
                updateTimeControls();
            });
            header.addView(remove);
            windowView.addView(header);

            LinearLayout times = new LinearLayout(this);
            Button start = button(getString(R.string.schedule_start_time,
                    formatMinute(window.startMinute)));
            start.setEnabled(enabled);
            start.setOnClickListener(view -> showTimePicker(window, true));
            times.addView(start, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Button end = button(getString(R.string.schedule_end_time,
                    formatMinute(window.endMinute)));
            end.setEnabled(enabled);
            end.setOnClickListener(view -> showTimePicker(window, false));
            LinearLayout.LayoutParams endParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            endParams.leftMargin = dp(8);
            times.addView(end, endParams);
            windowView.addView(times);
            timeWindowsContainer.addView(windowView, fullWidth());
        }
    }

    private static String formatMinute(int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60);
    }

    private void savePreferences() {
        if (scheduleSwitch.isChecked() && timeWindows.isEmpty()) {
            Toast.makeText(this, "请至少添加一个转发时段", Toast.LENGTH_SHORT).show();
            return;
        }
        preferences.edit()
                .putString(WechatNotificationListener.KEY_GROUPS,
                        groupsInput.getText().toString().trim())
                .putBoolean(WechatNotificationListener.KEY_ENABLED,
                        enabledSwitch.isChecked())
                .putBoolean(WechatNotificationListener.KEY_SCHEDULE_ENABLED,
                        scheduleSwitch.isChecked())
                .putString(WechatNotificationListener.KEY_WINDOWS,
                        RelaySchedule.serializeWindows(timeWindows))
                .apply();
        if (enabledSwitch.isChecked()) {
            RelayKeepAliveService.start(this);
        } else {
            RelayKeepAliveService.stop(this);
        }
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
    }

    private void refreshStatus() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        ComponentName listener = new ComponentName(this, WechatNotificationListener.class);
        boolean listenerEnabled = manager.isNotificationListenerAccessGranted(listener);
        boolean notificationsEnabled = manager.areNotificationsEnabled();
        statusView.setText(getString(
                R.string.status_format,
                getString(listenerEnabled ? R.string.authorized : R.string.not_authorized),
                getString(notificationsEnabled ? R.string.enabled : R.string.not_enabled),
                getString(RelayKeepAliveService.isRunning()
                        ? R.string.running
                        : R.string.not_running),
                getString(WechatNotificationListener.isConnected()
                        ? R.string.connected
                        : R.string.not_connected)));
    }

    private void refreshDiagnostic() {
        diagnosticView.setText(preferences.getString(
                WechatNotificationListener.KEY_LAST_DIAGNOSTIC,
                "尚未读取到微信通知"));
    }

    private void sendTestNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST);
            return;
        }
        postTestNotification();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            postTestNotification();
        }
    }

    private void postTestNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(
                TEST_CHANNEL_ID,
                getString(R.string.test_channel_name),
                NotificationManager.IMPORTANCE_HIGH);
        channel.enableVibration(true);
        manager.createNotificationChannel(channel);

        Notification notification = new Notification.Builder(this, TEST_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("手环转发测试")
                .setContentText("看到这条消息说明通知通道工作正常")
                .setAutoCancel(true)
                .build();
        manager.notify(1, notification);
    }

    private void openNotificationSettings() {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        startActivity(intent);
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        return button;
    }

    private TextView text(String value, int sizeSp, boolean bold) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextSize(sizeSp);
        if (bold) {
            textView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return textView;
    }

    private LinearLayout.LayoutParams fullWidth() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
