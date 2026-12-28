# ZenKit 相机（ZenKit Camera）

面向国内使用习惯的 Android 原生相机应用，全简体中文界面，对标 OPPO ColorOS 17 系统相机，纯本地运行：不声明 `INTERNET` 权限，无账号、无云同步、无广告、无统计，是 ZenKit 中文化工具套件的一员。

> 当前状态：**MVP 1.0.0**（`assembleDebug` 构建成功，56 个 JVM 单元测试全部通过，已接入 ZenKit v2 统一相机图标）。已在 Android 16 模拟器上实测启动、权限、取景预览与「拍照 → 写入系统相册」；其余交互因共享模拟器被并行任务占用未能逐项核验，详见 `TODO.md`。

## 功能（MVP，对标 ColorOS 17 系统相机）

- **取景预览**：CameraX `Preview` + `PreviewView`（`COMPATIBLE` 模式、`FILL_CENTER` 全屏裁切），Activity 锁定竖屏；相机可用后自动绑定前置 / 后置默认摄像头；打开相机失败时显示中文错误卡片与「重试」。
- **拍照**：`ImageCapture`（低延迟模式，内存 JPEG 回调），按拍摄时间摆正方向，按「照片画质」重新压缩（标准 90% / 高清 98%），按设置叠加水印后写入系统相册 `DCIM/Camera/IMG_yyyyMMdd_HHmmss.jpg`；拍照处理中快门显示进度并防止重复触发；成功后 Snackbar 提示「照片已保存到系统相册」。
- **水印（仅照片）**：左下角橙色竖条 + 「ZenKit 相机」+ 中文日期时间与星期（`yyyy年M月d日 EEE HH:mm`），随照片像素等比绘制。
- **录像**：CameraX `VideoCapture` + `Recorder`，写入 `DCIM/Camera/VID_yyyyMMdd_HHmmss.mp4`；画质 720P / 1080P / 4K（设备不支持时由 CameraX `FallbackStrategy` 自动回退到相近档位）；支持开始、暂停、继续、停止；顶部胶囊显示录制时长（只累计有效录制时段，暂停不计时，暂停时显示「已暂停」）；录制中 / 暂停中锁定模式切换、镜头切换、设置入口。
- **录像声音**：已授予麦克风权限时录制带声音的视频；未授权时仍可录制但为无声视频，并给出一次提示。
- **前后摄切换**：仅当设备同时存在前置与后置摄像头时显示切换按钮；录像中或拍照处理中禁用；切换后回到 1x；目标镜头不存在时回退到可用镜头，无任何摄像头时提示「未检测到可用摄像头」。
- **闪光灯**：关 / 自动 / 开三档循环；拍照模式映射到 `ImageCapture` 闪光灯模式；录像模式下「开」表示常亮补光（手电筒）。设备无闪光灯单元时隐藏按钮。
- **变焦与对焦**：取景区域双指捏合变焦（按当前倍率 × 手势比例后夹取到设备范围）；快捷档位胶囊（超广角若可用 + 1x + 2x，实际不可用时只显示设备支持的档位）；非档位倍率时显示当前倍率标签；点击取景区域对焦并显示短暂对焦圈（`FocusMeteringAction`，3 秒自动取消）。
- **网格线**：可开关三等分辅助线（2 横 2 竖）。
- **最近拍摄缩略图与预览**：左下角缩略图显示最近一次拍摄的照片（或视频首帧，带播放角标）；点击进入全屏预览：照片按最长边 2048 采样解码显示，视频用系统 `VideoView` 循环播放、点击暂停 / 继续；顶部显示文件名与拍摄时间（视频另带时长），底部提示保存位置；返回键或关闭按钮退出。最近拍摄记录持久化，重启后仍可点开。
- **设置面板**：底部弹层（Material 3 `ModalBottomSheet`）：照片画质（标准 / 高清）、视频画质（720P / 1080P / 4K）、水印开关（仅照片）、网格线开关；修改即时生效并持久化到 SharedPreferences。录像中禁用入口。
- **权限**：首次进入展示全屏引导页说明用途；申请 `CAMERA`、`RECORD_AUDIO`，Android 9 及以下额外申请 `WRITE_EXTERNAL_STORAGE`；拒绝后出现「前往系统设置开启权限」；从系统设置返回前台自动复查权限。
- **视觉**：全屏深色取景界面，顶部与底部渐变遮罩承载控件，ZenKit 橙色 `#FF9A45` 作为强调色；图标全部为手写 `ImageVector`，无 material-icons 依赖。

## 技术栈

- Kotlin 2.4.21 + Jetpack Compose + Material 3
- AGP 9.4.1（内置 Kotlin）+ Gradle 9.8.2，Java 17 兼容，JDK 22 构建
- minSdk 26 / targetSdk 36 / compileSdk 36
- 相机：CameraX 1.6.2（`camera-core` / `camera-camera2` / `camera-lifecycle` / `camera-view` / `camera-video`）
- 共享设计系统：`com.zenkit:common`（不修改共享库，通过 `-PzenkitCommonPath` 以组合构建引用本地源码）
- 依赖原则：除 Compose / AndroidX / CameraX / `zenkit-common` 外不引入其他三方库；缩略图采样解码、水印绘制、图标均自研 / 自绘

## 模块与目录

```text
app/src/main/kotlin/com/zenkit/camera/
  domain/     纯 Kotlin 业务逻辑（无 Android 依赖，可 JVM 单测）：
              CameraMode（拍摄模式 / 镜头 / 录像状态 / 闪光灯档位）、CameraQuality（照片 / 视频画质）、
              CameraSettings + SettingsCodec、ShutterPolicy（快门与各控件可用性规则）、
              RecordingTimer（录像计时状态机与时长格式化）、ZoomPolicy（倍率夹取、手势换算、档位与标签）、
              PhotoNaming（文件名与 DCIM/Camera 落盘约定）、WatermarkFormatter（水印文案）、
              PermissionPolicy（按系统版本申请与判定权限）、LastCapture + LastCaptureCodec（最近拍摄记录）、
              CameraPreferences（设置 / 最近拍摄持久化接口）
  data/       CameraStore（SharedPreferences 实现 CameraPreferences）、
              MediaOutputStore（MediaStore 写入照片 / 视频输出选项，Android 10+ 与旧系统双路径）、
              PhotoSaver（旋转校正、水印叠加、重编码、写入相册）、
              WatermarkPainter（左下角水印绘制）、MediaPreviewLoader（缩略图 / 预览图采样解码与视频首帧）、
              AppContainer（依赖容器）
  camera/     CameraController（相机引擎抽象 + CameraCapabilities + Listener 回调）、
              CameraXController（CameraX 绑定预览 / 拍照 / 录像，设置、闪光灯、补光、变焦、对焦）
  ui/         CameraUiState（单一界面状态 + 派生属性）、CameraViewModel（操作翻译与回调归并）、
              CameraApp（主题 + 权限闸门 + 取景页 + 预览浮层 + Snackbar）、CameraScreen（取景界面）、
              SettingsSheet（设置底部弹层）、PhotoPreviewScreen（照片 / 视频全屏预览）、
              PermissionScreen（权限引导页）
  ui/components/  CameraIcons（自绘图标）、CameraComponents（工具按钮、圆形按钮、分段选择、开关行、分组标题）
  ui/theme/   CameraTheme（CameraPalette、CameraShapes、CameraTypography，包裹 ZenKitTheme 深色）
  MainActivity.kt / CameraApplication.kt
app/src/main/res/
  mipmap-anydpi-v26/ic_launcher.xml、ic_launcher_round.xml（Adaptive Icon）
  mipmap-xxxhdpi/ic_launcher_foreground.png、ic_launcher_background.png（ZenKit v2 相机图标前景 / 背景层）
  mipmap-mdpi ~ xxxhdpi/ic_launcher.png、ic_launcher_round.png（完整图标兜底）
app/src/test/java/com/zenkit/camera/
  domain/     8 个测试类（LastCaptureCodec、PermissionPolicy、PhotoNaming、RecordingTimer、
              SettingsCodec、ShutterPolicy、WatermarkFormatter、ZoomPolicy），共 36 个
  ui/         CameraViewModelTest（内存假引擎 + 内存偏好 + 可控单调时钟），共 20 个
```

设计要点：

- `domain/` 不依赖 Android；`CameraViewModel` 只依赖 `CameraController` 与 `CameraPreferences` 抽象，构造时可注入假引擎、假偏好与单调时钟，全部界面逻辑都能在 JVM 上同步驱动测试。
- `CameraController` 把 CameraX 的异步回调整理成 `Listener`（绑定、缩放、拍照忙闲 / 成功 / 失败、录像开始 / 暂停 / 继续 / 结束、错误）；`CameraXController` 的所有公开方法与 CameraX 回调都在主线程，拍照后的解码 / 水印 / 压缩放在单线程 IO 池，完成后切回主线程。
- 录像计时用单调时钟（`System.nanoTime()`）驱动 `RecordingTimer`，与 CameraX 回调解耦；界面在录制 / 暂停期间每 200ms 调一次 `tick()`。
- 写入系统相册：Android 10+ 用 MediaStore `RELATIVE_PATH=DCIM/Camera` + `IS_PENDING`（先占位写入再转正，失败回滚删除）；Android 9 及以下直接写入公共 `DCIM/Camera` 并写 `DATA` 列；视频直接由 `MediaStoreOutputOptions` 交给 CameraX 写入。
- 画质变化时才重新绑定用例；若当时正在录像或拍照处理中，则延迟到结束后再重绑（`pendingRebind`）。闪光灯模式在每次绑定后重新应用；补光只在录像模式 + 闪光灯「开」时开启。
- 拍照后处理（`PhotoSaver`）把内存 JPEG 解码为 `ARGB_8888` 位图摆正、可选叠加水印、再按设置的 JPEG 质量重新压缩写盘。
- 主题：`ZenKitTheme` 只覆盖部分 Material 3 颜色槽位，因此在 `ui/theme/CameraTheme` 提供 `CameraPalette`（背景、面板、文字、次文字、强调橙、危险色等）+ `CameraShapes` / `CameraTypography`，通过 `CompositionLocal` 下发。

## 构建与测试

环境要求：JDK 17+（本机使用 JDK 22）、Android SDK（compileSdk 36）。本机离线开发，需要本地 `zenkit-common` 源码：

```bash
# 单元测试
./gradlew :app:testDebugUnitTest -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --console=plain

# 构建 debug APK（产物：app/build/outputs/apk/debug/app-debug.apk）
./gradlew :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --console=plain
```

- 联网环境下可去掉 `-PzenkitCommonPath`（`settings.gradle.kts` 在未传入时直接从仓库解析 `com.zenkit:common`），或加 `--offline` 离线构建。
- C 盘紧张时可指定 `GRADLE_USER_HOME=F:/gradle` 复用已有依赖缓存。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `CAMERA` | 取景预览、拍照与录像（必需） |
| `RECORD_AUDIO` | 录像时录入声音；不授权时降级为无声录像（可选） |
| `WRITE_EXTERNAL_STORAGE`（maxSdkVersion 28） | Android 9 及以下写入公共 `DCIM/Camera` 目录 |

已用 `aapt2 dump badging` 校验：APK 清单**不包含 `INTERNET` 权限**；除上表三项外，合并清单只额外带有 `ACCESS_NETWORK_STATE`（由 `camera-video` 传递依赖的 `androidx.media3:media3-common` 自动声明，普通权限，应用自身不发起任何网络请求）与 AndroidX 自动生成的 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`（签名级自定义权限）。

## 隐私说明

- 纯本地：不联网、无账号、无云同步、无第三方 SDK。
- 拍摄的照片与视频只写入本机系统相册 `DCIM/Camera`，不离开设备。
- 应用内只保存两份 SharedPreferences（`camera_prefs`）：相机设置（`camera_settings`）与最近一次拍摄的引用（`last_capture`，仅用于缩略图与预览入口）。
- 应用未申请媒体读取权限，预览只读取自己刚写入的 MediaStore `Uri`。

## 已知限制与未完成项

完整清单与后续计划见 `TODO.md`，主要包括：

- 模拟器逐项核验未完成：共享 AVD 被并行任务持续占用，只实测了启动、预览与拍照落盘；设置面板、网格 / 水印实拍、录像暂停 / 继续、前后摄切换、全屏预览等仅由单元测试覆盖逻辑，尚未在设备上目视确认。
- 预览为全屏裁切（`FILL_CENTER`），照片为传感器 4:3 画幅，取景画面与成片视野不完全一致；不支持画幅切换、横屏与方向变化。
- 水印仅支持照片且内容固定，不支持视频水印、自定义文案或位置。
- 无专业模式（手动 ISO / 快门 / 白平衡 / 对焦）、夜景、HDR、人像虚化、美颜、滤镜、连拍、定时拍照、动态照片等 ColorOS 相机高级能力。
- 录像暂停依赖设备与 CameraX 支持，不支持时提示「当前设备不支持暂停录像」；预览视频使用系统 `VideoView`，无进度条与音量控制。
- 录像期间按返回键退出应用会直接停止，不保证保存当前录像；未提供前台服务，退到后台 / 锁屏时录像可能随生命周期停止而中断。

## 相关文档

- 变更记录：`CHANGELOG.md`
- 待办与已知问题：`TODO.md`
