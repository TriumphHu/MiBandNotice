[中文](README.md) | [English](README.en.md)

# MiBandNotice

面向小米手环 9 的指定微信群通知转发工具。

这是一个面向 Android / HyperOS 的本地通知转发原型。它监听微信系统通知，只把命中指定群名的消息重新发布为“群消息转发”应用通知。小米运动健康关闭微信通知、开启本应用通知后，小米手环 9 只会收到命中的群消息。启用转发后，应用会运行一个无声音、无振动的低优先级前台服务，避免 HyperOS 在锁屏时冻结通知监听进程。首页的“监听器”状态应显示为“已连接”。

## 为什么首版不做手环快应用

小米手环 9 支持 Vela 快应用，手机端也可通过小米穿戴 SDK 与快应用通信。但快应用不是持续运行的手机通知监听器；即使做了手环界面，微信通知筛选仍必须在 Android 端完成。直接重发普通通知能复用手环已有的通知展示、振动和息屏唤醒能力，依赖更少。

## 构建

要求 Android SDK 34、JDK 17 或更高版本。使用 Android Studio 打开项目，或执行：

```powershell
./gradlew.bat test assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/chatNotice-v0.2.1.apk`。文件名中的版本号会随 `versionName` 自动更新。

## 手机上配置

1. 安装 APK，打开“群消息转发”。
2. 输入微信群的完整名称，每行一个，保存。
3. 打开“通知读取权限”，允许“微信群通知读取”。侧载应用若被 HyperOS 限制，先在该应用的信息页允许“受限设置”。
4. 允许本应用发送通知，点“发送测试通知”。
5. 在小米运动健康的手环消息通知设置中关闭“微信”，开启“群消息转发”。如果列表里暂时没有本应用，先发送一次测试通知再进入列表。
6. 在 HyperOS 应用设置中为本应用开启自启动，并把省电策略设为“无限制”。
7. 确保微信本身允许显示消息内容；被静音且不产生系统通知的群，监听器无法收到消息。

收到微信通知后，首页会显示 `title`、`text`、`subText` 和 `conversationTitle` 等实际字段。若某个微信版本没有把群名放在现有匹配字段中，可根据该诊断结果调整匹配器。

## 隐私边界

Android 的“通知使用权”是系统级广泛权限，但代码只处理来源包名为 `com.tencent.mm` 的通知。应用未声明网络权限；群名单和最近一条微信通知诊断仅保存在应用私有存储中。

## 已知限制

- 微信没有发布系统通知时（例如正在查看该聊天、群被完全静音），应用无内容可转发。
- 若锁屏时微信原通知本身也延迟到达，应先修复微信的自启动和省电设置；转发器无法处理尚未由微信发布的通知。
- 微信升级可能改变通知字段，首台真机需要用诊断区校准一次。
- 手机和手环上的通知内容仍受微信、HyperOS、小米运动健康的隐私显示设置影响。
- 若个人联系人名称与目标群名完全相同，单凭通知公开字段可能无法百分之百区分。

## 参考

- Android `NotificationListenerService`: <https://developer.android.com/reference/android/service/notification/NotificationListenerService>
- 小米手环手机/快应用互联实例: <https://github.com/andyching168/MiBandGMaps>
- 对应 Android 通知监听实例: <https://github.com/andyching168/MiBandGMaps-Android>
