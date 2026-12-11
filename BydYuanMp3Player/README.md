# 比亚迪元EV 535 车载 MP3 播放器 (Android / DiLink)

专为比亚迪元EV 535（DiLink 10.1英寸旋转大屏）设计的本地 MP3 车载音乐播放器 Android 工程（Kotlin + Jetpack Compose + Media3 ExoPlayer）。

## 核心功能
1. **DiLink 横竖屏无缝自适应**：支持随车机旋转屏自动在「横屏双栏平板模式」与「竖屏单栏手机模式」之间切换，旋转不断音；亦支持界面内一键切换方向。
2. **本地 MP3 / U盘音乐扫描与播放**：基于 `MediaStore` + `Media3 ExoPlayer`，支持方向盘切歌/暂停按键与后台播放。
3. **三种播放模式**：列表循环、单曲循环、随机播放，大按钮盲操友好。
4. **一键下载歌词（自动跳过磁盘已有歌词）**：下载前优先扫描同目录及 `/Music/Lyrics/` 磁盘路径，若已存在同名 `.lrc` 文件则直接加载并**跳过重复下载**；缺失时通过免费开放的 LRCLIB 接口自动拉取并写入磁盘，支持单曲下载与批量仅补缺失歌词。
5. **熄火断点记忆与通电续播**：定时保存 + 监听系统关机广播 (`ACTION_SHUTDOWN`)、音频焦点丢失 (`AUDIOFOCUS_LOSS`) 及服务销毁事件，使用同步写入持久化当前曲目与毫秒级进度；下次车机通电启动后自动定位到上次熄火秒数继续播放。

## 如何生成可安装到车机的 APK

### 方式一：使用 Android Studio 本地编译（推荐）
1. 解压本压缩包。
2. 打开 **Android Studio (Ladybug / Hedgehog 或更新版本)**，选择 **Open** 打开 `BydYuanMp3Player` 文件夹。
3. 等待 Gradle 自动同步依赖完成。
4. 点击顶部菜单 **Build → Build Bundle(s) / APK(s) → Build APK(s)**。
5. 编译完成后，在 `app/build/outputs/apk/debug/app-debug.apk` 找到安装包，拷入 U 盘插到比亚迪元EV 535 车机 USB 口，通过车机文件管理器点击安装即可。

### 方式二：零本地环境，用 GitHub Actions 云端自动打包 APK
1. 在 GitHub 新建一个仓库，把本文件夹内容上传。
2. 打开仓库顶部的 **Actions** 页面，选择 **Build BYD Car MP3 APK** 工作流并运行（或推送代码自动触发）。
3. 几分钟后在 Artifacts 中直接下载生成的 `byd-yuan-mp3-debug-apk`。

## 车机权限说明
- 首次启动请允许「读取本地音乐/存储」权限以扫描本机与 U 盘 MP3。
- 首次下载歌词需要车机联网；已下载到磁盘的 `.lrc` 歌词后续完全离线读取且不会重复下载。
