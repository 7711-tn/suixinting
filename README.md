---
AIGC:
  Label: "1"
  ContentProducer: 001191340100MA8QP9WJ5400000
  ProduceID: 8d07e4f5-f795-4cb1-b358-6f1305cc9e79:b36abb09-2e97-4c2a-a842-8521eb003de6
  ReservedCode1: ""
  ContentPropagator: 001191340100MA8QP9WJ5400000
  PropagateID: 8d07e4f5-f795-4cb1-b358-6f1305cc9e79:b36abb09-2e97-4c2a-a842-8521eb003de6
  ReservedCode2: ""
---
# 随心听 · 本地 + 在线音乐播放器（Android · Kotlin + Compose + Media3）

「音匣」负责把加密歌曲（网易云 NCM / QQ 音乐 QMC / 酷狗 KGM / 酷我 KWM）解成本地音频；
**随心听**是它的搭档播放器：一个原生 Android App —— 既能放音匣转出来的歌，也能在线搜歌、听热门。

## 功能

- 🗂 **隐藏式目录（抽屉导航）**：左上角菜单按钮点开，才滑出「本地音乐 / 在线听 / 设置」——DayTrail 那种圆角图标目录
- 🎧 **本地音乐**：扫描手机里的音乐（MediaStore）+「文档/音匣」目录（需授「所有文件访问权限」），显示封面 / 歌名 / 歌手 / 专辑
- 🔍 **在线听**：网易云 / 酷狗 / QQ 音乐 三音源并发搜索；「热歌榜」（网易云热歌榜）；关键词 chips：#抖音热歌 #抖音翻唱 #DJ版 #经典老歌 #网络热歌
- 🎼 **播放页（网易云 / 酷狗风）**：模糊封面背景、旋转唱片封面、逐行高亮滚动歌词、进度拖动、上一首 / 下一首、单曲循环 / 列表循环 / 随机、播放队列
- 🎵 **歌词**：在线歌直接取对应平台歌词；本地歌优先找同目录同名 `.lrc`，没有则按歌名去网易云找
- 🔔 **后台播放**：Media3 `MediaSessionService` —— 通知栏 / 锁屏控制，切后台不断歌
- 🌗 深色模式自适应

## 目录结构

```
app/src/main/java/com/suixinting/app/
├── MainActivity.kt          Compose 入口（edge-to-edge）
├── data/
│   ├── Track.kt             歌曲模型 + Source 枚举
│   ├── LocalLibrary.kt      本地扫描（MediaStore + 文档/音匣）
│   ├── Lrc.kt               LRC 解析 / 当前行定位
│   └── LyricsRepository.kt  歌词获取（本地 lrc → 网易云兜底）
├── net/
│   ├── Http.kt              OkHttp 同步封装
│   ├── Providers.kt         MusicProvider 接口 + JSON 小工具
│   ├── NeteaseProvider.kt   网易云：搜索 / 播放地址 / 歌词 / 热歌榜
│   ├── KugouProvider.kt     酷狗：搜索 / 播放地址 / 歌词
│   └── QQProvider.kt        QQ 音乐：搜索 / vkey 播放地址 / 歌词
├── player/
│   ├── PlaybackService.kt   MediaSessionService + ExoPlayer
│   └── PlayerViewModel.kt   播放状态机（队列 / 循环 / 随机 / 歌词 / 进度）
└── ui/
    ├── AppRoot.kt           抽屉 + 页面切换 + 迷你播放条
    ├── Drawer.kt            侧边目录
    ├── Common.kt            封面 / 来源徽标 / 顶部栏 / 歌曲行 / 迷你播放条
    ├── LocalScreen.kt       本地音乐页（含权限引导）
    ├── OnlineScreen.kt      在线听页（搜索 + 热歌 + 关键词）
    ├── PlayerScreen.kt      播放页（旋转封面 + 歌词 + 控制）
    ├── OnlineViewModel.kt   三源并发搜索状态
    ├── Theme.kt             配色（浅 / 深）
    └── SettingsScreen.kt    设置 / 关于
```

## 在线音源说明（重要）

在线听走的是各平台**公开 Web 接口**（不需要登录，也不内置任何会员账号）：

| 音源 | 搜索 | 播放地址 | 歌词 |
|---|---|---|---|
| 网易云 | `api/search/get/web` + `song/detail`（补封面） | `song/enhance/player/url/v1` → 回退 `song/media/outer/url` | `song/lyric` |
| 酷狗 | `song_search_v2` | `m.kugou.com/app/i/getSongInfo.php?cmd=playInfo` | `krcs.kugou.com` + `lyrics.kugou.com` |
| QQ 音乐 | `client_search_cp` | `music.vkey.GetVkey`（`C400<mid>.m4a`） | `fcg_query_lyric_new` |

- 标了「可能需会员」的曲子一般拿不到地址，App 会提示「换个音源试试」
- 这些接口随时可能被平台改掉 / 加风控，失效时改对应的 Provider 即可（都在 `net/` 里）
- 仅供个人学习交流使用，音乐版权归原平台所有

## 打包（GitHub Actions 云构建，不用装 Android Studio）

推送到 GitHub 的 `main` 分支后自动触发 **Build APK**（也可以 Actions → Run workflow 手动跑）。
完成后在运行页最下方 **Artifacts** 下载 `suixinting-debug-apk.zip` → 解压出 `app-debug.apk` → 安装。

本机打包需要 Android Studio（JDK 17+ / Android SDK 36）：

```bash
gradle :app:assembleDebug
```

## 本地权限

- 「音频」权限（Android 13+ 为 `READ_MEDIA_AUDIO`）：扫 MediaStore
- 「所有文件访问权限」（`MANAGE_EXTERNAL_STORAGE`）：扫 `文档/音匣`（在「本地音乐」页点「去授权」）
- 「通知」权限（Android 13+）：媒体通知栏

## 更新记录

### v1.0.2（2026-12-25）
- 🔑 **固定签名密钥**：之前 GitHub Actions 每次跑都重新生成一把临时 `debug.keystore`，导致每次构建的 APK 签名不同，
  升级时报「安装失败(-7) 与已安装应用签名不同」。现在仓库里放了一把固定密钥 `keystore/suixinting.p12`
  （storeType=PKCS12，别名 `suixinting`，口令 `suixinting123`，自用无所谓公开），
  `app/build.gradle.kts` 的 `signingConfigs.stable` 用它签 debug / release，以后任何一次构建签名都一致，可直接覆盖升级。
- 注：安装 v1.0.2（或以后的版本）前，请先把之前的 1.0.0 / 1.0.1 卸掉（那两次用的是临时签名）；以后就不用再卸了。
- 构建时会在日志里打印 `apksigner verify --print-certs` 的证书指纹，方便核对。

### v1.0.1（2026-12-25）
- 🐞 **修复启动闪退**：抽屉头部的 App 图标原来用 `painterResource(R.mipmap.ic_launcher)`，API 26+ 会解析到
  `<adaptive-icon>` XML，Compose 的 painterResource 不支持 → 首帧抛
  `IllegalArgumentException: Only VectorDrawables and rasterized asset types are supported`。
  改为 `appIconPainter()`：先用 `ResourcesCompat.getDrawable` 拿 `AdaptiveIconDrawable` 再 `toBitmap()` → `BitmapPainter`。
- 新增 `App` 崩溃日志：未捕获异常写到 `Android/data/com.suixinting.app/files/crash.txt`
- 新增模拟器冒烟工作流 `.github/workflows/smoke.yml` + `tools/smoke_tap.sh`（启动 → 开抽屉 → 进在线听 → 点歌 → 截图/抓 logcat）

### v1.0.0
- 首个版本

## 许可 / 鸣谢

- 播放内核：AndroidX Media3 (Apache-2.0)；UI：Jetpack Compose (Apache-2.0)
- 网络：OkHttp (Apache-2.0)；图片：Coil 3 (Apache-2.0)
- 在线接口的整理参考了开源项目 [music-lib](https://github.com/guohuiyuan/music-lib)（AGPL-3.0，仅作接口调研，未拷贝其代码）