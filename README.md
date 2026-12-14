# 自启动管理 AutoStartManager

安卓系统级「自启动 / 运行中进程 / 后台策略」三合一管理工具。纯 shell 调用系统命令，不依赖 Xposed、不用 Magisk 模块，只要 root。

为努比亚 Z50U（NX712J / Android 14）与红米（MIUI / HyperOS，联发科平台）适配，其它 AOSP 系机器同样可用。

## 下载

到 [Releases](https://github.com/27468846/AutoStartManager/releases) 下载最新 `AutoStartManager-*.apk`（已签名，可直接覆盖升级）。

## 三个功能页

1. **自启动管理**：扫描所有注册了开机广播（BOOT_COMPLETED / LOCKED_BOOT_COMPLETED / QUICKBOOT_POWERON）的应用，点一行即屏蔽；支持「推荐屏蔽」、「全部还原」；系统关键组件默认锁定隐藏，可点「显示隐藏」查看。
2. **运行中应用**：读当前进程，与已安装第三方应用取交集，勾选后一键 `am force-stop`。
3. **后台策略**：无限制 / 智能 / 受限 / 禁用 四档；顶部还有「全部智能」「全部受限」「全部解禁」。

## 推荐屏蔽名单

按系统品牌自动选名单（`Build.MANUFACTURER` / `Build.BRAND` 命中 xiaomi / redmi / poco 即用小米套，否则用努比亚套）。

### 小米 / HyperOS

`com.xiaomi.market`（应用商店）、`com.xiaomi.mipicks`、`com.xiaomi.vipaccount`（小米社区）、`com.miui.cloudservice`（小米云服务）、`com.miui.cloudbackup`（云备份）、`com.miui.miservice`（服务与反馈）、`com.miui.voiceassist`（小爱同学）、`com.xiaomi.aireco`（小爱建议）、`com.miui.greenguard`（家人守护）、`com.miui.hybrid`（快应用框架）、`com.xiaomi.mirror`（MIUI+）、`com.xiaomi.gamecenter.sdk.service`（游戏服务）、`com.android.updater`（系统更新）、`com.mi.crashcatcher`（闪退猎手）、`com.miui.video`、`com.miui.player`、`com.miui.weather2`、`idm.internet.download.manager.plus`。

### 努比亚 / 中兴

`com.chaozh.iReaderNubia`、`com.duitang.main`、`com.xayah.databackup.premium`、`idm.internet.download.manager.plus`、`cn.zte.aftersale`、`com.android.aftersaleservice`、`com.zte.analytics`、`com.zte.cn.zteshare`、`zte.com.market`、`com.zte.mifavor.weather`、`com.zte.smarthome`、`com.zte.mifavor.variablewidget`、`com.nubia.touping`、`com.nubia.healthy`、`cn.nubia.filebrowser`、`com.google.android.projection.gearhead`。

### 小米上千万别关的

`com.xiaomi.xmsf`（推送/服务框架，关掉通知全挂）、`com.miui.securitycenter`（手机管家）、`com.miui.notification`（通知管理）、`com.android.mms`（短信）、`com.android.deskclock`（闹钟）、`com.xiaomi.location.fused` / `com.xiaomi.metoknlp`（定位）、`com.lbe.security.miui`（权限管理）、`com.android.statementservice`（意图过滤器验证）、`com.miui.home`（桌面）、`com.android.camera`、`com.miui.gallery`。

## 禁用与解禁

- **禁用**：`pm disable-user --user 0 <pkg>`，图标消失、通知收不到、任何广播都拉不起来。
- **解禁**：在该应用上点一次 → 选「解禁（恢复默认，可再次启动）」，等价于 `pm enable --user 0 <pkg>` + 四个 appops 回 default + bucket 回 active。
- **批量解禁**：后台策略页顶部「全部解禁」，遍历 `pm list packages -3 -d` 逐个 `pm enable`。
- 被禁用的应用**不会从列表里消失**（包括系统预装的），仍以红色「禁用」标签留在列表中，随时可点回来。
- 选「无限制 / 智能 / 受限」时也会先 `pm enable` 一次，避免卡在禁用态。

## 原理（全部是系统命令，改完持久生效）

| 动作 | 实际执行的命令 |
| --- | --- |
| 屏蔽自启动 | `cmd appops set <pkg> BOOT_COMPLETED ignore` + `pm disable --user 0 <comp>`（逐个禁用开机接收器）+ `am force-stop <pkg>` |
| 恢复自启动 | `cmd appops set <pkg> BOOT_COMPLETED default` + `pm enable --user 0 <comp>` |
| 无限制 | `cmd deviceidle whitelist +<pkg>` + appops `RUN_IN_BACKGROUND` / `RUN_ANY_IN_BACKGROUND` / `START_FOREGROUND` / `BOOT_COMPLETED` allow + `am set-standby-bucket <pkg> active` |
| 智能 | 同上全部 default，bucket 回 active |
| 受限 | 白名单移除 + 四个 appops 全部 ignore + `am set-standby-bucket <pkg> restricted` + `am force-stop <pkg>` |
| 禁用 | `pm disable-user --user 0 <pkg>` |
| 解禁 | `pm enable --user 0 <pkg>` + 四个 appops default + bucket active |
| 停止进程 | `am force-stop <pkg>` |

状态读取：`pm list packages -d`（禁用）→ `dumpsys deviceidle whitelist`（无限制）→ `am get-standby-bucket`（40/45/50 视为受限，5/exempted 视为无限制）→ `cmd appops get <pkg> RUN_IN_BACKGROUND` 兜底。

## 已知边界

- **受限不等于「划掉就死」**：appops ignore 只拦新的后台启动，不终止已运行进程，所以受限时会顺手 force-stop 一次；之后被厂商推送或关联启动拉起属于另一层机制。
- MIUI / HyperOS 自带「应用设置 → 授权管理 → 自启动」与「省电策略」是独立一套，与本工具取更严格者。
- 屏蔽会把应用的开机接收器逐个 `pm disable`，之后 `query-receivers` 扫不到它 —— 应用靠本地 `off.txt` 记录补回列表，不会丢。
- 禁用会让桌面图标消失、通知收不到，恢复见上面「禁用与解禁」。

## 安装

1. 手机已 root（KernelSU / Magisk 均可）。
2. 下载 Releases 里的 APK 安装。
3. 首次启动授予 root 权限。

> 从旧版本升级请直接覆盖安装（同一签名）。签名不同的包需先卸载，卸载会清掉 `off.txt` 记录。

## 自行构建

无 Gradle，全部用手工工具链（aapt2 / javac / d8 / zipalign / apksigner）。

```sh
export ANDROID_HOME=/path/to/android-sdk   # 需 platforms;android-34 与 build-tools;34.0.0
export JAVA_HOME=/path/to/jdk-17
./build.sh
```

产物在 `dist/`。签名用 `keystore/as.jks`（由 `keystore/as.jks.b64` 解码），alias `key`，口令 `as123456`。

> 这个 keystore 是公开的，只用于保证「同签名可覆盖升级」，不提供任何安全保证。

仓库自带 GitHub Actions：push 到 main 会构建、上传 artifact，并按 `build.sh` 里的 `VERSION_NAME` 自动创建 `vX.Y` Release 挂上 APK。

## 目录结构

```
app/AndroidManifest.xml
app/res/drawable/ic_launcher.xml
app/assets/scan.sh       # 扫开机接收器（query-receivers 主路 + dumpsys 回退）
app/assets/apply.sh      # 开关自启动
app/assets/battery.sh    # 读/写后台策略，set / enall 两个入口
app/assets/run.sh        # 列当前进程
app/java/com/as/autostart/MainActivity.java   # 全部界面与逻辑
build.sh
```

## 免责声明

改的是系统级状态，误操作可能导致应用收不到消息、闹钟不响等。请自行确认要动的包名，作者不承担由此产生的后果。

## License

MIT
