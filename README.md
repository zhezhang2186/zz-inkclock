# E-Ink Clock — 原生 Kotlin 重写版

把 `einkclock-v1.2.2.apk` 从 **WebView 套壳**改写成**原生 Java/Kotlin** 实现的墨水屏时钟。

## ✅ 已编译出 Signed APK（可直接使用）

| 项目 | 内容 |
|------|------|
| APK 文件 | `EinkClock-Native-v1.2.2-signed.apk`（项目根目录，646 KB） |
| 构建路径 | `app/build/outputs/apk/release/app-release.apk` |
| SHA-256 | `d892ee7c39db2b14fa3546d7f19da76496108dc3716301dd69bf58753fdd3402` |
| 默认城市 | 南京（32.0603, 118.7969）/ 栟茶（32.52284, 120.89137，江苏南通如东县） |
| 目标设备 | 小米多看电纸书 / Inkpalm 5（用户称 mireader1），型号 EPD106、产品 virgo_perf1、平台 sun8iw15p1、Allwinner B300、Android 8.1 (API 27)、1024×758 @ 212 dpi、1GB RAM |
| 墨水屏优化 | 纯黑 #000 背景 + 纯白 #FFF 文字（对比度 21:1）；日历去彩色/半透明灰块；模拟时钟去灰色扇形与渐变。真机实测背景 RGB(0,0,0)、文字 RGB(255,255,255) |
| 全屏刷新 | `EinkRefresh.kt` 发送 `android.eink.force.refresh`，触发驱动 `sunxihwc_eink` 的 GC16 整屏刷新消除残影。触发点：启动 1.2s、切换城市（1.5s 后）、数字/模拟、省电、旋转、日历翻页、指针/刻度、全屏切换，以及每 15 分钟定时全刷。真机 logcat 实测 `de2commitToDisplay ... rectangleEnabled=0` 确认整屏刷新 |
| 模拟表盘 | iOS 时钟 App 风格：外圈细环 + 60 分钟刻度（12 大 + 48 细）+ 12 个阿拉伯数字时标 + 细长三针（秒针带配重圆点）+ 中心圆点。点击表盘中心/外圈循环切换 6 种指针样式，外圈部分状态为简洁 12 刻度模式。纯黑白跟随明暗主题 |
| 签名证书 | CN=EinkClock Native, OU=Development, O=EinkClock, C=CN |
| 证书 SHA-256 | `d3d987150766a7e44aa1616de30aa2341f0606d66581efaeb10e8551df45a791` |
| 签名校验 | `apksigner verify` 已通过 |
| 构建环境 | JDK 17.0.13 + Android SDK 34 + Build Tools 34.0.0 + Gradle 8.2 + AGP 8.1.4 |
| applicationId | `com.example.einkclock` |
| minSdk / targetSdk | 24 / 34 |

签名 keystore：`app/einkclock-release.jks`（密码 `einkclock2026`，别名 `einkclock`）——**请妥善保管，丢失后无法用同一身份更新应用**。

## 一、原 APK 分析结论

解包后确认它是 GitHub 开源项目 `TypoStudio/einkclock` v1.2.2 的 Android 封装：

| 项目 | 原 APK 中的实现 |
|------|----------------|
| 界面 | `assets/index.html`（74 KB，内联 CSS + JS）由 WebView 加载 |
| 多语言 | `assets/locales/*.json` 共 21 种语言 |
| 时钟 | HTML DOM（数字）+ `<canvas>`（模拟） |
| 天气 | JS `fetch()` → `api.met.no` Locationforecast 2.0 compact |
| 地点 | JS `fetch()` → `nominatim.openstreetmap.org` 搜索/反查 |
| 设置 | `localStorage`（eink_lang / eink_cmode / eink_orient / eink_astate 等） |
| 依赖 | `androidx.webkit` + Kotlin 协程等 |

## 二、原生改造对照表

| 原 WebView 实现 | 原生 Kotlin 实现 |
|----------------|-----------------|
| `assets/index.html` 全部 DOM | `activity_main.xml` + `MainActivity.kt` 原生 View |
| `<canvas>` 模拟时钟 | `AnalogClockView.kt` 自定义 View + `Canvas` 绘制 |
| JS `fetch()` | `Net.kt`（`HttpURLConnection`）+ `WeatherRepository` / `GeoRepository` |
| `localStorage` | `Settings.kt`（`SharedPreferences` + JSON），键名保持兼容 |
| `assets/locales/*.json` | `values/`、`values-zh/`、`values-ko/` 三套 Android 字符串资源 |
| `Intl.DateTimeFormat` | `Calendar` + `Locale` + `SimpleDateFormat` |
| CSS `body.light` 主题切换 | `AppTheme` / `AppTheme.Light` + `recreate()` |
| CSS `transform: rotate()` | `View.rotation` + `pivot` + 尺寸交换 |
| `requestFullscreen()` | `WindowManager.LayoutParams.FLAG_FULLSCREEN` |
| 双击全屏 / 点击切换 | `View.setOnTouchListener` / `OnClickListener` |
| `navigator.geolocation` | `LocationManager` + 运行时权限 |

**零第三方依赖**：不使用 WebView、androidx.webkit、任何网络库或图片库，仅用 Android SDK + Kotlin 标准库。

## 三、功能

- **数字模式**：大字号 `HH:MM` + 秒、日期、星期
- **模拟模式**：原生 Canvas 绘制，12 种刻度/形状状态（圆形、圆角矩形、全屏；无刻度/4/12/60 刻度、线或点），6 种指针样式（时分秒 / 时分 / 时针 / 扇形反转 / 半圆反转 / 锥形渐变）
- **双地点天气**：实时温度、天气描述、体感温度（与原版相同公式）、湿度、风速，10 分钟刷新
- **7 天预报**：最高/最低温、天气图标，1 小时刷新，可切换地点
- **月历**：点击日期打开，‹ › 翻月，周末着色，今日高亮
- **位置管理**：地名搜索（Nominatim）、GPS 当前位置 + 逆地理编码
- **工具栏**：明暗主题、数字/模拟切换、帮助、省电模式、屏幕旋转、锁定
- **墨水屏优化**：高对比明暗配色、无动画、常亮、省电模式（秒不重绘）
- **多语言**：中文 / English / 한국어（帮助对话框内切换，其余语言回退英文）

## 四、环境要求与打包

当前对话环境未安装 Java / Gradle / Android SDK，无法直接产出 APK。请在装有 Android Studio 的电脑上：

1. `File > Open` 选择 `EinkClockNative` 目录
2. 等待 Gradle 同步（首次会下载 Gradle 8.2 与 AGP 8.1.4）
3. 调试：连接开启 USB 调试的手机或启动模拟器，点 ▶
4. 正式 APK：`Build > Generate Signed Bundle / APK` → APK → 创建签名密钥 → release → `app/release/app-release.apk`

命令行（需已配置 SDK 并生成 wrapper jar）：

```bash
cd EinkClockNative
./gradlew assembleDebug
# 输出 app/build/outputs/apk/debug/app-debug.apk
```

版本：AGP 8.1.4 / Kotlin 1.9.10 / Gradle 8.2 / minSdk 24 / targetSdk 34 / versionName 1.2.2-native。

## 五、与原始 APK 的差异

- 多语言从 21 种精简为中文、英文、韩文三套（需要其它语言可继续添加 `values-xx/strings.xml`）
- 模拟时钟的刻度/指针样式按原版状态机做了等价的原生 Canvas 实现，视觉细节（圆角矩形周长精确取点）做了简化
- 新增原版没有的「省电模式」按钮，关闭秒针每秒重绘，更适合墨水屏
- 天气/地名 API 与原版完全一致，仍遵循 MET Norway CC BY 4.0 与 Nominatim ODbL 署名要求

## 六、项目结构

```
EinkClockNative/
├── README.md, preview.html
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/src/main/
    ├── AndroidManifest.xml
    ├── java/com/example/einkclock/
    │   ├── MainActivity.kt        # 界面与全部交互
    │   ├── AnalogClockView.kt     # 原生 Canvas 模拟时钟
    │   ├── Settings.kt            # SharedPreferences（替代 localStorage）
    │   ├── Net.kt / WeatherRepository.kt / GeoRepository.kt  # 原生网络层
    │   └── Models.kt              # 数据模型
    └── res/
        ├── layout/                # 主界面、位置搜索对话框
        ├── values{, -zh, -ko}/    # 三语言字符串、主题、颜色
        └── drawable/
```
