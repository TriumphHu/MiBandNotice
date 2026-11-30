[中文](README.md) | [English](README.en.md)

# MiBandNotice

An Android notification relay that forwards messages from selected WeChat groups to Xiaomi Smart Band 9.

MiBandNotice listens for WeChat system notifications and republishes only messages whose group names match the configured list. Disable WeChat notifications and enable MiBandNotice in Mi Fitness so the band receives only the selected group messages. While relaying is enabled, a silent low-priority foreground service keeps the notification listener alive when HyperOS locks the screen. The home screen should report the listener as connected.

## Why This Is a Phone App

Xiaomi Smart Band 9 supports Vela quick apps, and a phone app can communicate with them through Xiaomi's wearable SDK. However, a quick app cannot continuously listen for Android notifications. WeChat filtering must still happen on the phone, so republishing a standard notification provides the smallest and most reliable implementation while retaining the band's native display, vibration, and screen wake behavior.

## Build

Requirements: Android SDK 34 and JDK 17 or newer. Open the project in Android Studio or run:

```powershell
./gradlew.bat test assembleDebug
```

The generated APK is `app/build/outputs/apk/debug/chatNotice-v0.2.1.apk`. Its version suffix follows `versionName` automatically.

## Phone Setup

1. Install the APK and open MiBandNotice.
2. Enter the exact WeChat group names, one per line, then save.
3. Open notification access settings and allow the MiBandNotice listener. For a sideloaded APK, HyperOS may require enabling restricted settings from the app information screen first.
4. Allow MiBandNotice to post notifications and send a test notification.
5. In Mi Fitness notification settings, disable WeChat and enable MiBandNotice. Send a test notification first if MiBandNotice is not listed yet.
6. Enable autostart for MiBandNotice and set its HyperOS battery policy to unrestricted.
7. Make sure WeChat is allowed to show message content. A muted group that produces no Android notification cannot be relayed.

The diagnostic panel displays the actual `title`, `text`, `subText`, and `conversationTitle` fields received from WeChat. It also compares the source post time with the listener callback time, which helps distinguish WeChat delivery delays from HyperOS background suspension.

## Daily Forwarding Window

Forwarding is available all day by default. Enable daily time windows, select a start and end time for each window, then tap Save Settings to forward matching group messages during any configured window each day.

- Add or delete windows as needed. For example, use `09:00–12:00` and `14:00–18:00` to pause forwarding during lunch.
- Select hours and minutes with a 24-hour spinner picker. An existing single window is retained as one entry in the list.
- Uses the phone's local time with minute precision, including the start time and excluding the end time.
- Supports overnight windows, such as `22:00–07:00` the following day.
- Disabling the time window or choosing identical start and end times allows forwarding all day.
- Notifications received outside the window are skipped.

## Privacy

Android notification access is a broad system permission, but the listener processes only notifications from the `com.tencent.mm` package. The app declares no network permission. Group names and the latest notification diagnostic are stored only in the app's private local storage and are excluded from backup and device transfer.

## Known Limitations

- A message cannot be relayed if WeChat does not publish a system notification, such as when the conversation is open or completely muted.
- If the original WeChat notification is delayed while the phone is locked, WeChat's autostart and battery settings must be fixed first.
- WeChat updates may change notification fields, requiring matcher calibration from the diagnostic panel.
- Notification content remains subject to WeChat, HyperOS, and Mi Fitness privacy settings.
- Android's public notification fields may not distinguish a group from a contact with exactly the same name.

## References

- Android `NotificationListenerService`: <https://developer.android.com/reference/android/service/notification/NotificationListenerService>
- Xiaomi band phone/quick-app interconnect example: <https://github.com/andyching168/MiBandGMaps>
- Companion Android notification-listener example: <https://github.com/andyching168/MiBandGMaps-Android>
