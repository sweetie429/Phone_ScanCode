# SmartScan IME · Android 扫码输入法

让 Android 手机和 PDA 通过摄像头扫描条码、二维码，并将结果直接输入到当前应用的输入框。

SmartScan IME 将扫码功能集成到系统输入法中，适用于 WMS、MES、ERP 等业务应用中的物料编号、容器码、托盘号和工单号录入，也可用于聊天框、浏览器表单等支持系统输入法的场景。

点击输入框，切换到 SmartScan IME，再点击键盘上的扫码按钮，即可完成「扫描 → 录入 → 按配置发送 Enter / Tab」。扫码结果通过 Android `InputConnection.commitText()` 提交，无需复制粘贴。

> 本仓库名为 `Phone_ScanCode`，当前工程名称为 `SmartScanIME`。当前实现是 Android 本机扫码输入法，仓库中未包含 PC 端接收程序或手机向 PC 传输扫码结果的功能。

## 当前版本

| 项目 | 当前配置 |
| --- | --- |
| 版本 | `4.0.0`（`versionCode = 9`） |
| 应用名称 | SmartScan IME |
| 包名 | `com.smartscan.ime` |
| 最低系统 | Android 8.0（API 26） |
| 目标 / 编译 SDK | API 36 |
| CPU 架构 | `arm64-v8a` |

## 主要功能

### 输入法内扫码

- 摄像头预览直接显示在输入法区域，适合边扫码、边录入。
- 单次模式下，成功录入后返回普通键盘；连续模式下保留扫码面板，便于逐条录入。
- 支持自动聚焦、自动曝光和手电筒。
- 根据条码在预览画面中的实际位置过滤结果：条码框中心需位于扫码框内，且至少 70% 的条码框面积处于框内。
- 支持提示音、震动、自动回车和自动 Tab。
- 首次使用会打开独立扫码页面申请相机权限；授权后优先使用输入法内扫码。

### 日常键盘与中文输入

- 支持 QWERTY 英文、数字、符号、大小写切换、空格和回车。
- 支持中文拼音候选，点击候选或按空格提交首选词。
- 中文引擎优先使用 Rime；初始化期间或引擎不可用时，回退到内置本地拼音引擎。
- 本地拼音引擎支持常用词、部分拼音和首字母匹配，并包含「容器码」「物料编号」等业务词汇。
- 提供中 / EN 切换、系统输入法切换和低 / 中 / 高三档键盘高度。
- 删除键短按删除字符；长按后向上滑动可请求清空当前输入框，减少误触。

### 扫码文本处理

- 自定义前缀、后缀。
- 去除首尾空白，转换大写或小写。
- 正则表达式替换。
- 最小、最大长度校验。
- 时间窗内重复内容过滤。

### 设置与历史记录

- 使用 DataStore 保存扫码设置。
- 使用 Room 保存成功录入的扫码内容、码制和时间。
- 支持历史搜索、单条删除、全部清空，以及将当前列表导出为 CSV。
- 支持历史保留数量设置。
- 设置页面支持浅色、深色和跟随系统主题。

## 支持的码制

| 类型 | 码制 |
| --- | --- |
| 一维码 | Code 128、Code 39、Code 93、EAN-8、EAN-13、UPC-A、UPC-E、ITF、Codabar |
| 二维码及堆叠码 | QR Code、Data Matrix、Aztec、PDF417 |

识别能力由 Google ML Kit Barcode Scanning 提供，效果受摄像头、光线、对焦、打印质量和条码尺寸影响。

## 开始使用

1. 在兼容的 Android 设备上安装 APK，并打开 **SmartScan IME**。
2. 点击应用首页的启用输入法按钮，在系统设置中启用 **SmartScan IME**。
3. 点击选择输入法按钮，将当前输入法切换为 **SmartScan IME**。
4. 在目标应用中点击需要录入的输入框，再点击键盘上的摄像头按钮。
5. 首次使用时授权相机权限，将条码放入扫码框内并等待识别。
6. 扫描成功后，结果会按设置处理并输入到当前输入框。

默认开启 **Auto Enter**，录入后会发送回车。聊天应用可能因此发送消息，业务页面也可能触发查询或提交；如只需填写文本，请先在设置中关闭此项。

键盘上的 **Lang** 键用于打开系统输入法选择器，**中 / EN** 键用于切换 SmartScan IME 自身的中文和英文输入模式。

## 常用设置

| 设置 | 默认值 | 作用 |
| --- | --- | --- |
| Auto Enter | 开启 | 文本成功录入后发送 Enter |
| Auto Tab | 关闭 | 文本成功录入后发送 Tab；与 Enter 同时开启时，先 Enter 后 Tab |
| Continuous Scan | 关闭 | 连续识别并录入多条内容 |
| Beep / Vibrate | 开启 | 扫码提示音和震动反馈 |
| Prefix / Suffix | 空 | 在处理后的文本两端添加固定内容 |
| Trim Space | 开启 | 去除原始文本首尾空白 |
| Uppercase / Lowercase | 关闭 | 转换文本大小写；同时开启时优先转大写 |
| Regex Replace | 关闭 | 按正则表达式替换文本 |
| Min Length / Max Length | `0` / `0` | 校验处理后、添加前后缀之前的长度；`0` 表示不限制 |
| Scan Delay | `600 ms` | 同一原始条码的重复识别间隔，也用于处理后的重复内容过滤 |
| Duplicate Filter | 开启 | 在 Scan Delay 时间窗内过滤连续重复的处理结果 |
| History Limit | `300` | 保留的扫码历史条数 |
| Dark Mode | System | 设置页面主题 |

独立扫码页面还提供 **Auto Close Scanner**（默认开启）和 **Keep Camera Alive**（默认关闭）。当前输入法内扫码面板的关闭行为由 **Continuous Scan** 决定：单次录入后返回键盘，连续扫码时保留面板。相机是否能在后台继续工作仍受 Android 生命周期和系统限制。

### 文本处理示例

例如条码原文为 `]C100123456`，希望只录入 `00123456`：

1. 开启 **Regex Replace**。
2. 将 **Regex Pattern** 设置为 `^\]C1`。
3. 将 **Replacement** 留空。

文本处理顺序为：去除首尾空白 → 正则替换 → 大小写转换 → 长度校验 → 重复过滤 → 添加前后缀 → 录入输入框 → 按配置发送 Enter / Tab。

## 从源码构建

### 开发环境

- 使用支持 Android Gradle Plugin `9.2.1` 的 Android Studio。
- 安装 Android SDK Platform 36。
- 为 Gradle 配置兼容的 JDK，工程源码和字节码目标为 Java 17。
- 使用工程自带的 Gradle Wrapper，当前版本为 `9.6.1`。
- 首次同步需要联网下载 Gradle 和 Maven 依赖。

项目通过 `app/libs/moqi-ime.aar` 接入 Rime 相关原生库，该文件已纳入 Git 管理，构建时需要保留。

### 获取工程

```bash
git clone https://github.com/sweetie429/Phone_ScanCode.git
cd Phone_ScanCode
```

在 Android Studio 中打开工程根目录，完成 SDK 路径配置和 Gradle Sync 后构建。也可以在已配置 Android SDK 路径的终端执行以下命令。

Windows PowerShell：

```powershell
.\gradlew.bat :app:assembleDebug
```

macOS / Linux：

```bash
bash ./gradlew :app:assembleDebug
```

生成的调试 APK 位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

本地 `dist/` 用于按版本保存 APK，已被 `.gitignore` 排除，克隆仓库不会包含该目录中的安装包。

### 运行已有单元测试

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

已有测试覆盖本地拼音候选、首字母匹配及本地输入引擎的部分状态行为。相机识别、Rime 原生库、系统输入法切换和不同应用的输入兼容性需要在真机上验证。

## 技术与目录

工程使用 Kotlin、XML / ViewBinding、Material 3、ViewModel、StateFlow 和 Repository 组织界面与数据逻辑；相机使用 CameraX，扫码使用 ML Kit，设置和历史分别使用 DataStore 与 Room，日志使用 Timber。

```text
app/
├── libs/moqi-ime.aar              # Rime 相关 Android SDK
└── src/
    ├── main/
    │   ├── java/com/smartscan/ime/
    │   │   ├── ime/               # 输入法服务、键盘、内嵌扫码面板
    │   │   │   └── engine/        # 中文引擎接口、Rime 与本地回退实现
    │   │   ├── scanner/           # CameraX、条码分析与独立扫码页
    │   │   ├── settings/          # 设置页面与设置仓库
    │   │   ├── datastore/         # 设置持久化
    │   │   ├── history/           # Room 数据库与历史页面
    │   │   ├── repository/        # 历史数据访问封装
    │   │   ├── model/             # 扫码设置与主题模型
    │   │   ├── ui/                # 首页与输入法启用入口
    │   │   └── util/              # 扫码结果处理与待提交队列
    │   ├── res/                   # 布局、主题和输入法配置
    │   └── AndroidManifest.xml
    └── test/                      # 本地拼音相关单元测试
```

主要实现入口：[输入法服务](app/src/main/java/com/smartscan/ime/ime/SmartInputMethodService.kt)、[条码分析器](app/src/main/java/com/smartscan/ime/scanner/BarcodeAnalyzer.kt)、[扫码文本处理](app/src/main/java/com/smartscan/ime/util/ScanResultProcessor.kt)、[中文混合引擎](app/src/main/java/com/smartscan/ime/ime/engine/HybridChineseInputEngine.kt)。

## 兼容性与数据说明

- 当前构建仅包含 `arm64-v8a` 原生库，适用于支持该架构的设备；32 位 ARM 和 x86 / x86_64 模拟器不在当前 APK 的支持范围内。本地拼音回退不能改变 APK 的架构要求。
- 输入依赖目标应用提供有效的 Android `InputConnection`。自绘输入框、特殊安全输入框或主动拦截软键盘的应用需要单独验证，不能据此保证所有应用均可使用。
- Rime 在后台初始化，就绪后会在输入空闲时切换；不可用时使用内置本地拼音。候选效果与实际引擎和词库有关。
- 应用主 Manifest 声明相机和震动权限；相机权限用于扫码，震动用于提示反馈。
- 设置通过 DataStore 保存，扫码历史保存在本机 Room 数据库中，CSV 由用户选择位置导出。工程开启了 Android 备份，并在备份规则中包含历史数据库，系统可能根据设备设置备份或迁移这些数据。

## 相关项目

- [Android CameraX](https://developer.android.com/media/camera/camerax)
- [Google ML Kit Barcode Scanning](https://developers.google.com/ml-kit/vision/barcode-scanning/android)
- [Rime / librime](https://github.com/rime/librime)
- [moqi-im-android](https://github.com/gaboolic/moqi-im-android)
