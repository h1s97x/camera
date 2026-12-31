# Changelog

All notable changes to Camera will be documented in this file.

The format is based on Keep a Changelog.

## [0.0.5] - 2027-01-01

### 变更

- 版本号升至 `0.0.5`（`VERSION_NAME=0.0.5`，`VERSION_CODE=5`），包含以下自 `0.0.4` 以来的全部改动；未打 tag。

### Added

- CI 与覆盖率门禁：`.cnb.yml` 新增 `main.pull_request` 流水线 `pull-request-check`，PR 创建、重新打开或源分支推送时运行 `:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck`、`:app:koverXmlReportDebug`、`:app:koverVerifyDebug`，不引用密钥、不同步 GitHub；`main.push` 的 `build-and-test` 同步补齐 Kover 报告与门槛校验任务，`sync-to-github` 仍只在 `main.push` 执行。
- Kover 行覆盖率门槛：`app/build.gradle.kts` 新增 debug 变体验证规则 `minBound(15)`，行覆盖率不得低于 15%（当前基线 19.54%，919 / 4702 行），低于门槛时 `koverVerifyDebug` 失败并阻断流水线；未新增运行时依赖。
- `README.md` 新增「CI 与覆盖率」章节，`docs/ENGINEERING.md` 更新 CI 命令、覆盖率门槛与五指标基线，`TODO.md` 同步本轮工程记录与未验证项。

### Changed

- 本轮仅铺设 CI 与覆盖率，不改变业务功能，不新增运行时依赖。

## [0.0.4] - 2026-12-31

### 变更

- 版本号升至 `0.0.4`（`VERSION_NAME=0.0.4`，`VERSION_CODE=4`），包含以下自 `0.0.3` 以来的全部改动；未打 tag。

### Added

- 音量键快门：新增 `VolumeKeyPolicy`，取景页空闲且快门可用时音量加 / 减键等同按一次快门（长按重复忽略；预览 / 设置面板打开、无相机权限或快门不可用时交还系统调节音量）；`MainActivity` 配套消费抬起事件避免弹出系统音量条，退后台复位。补充 `VolumeKeyPolicyTest`。
- 视频预览音量调节：新增 `VideoVolumePolicy`（0–100% 音量、静音切换记住并恢复最近可听音量、拖到 0 自动静音、调大自动解除、忽略非有限值并夹取范围）；视频预览控制条改为两行，新增静音键旁的音量滑块与百分比，进度与音量滑块补充无障碍描述。补充 `VideoVolumePolicyTest`。
- 视频预览逐帧步进：新增 `FrameStepPolicy`（按采集帧率计算每帧时长，缺失时按总帧数 / 时长估算，非法值回退 30fps 约 33ms；步进夹取在 0 到总时长）与 `VideoFrameRateReader`；预览进度行新增上一帧 / 下一帧按钮，点击先暂停再以 `SEEK_CLOSEST` 步进并同步进度；新增 `CameraIcons.ChevronLeft`。补充 `FrameStepPolicyTest`。

### Changed

- 单测补齐至 253 个（29 个测试文件，0 失败）：新增上述 3 个策略测试文件。
- `README.md`、`TODO.md` 与 `docs/DEVICE_ACCEPTANCE.md` 同步音量键快门、视频预览音量与逐帧说明及第三轮真机验收项。

## [0.0.3] - 2026-12-31

### 变更

- 版本号升至 `0.0.3`（`VERSION_NAME=0.0.3`，`VERSION_CODE=3`），包含以下自 `0.0.2` 以来的全部改动；未打 tag。

### Added

- 连拍张数可选：设置面板开启「连拍模式」后显示 3 / 5 / 10 张分段选择；点按快门与长按快门均按所选张数执行，进度与完成提示随总张数变化（如「连拍 1/3」「已连拍 10 张照片」）。`CameraSettings` 新增 `burstCount`（编码字段 `bn`，缺失或非法值回退默认 5 张），`BurstPolicy` 新增 `COUNT_OPTIONS` / `isValidCount`，补充配置编解码、策略与 ViewModel 单测。
- 照片预览旋转与惯性滑动：预览右下角新增旋转按钮，每点一次顺时针旋转 90°（0→90→180→270→0），宽高互换时自动补偿 Fit 缩放避免超出屏幕，旋转后重置缩放并带触感与角度朗读；放大后单指拖动松手按速度指数惯性滑动，到达边缘自动停止，双指捏合结束不触发惯性。`PhotoZoomPolicy` 新增 `nextRotation` / `rotationDegrees` / `isQuarterTurn` / `clampOffset` 与单测，新增 `CameraIcons.Rotate`。

### Changed

- 拍照解码内存优化：`PhotoSaver` 先读取 JPEG 尺寸，再按分辨率档位用 2 的幂次 `inSampleSize` 采样解码（采样后长边不低于目标长边的 90%，随后再精确缩放到标准 1920 / 高清 4096），仅在开启水印时请求可写位图；原图档行为不变。新增 `PhotoDecodePolicy` 与单测，降低高像素照片在标准 / 高清档的内存峰值。
- 单测补齐至 239 个（26 个测试文件，0 失败）：新增 `PhotoDecodePolicyTest`，扩充 `PhotoZoomPolicyTest`、`BurstPolicyTest`、`SettingsCodecTest`、`CameraViewModelTest`。

## [0.0.2] - 2026-12-30

### 变更

- 版本号升至 `0.0.2`（`VERSION_NAME=0.0.2`，`VERSION_CODE=2`），包含以下自 `0.0.1` 以来的全部改动；未打 tag。

### Added

- 曝光补偿（EV）拖动：点击对焦 / 测光后可在取景画面上下拖动调整曝光（约 200dp 对应 1 EV，步长按设备能力读取并容错回退 1/3 EV），右侧显示竖向 EV 刻度条与当前文案（如 `EV +0.7`），点击 EV 标签归零；对焦圈保留约 1.6 秒，曝光拖动期间保持显示并在松手后重新计时；切换镜头时曝光归零；新增 `ExposurePolicy`（夹取、步长、拖动换算、文案与刻度位置）及 `ExposurePolicyTest`，`CameraViewModel` / `CameraUiState` / `CameraXController` 补齐曝光状态与 `setExposureCompensationIndex` 调用。
- 双指变焦倍率提示：双指捏合缩放期间在变焦条上方显示当前倍率标签，松手后保留约 0.9 秒再隐藏；与快捷档位选中态联动。
- 拍后回看删除与分享：全屏预览顶部新增分享 / 删除按钮；分享通过系统分享面板（`ACTION_SEND` + `EXTRA_STREAM` + `ClipData` 读权限）发送当前照片或视频，无法调起时提示；删除先弹确认对话框，确认后从系统相册删除（Android 10+ 走 `ContentResolver.delete`，Android 9 及以下兼容文件路径回退），删除中禁用操作并提示「正在从系统相册删除…」，成功后清除最近拍摄记录，失败保留记录并提示原因；新增 `CaptureActionPolicy`、`MediaOutputStore.deleteCapture`、`CameraPreferences.clearLastCapture` 与对应单测。
- 录像防抖开关：设置面板新增「录像防抖」开关（`CameraSettings.videoStabilizationEnabled`，`SettingsCodec` 增加 `stab=` 字段，默认开启），通过 CameraX `VideoCapture.Builder.setVideoStabilizationEnabled` 在绑定时启用；绑定前查询 `Recorder.getVideoCapabilities` 判断设备是否支持，不支持或查询失败时自动降级为普通录像，设置项置灰并说明原因，ViewModel 忽略不支持设备上的切换但仍保留偏好，切换镜头后按新镜头能力刷新；录像中启用防抖时顶部录制胶囊显示「防抖」角标；新增编解码 / UiState / ViewModel 单测。
- 相机权限引导与异常提示：`PermissionPolicy` 新增 `guide`（按未申请 / 已拒绝 / 永久拒绝给出对应标题与说明）和 `items`（按系统版本列出相机、麦克风、旧系统存储权限及「必需 / 可选」标记），权限引导页改为动态文案并展示权限项卡片；新增 `CameraErrorPolicy` 将 CameraX 打开失败原因归类为相机被占用、系统停用、无权限、未检测到摄像头等中文提示，控制器统一复用。
- 模式切换滑动胶囊：拍摄 / 视频模式选择改为胶囊容器 + 滑动选中块（弹簧动画），选中块随模式平滑移动，补充触感与 `selected` 无障碍语义；统一控件按压回弹与触感反馈。
- 单测补齐至 230 个：新增 `ExposurePolicyTest`、`CaptureActionPolicyTest`、`CameraErrorPolicyTest`，扩充 `SettingsCodecTest`、`CameraUiStateTest`、`CameraViewModelTest`、`PermissionPolicyTest`。
- 倒计时拍照新增 5 秒档位：`COUNTDOWN_OPTIONS` 扩展为 0 / 3 / 5 / 10 秒，设置面板「倒计时拍照」分段新增「5 秒」，`SettingsCodec` 仅接受已知档位并容错回退；补充 5 秒倒计时精确在 5,000 ms 后触发拍照的 ViewModel 单测。
- 连拍模式：新增 `BurstPolicy`（固定连拍 5 张、仅拍照模式空闲且相机就绪时可启动、进度文案「连拍 n/5」）；设置面板新增「连拍模式」开关（持久化字段 `burst=`），开启后按快门连续拍摄 5 张；长按快门按钮（`combinedClickable`，仅拍照模式生效）无需开启开关也可直接连拍 5 张；`CameraViewModel` 在保存回调中逐张驱动下一拍，取景下方显示「连拍 n/5」进度胶囊，快门文案新增「正在连拍」，全部完成后提示「已连拍 5 张照片」，中途失败提示「…，已保存 n 张」并清理进度；连拍可与倒计时 / 前置屏幕补光衔接（补光与倒计时结束后再开始连拍，取消倒计时同时清除待触发连拍）；`CameraXController` 在拍照处理中将延迟重绑推迟到整组连拍结束；新增 `BurstPolicyTest`（3 个单测）以及编解码 / UiState / ViewModel（5 个）单测。
- 构图辅助水平仪：新增 `LevelPolicy`（加速度计三轴换算倾斜角、无效读数返回 null 静默降级、显示角度夹取 ±30°、±1.5° 判定已水平与无障碍文案）与取景页 `LevelIndicator`（开启后通过 `SensorManager` 订阅 `TYPE_ACCELEROMETER`，取景中央绘制固定底线与随设备倾斜旋转的水平参考线，已水平时高亮主题色，释放页面或关闭开关时注销监听；设备无重力传感器或注册失败时静默不显示）；`CameraSettings` 新增 `levelEnabled`（`SettingsCodec` 增加 `lv=` 字段，旧配置缺省关闭），设置面板「辅助功能」新增「水平仪」开关并持久化；原有九宫格网格线开关保持不变，两者均在设置中独立开关并持久化；新增 `LevelPolicyTest`（5 个单测）以及编解码 / ViewModel 单测；单测总数 183 → 200。
- 拍照画幅比例切换：新增 `PhotoAspectRatio`（4:3 / 1:1 / 16:9，竖屏成片对应 3:4 / 1:1 / 9:16，默认 4:3），取景页顶部新增画幅快捷按钮（仅拍照模式空闲时循环切换）并在设置面板加入「照片画幅比例」分段选择；预览容器、快门区布局与 CameraX `ViewPort` 随画幅切换（视频固定 9:16），取景与成片共享同一裁剪区域；`CameraSettings` 新增 `photoAspectRatio`（`SettingsCodec` 增加 `ar=` 字段并容错回退默认）；新增 `PhotoAspectRatioTest`（3 个单测）以及编解码 / UiState / ViewModel 单测。
- 照片分辨率档位：新增 `PhotoResolution`（标准长边 ≤1920px / 高清 ≤4096px / 原图），`PhotoSaver` 在旋转摆正后按长边等比降采样再叠加水印与压缩，`CameraSettings` 新增 `photoResolution`（`SettingsCodec` 增加 `pr=` 字段，旧配置缺省回退原图）；设置面板新增「照片分辨率」分段选择并显示档位说明；新增 `PhotoResolutionTest`（3 个单测）以及编解码 / ViewModel 单测。
- 视频码率档位：新增 `VideoBitrate`（自动 / 标准 / 高，标准目标 8 / 16 / 48 Mbps、高目标 10 / 20 / 60 Mbps 按分辨率），通过 `Recorder.Builder.setTargetVideoEncodingBitRate` 设置目标码率（设备拒绝时忽略并沿用自动码率）；`RecordingStoragePolicy` 的开录空间门槛与剩余可录时间估算支持码率参数（高码率 ×1.25：125 / 250 / 500 MB 门槛与对应码率估算），空间不足提示附带码率档位；`CameraSettings` 新增 `videoBitrate`（`SettingsCodec` 增加 `vb=` 字段，旧配置缺省回退自动）与 `videoQuality` 设置写入持久化；设置面板「视频画质」更名为「视频分辨率」并新增「视频码率」分段选择；新增 `CameraQualityTest` 码率用例与 `RecordingStoragePolicyTest` / ViewModel / 编解码单测。
- 前置屏幕补光：照片模式、前置镜头且闪光灯为「开」时，按下快门先全屏点亮纯白约 0.35 秒再触发拍照（倒计时结束同样生效）；亮屏期间快门与触控被拦截，退到后台 / 打开设置或预览 / 切换镜头或模式即取消；新增 `ScreenFlashPolicy`（4 个单测）以及 UiState / ViewModel 单测。
- 录像前存储空间检查：按录像画质要求最低可用空间（720P 100 MB / 1080P 200 MB / 4K 400 MB），不足时拦截开录并提示清理，避免录到一半因空间耗尽中断丢素材；新增 `RecordingStoragePolicy`（3 个单测）与 2 个 ViewModel 单测。
- 视频全屏预览支持进度条与静音切换：底部新增控制条（播放 / 暂停、可拖动进度滑块、已播 / 总时长、静音开关），播放中周期同步进度、拖动松手后跳转，暂停时保留中央继续播放键；新增音量开 / 关矢量图标。
- 通用交互与状态组件：`CameraHaptics` / `rememberCameraHaptics` 统一 tick / select / longPress / confirm / reject 触感，`Modifier.pressBounce` 按压回弹，`CameraReveal` 错峰入场；新增 `CameraSettingCard`、`CameraHairline`、`CameraPillButton`、`CameraLoadingBlock`、`CameraEmptyBlock`、`CameraShimmerBox`。

- 自定义水印标题：设置面板水印开关下新增标题输入框（最多 12 字，留空回退默认「相机」），`CameraSettings` 新增 `watermarkTitle` 并容错编解码（字段缺失回退默认、`%` 与 `|` 转义），`WatermarkFormatter` 新增 `sanitizeTitle` 与自定义标题重载，`PhotoSaver` / `CameraXController` 透传标题；新增 / 更新多个单测。
- 倒计时拍照：设置里可选关闭 / 3 秒 / 10 秒，快门后取景中央显示倒计时数字，倒计时中再按快门、切换模式或镜头即取消；`CameraSettings` 新增 `COUNTDOWN_OPTIONS` 与 `countdownSeconds` 编解码校验。
- 录像剩余时间：按录像画质估算码率（720P≈1 MB/s、1080P≈2 MB/s、4K≈6 MB/s）与可用空间计算剩余可录时长（上限 99:59:59），录制胶囊在计时旁显示「剩余 xx:xx」；`RecordingStoragePolicy` 新增 `remainingRecordableMs` 与对应单测。
- 桌面长按快捷方式：`res/xml/shortcuts.xml` 提供「拍照」「录像」两项静态快捷方式，`MainActivity` 改为 `singleTop` 并通过 `LaunchAction` 在启动 / 复用时切到对应模式。
- 主题图标单色层：新增 `drawable/ic_launcher_monochrome.xml` 与 `mipmap-anydpi-v33` 自适应图标，接入 API 33+ `<monochrome>` 图层，v26 基础图标不变。

- 视频预览倍速：底部控制条新增倍速按钮，按 1x → 1.5x → 2x 循环切换并同步到播放器，暂停状态下切换保持暂停；新增 `PlaybackSpeed` 策略（3 个单测）。
- 新增 `CameraUiStateTest`（6 个单测）覆盖派生状态：拍摄 / 暂停状态下的计时文案、剩余时长文案、控件锁定、预览可用性与变焦档位 / 标签。
- 水印位置可选：设置面板水印开启后新增「左下 / 右下 / 左上 / 右上」四角分段选择，`CameraSettings` 新增 `watermarkPosition`（`SettingsCodec` 增加 `wp=` 字段，旧配置缺省回退左下角），`WatermarkGeometry` 计算四角布局并供 `WatermarkPainter` 使用；新增 `WatermarkPositionTest`（5 个单测）与编解码 / ViewModel 单测。
- 照片预览缩放：照片全屏预览支持双指缩放（1x–4x）、放大后拖动查看、双击在 1x 与 2.5x 间切换；双击改为以点击位置为中心放大到 2.5x（点击点保持原位，靠边自动夹取平移范围），再次双击还原 1x；`PhotoZoomPolicy.toggle` 新增点击坐标与视图尺寸参数，新增 4 个边界单测。
- 领域枚举契约单测：新增 `CameraModeTest` / `CameraQualityTest`（7 个单测）覆盖镜头切换、闪光灯三档循环与录像补光开关、模式文案、照片 / 视频画质标签与存储门槛递增。
- 单测补齐：`SettingsCodec` / `LastCaptureCodec` / `RecordingTimer` / `ZoomPolicy` / `PermissionPolicy` / `RecordingStoragePolicy` / `WatermarkFormatter` / `ShutterPolicy` / `PhotoNaming` / `LaunchAction` 与 `CameraViewModel` 补充边界与异常场景测试，单测总数 74 → 200。

### Fixed

- 线性变焦与已存水印标题边界加固：`ZoomPolicy.ratioForLinear` 对 NaN 输入按最小 linear 处理，避免返回 NaN 倍率；`SettingsCodec.decode` 读取已存水印标题时也把控制字符折成空格再截断，防止旧数据 / 损坏配置把换行等字符带进设置状态；新增 2 个单测。
- 预览缩放与输入清理加固：`PhotoZoomPolicy.transform` 对当前状态里的非有限偏移与非法视图尺寸按 0 处理，避免异常值导致平移边界变成 NaN、后续手势失效；水印标题清理从 `\r\n\t` 扩展到全部控制字符（`WatermarkFormatter.replaceControlChars` 供格式化与 `CameraViewModel.setWatermarkTitle` 共用）；消除视频预览读取 `playbackParams` 的非空类型冗余 Elvis 编译告警；新增 4 个单测。
- 健壮性与边界加固：视频预览在后台才完成准备时不再自动播放出声（仅前台 `STARTED` 及以上才自动播放）；`CameraXController.takePhoto` 同步抛异常时复位拍照忙碌状态并提示失败，避免快门卡在「正在处理照片」；旧系统（Android 9 及以下）照片写入失败时清理残留半截文件；`MediaPreviewLoader` 对 `maxSize <= 0` 的非法请求直接返回 null；变焦档位圆形按钮与视频倍速按钮改为最小尺寸 + 内边距，大字体下文字不被截断。
- 大字体或小屏设备上按钮与分段选择器文字被截断、权限引导页内容无法滚动：权限引导页主内容列改为可纵向滚动，主 / 次按钮与设置面板「完成」按钮改用最小高度 + 纵向内边距并允许文字居中换行；分段选择器与胶囊按钮允许两行显示、高度随字号自适应，避免系统字号调大后文字被裁切。
- 拍照后处理与存储边界加固：`PhotoSaver` 在叠加水印或压缩抛异常时也回收位图，避免大图内存泄漏；`MediaOutputStore.availableBytes()` 在外部目录 `usableSpace` 返回 0（目录缺失 / 不可访问）时回退到内部目录或按未知空间处理，避免误判空间不足拦截录像；旧系统（Android 9 及以下）创建相机目录失败与相册索引写入异常时给出明确失败并清理已落盘的孤立照片文件。
- 水印标题按 UTF-16 字符数截断可能把 emoji 等代理对切成半个字符：`WatermarkFormatter` 新增 `limitTitle` 按码点截断到最多 12 个字，`sanitizeTitle`、`SettingsCodec.decode` 与 `CameraViewModel.setWatermarkTitle` 统一改用，保证 emoji 在边界处不被截坏；新增 4 个单测。
- 设置面板在软键盘弹出、系统大字体或小屏设备上底部选项可能被遮挡且无法滑动：面板内容列改为可纵向滚动并适配 IME 边距，开启水印后的标题输入框、水印位置与网格线开关均可滚动查看与操作。
- 快捷方式启动后切换模式，配置重建（深浅色、字号、语言）或页面恢复时模式被改回快捷方式对应的模式：`LaunchAction` 新增 `modeForLaunch(action, restoring)`，`MainActivity` 仅在首次创建（`savedInstanceState == null`）时应用快捷方式 action，`onNewIntent` 仍立即生效；新增 1 个单测。
- Snackbar 提示一闪而过几乎不可见：原先在 `showSnackbar` 前就清除 `state.message`，状态变化使 `LaunchedEffect` 以 null 重启并取消正在展示的提示；改为展示结束后再调用 `consumeMessage()`，保存成功、无声录像提示、录像错误与空间不足拦截等反馈可正常停留数秒。
- 视频预览退到后台或锁屏后可能继续出声：`PhotoPreviewScreen` 视频内容监听生命周期 `ON_STOP`，播放中自动暂停并同步暂停态（返回后显示继续播放键，不自动恢复）；同时暂停态不再空转进度轮询。
- 相机短暂不可用时录制中无法停止录像：`CameraUiState` 新增 `canPressShutter`，停止录像动作在相机未就绪时仍可按下快门，确保能结束并保存当前录像；`ShutterButton` 改用该属性，新增 1 个 UiState 单测。
- 控制器释放后迟到的拍照回调可能触发异常或回调已销毁界面：`CameraXController` 增加 `released` 标记与重复 `release()` 保护，释放后忽略 `attach` / `retry` / `takePhoto` 与拍照回调，并捕获 IO 线程池已关闭时的 `RejectedExecutionException`。
- 旧系统（Android 9 及以下）同名文件冲突时最近拍摄展示名错误：拍照落盘遇到同名会追加 `_1` 等后缀，但返回的最近拍摄仍记录原始文件名；改为返回实际落盘文件名，录像 `DISPLAY_NAME` 同步为去重后的文件名，保证缩略图预览与相册文件名一致。
- 快门按钮缺少无障碍朗读文案：`CameraUiState` 新增 `shutterLabel`，按屏幕补光 / 倒计时 / 照片处理中 / 拍照 / 开始录像 / 停止录像并保存输出对应文案，并通过语义 `contentDescription` 挂到快门按钮，TalkBack 聚焦时可读出当前动作；新增 2 个 UiState 单测。
- 配置重建（切换深浅色、字号、语言等）后取景可能失效：控制器原先由 Activity 持有、而 ViewModel 跨重建保留，界面与 ViewModel 可能各持一个控制器；改为控制器随 ViewModel 工厂创建并由 ViewModel 对外暴露，`CameraApp` / `CameraScreen` 统一使用同一实例，销毁时由 `ViewModel.onCleared` 释放；`CameraController` 接口补充 `attach` / `detach` / `retry`，新增 1 个 ViewModel 单测。
- 录像与暂停期间禁止打开最近拍摄预览（`ShutterPolicy.canOpenPreview` / `CameraUiState.canOpenPreview`），缩略图同步置灰，避免预览覆盖取景干扰录像控制；新增策略与 ViewModel 单测。
- `CameraXController.release` 关闭拍照后处理线程池，避免页面销毁后工作线程残留。

- 倒计时拍照在打开设置 / 预览、退到后台或相机不可用时自动取消，避免在面板后方或后台意外触发拍照；`CameraViewModel.cancelCountdown` 改为公开并在 `CameraScreen` 生命周期 `ON_STOP` 调用。
- 水印标题输入过滤换行 / 制表符（折为空格），`SettingsCodec` 解码时对超长标题截断到 12 字，避免异常存储值撑破界面。
- 拍照失败后补做挂起的相机重绑定（`CameraXController.finishPhotoFailure` 与成功路径一致处理 `pendingRebind`）。
- 录像中按返回键不再直接退出：改为弹出「结束录制并保存？」确认框（录制中或暂停中均触发，可选「结束并保存」或「继续录制」），录像结束后确认框自动收起；新增 `CameraViewModel.stopRecording()`，仅在录制 / 暂停态生效，空闲时忽略，新增 1 个单测。
- 权限被永久拒绝后仍可前往系统设置：记录是否曾发起过权限申请，并结合 `shouldShowRequestPermissionRationale` 判定永久拒绝；永久拒绝时主按钮直接变为「前往系统设置开启权限」并跳转应用详情页，不再重复弹窗无效的授权申请（`PermissionPolicy.required` / `isPermanentlyDenied`，新增 2 个单测）。

### Changed
- 取景画幅随所选拍照画幅切换：预览容器按 `CameraUiState.previewAspectRatio` 居中显示（照片跟随 4:3 / 1:1 / 16:9 的竖屏比例，视频固定 9:16），切换拍照画幅时重新绑定 CameraX `ViewPort` 以保持取景与成片裁剪一致。
- 设置面板「视频画质」更名为「视频分辨率」，并补充各分辨率与码率目标说明。
- 移除传递依赖带入的 `ACCESS_NETWORK_STATE` 权限：在清单中用 `tools:node="remove"` 移除（由 `camera-video` 传递依赖的 `media3-common` 声明），应用不申请任何网络相关权限。
- 变焦快捷档位补充 5x：`ZoomPolicy.presets` 在最大变焦 ≥5x 时在 2x 之后追加 5x 档位，并更新单测。


- 水印默认标题由「ZenKit 相机」改为「相机」：`WatermarkFormatter.TITLE` 与设置面板水印说明同步去掉品牌前缀，单测断言同步更新。
- 取景画幅与成片一致：预览容器改为按成片比例居中显示（照片 3:4、视频 9:16，切换模式时平滑过渡），并通过 CameraX `ViewPort` 让预览、拍照与录像共享同一裁剪区域，不再因全屏 `FILL_CENTER` 裁切导致取景与成片视野不一致；设备不接受该画幅时自动退回默认绑定；`CameraController` 新增 `setCaptureMode`，新增 1 个单测。
- 权限引导页重设计：顶部径向光晕 + 外圈光环 / 渐变圆 / 白色相机图标主视觉，标题、说明、主按钮（52dp 胶囊 + 暖色投影）、隐私承诺胶囊错峰入场；被拒后展开次按钮与提示文案；主按钮 / 次按钮加入按压回弹、水波纹与触感；权限闸门与取景页之间改为淡入缩放过渡。
- 全屏预览动效与状态：照片 / 视频预览固定深色背景，顶部信息与底部「已保存到 DCIM/Camera」胶囊错峰入场；照片加载改为居中转圈 + 文案、失败改为空态块、加载完成淡入并轻微缩放；视频准备 / 失败 / 暂停态分别展示加载块、空态块与弹性弹出的继续播放键，切换播放暂停带触感；预览覆盖层开启 / 关闭改为淡入缩放过渡。
- 设置面板卡片化并支持深浅色：面板顶角 28dp、自绘拖动手柄，标题 + 副标题 + 「完成」胶囊，照片画质 / 视频画质 / 辅助功能改为圆角卡片分组，头部与各分组错峰入场；面板改由根部承载，跟随系统深浅色；状态栏 / 导航栏图标对比度随权限页、取景页与系统深浅色自动切换；Snackbar 圆角 14dp。
- 取景页动效升级：固定深色相机黑场；顶部工具与底部控制区错峰入场；闪光灯档位图标 / 标签淡入淡出；录制胶囊红点呼吸闪烁、计时等宽数字；对焦圈弹簧缩放；网格线淡入淡出；变焦档位与模式选择颜色 / 弹点过渡并补充 `selected` 语义；缩略图加载闪光占位、解码后弹入、视频角标更清晰；快门拍照白圆 ↔ 录像红圆 ↔ 录制中方块弹簧形变；切换镜头图标旋转 180°；相机不可用卡片改版并带淡入缩放。
- 重建主题体系：`CameraPalette` 补齐深浅两套调色板（tonal 层次 `surfaceAlt` / `surfaceHigh`、柔和强调底 `accentSoft`、危险底 `dangerSoft`、遮罩 `scrim`、缩略图占位 / 高光、发丝线 `hairline`）并同步映射到 Material 3 `ColorScheme`；`CameraShapes` 调整为 `Pill` / `Tile 12dp` / `InnerCard 18dp` / `Card 22dp` / `Segment 14dp` / `Sheet 顶部 28dp`；字号体系对齐首批 v2 应用；`CameraTheme` 跟随系统深浅色，取景页与全屏预览固定深色相机黑场；新增动效令牌 `CameraMotion`（时长、缓动、弹簧与转场）；冷启动窗口底色统一为相机黑场 `#0B0B0C`。

## [0.0.1] - 2026-12-29

### 变更

- 套件统一发布：版本号统一为 `0.0.1`（`VERSION_NAME=0.0.1`，`VERSION_CODE=1`），与 ZenKit 其余 App 对齐。
- 包名 / `applicationId` 未改动，功能与代码逻辑无变更。

## [1.0.0] - 2026-12-28

### Added

- Android 原生工程骨架：单 `:app` 模块 + 纯 Kotlin `domain/` 包，Kotlin 2.4.21 / AGP 9.4.1 / Gradle 9.8.2，minSdk 26 / targetSdk 36，接入 `zenkit-common` 共享设计系统与 CameraX 1.6.2。
- 纯 Kotlin 领域层与单元测试（36 个）：`CameraMode`（拍摄模式 / 镜头 / 录像状态 / 闪光灯档位）、`CameraQuality`（照片 / 视频画质）、`CameraSettings` + `SettingsCodec`（容错编解码）、`ShutterPolicy`（快门、辅助键与控件可用性规则）、`RecordingTimer`（只累计有效录制时段的计时状态机与时长格式化）、`ZoomPolicy`（倍率夹取、捏合换算、快捷档位与标签）、`PhotoNaming`（`IMG_` / `VID_` 命名与 `DCIM/Camera` 落盘约定）、`WatermarkFormatter`（水印文案）、`PermissionPolicy`（按系统版本申请与判定权限，麦克风不阻塞录像）、`LastCapture` + `LastCaptureCodec`、`CameraPreferences` 接口。
- 数据层：`CameraStore`（SharedPreferences 持久化设置与最近拍摄）、`MediaOutputStore`（Android 10+ 走 MediaStore `RELATIVE_PATH` + `IS_PENDING`，Android 9 及以下写公共 `DCIM/Camera` 并写 `DATA` 列；视频输出选项）、`PhotoSaver`（旋转校正、可选水印、按画质重编码 JPEG、写入相册）、`WatermarkPainter`（左下角橙色竖条 + 「ZenKit 相机」+ 中文日期时间星期）、`MediaPreviewLoader`（采样解码缩略图 / 预览图、视频首帧）、`AppContainer`。
- 相机引擎：`CameraController` 抽象 + `CameraXController` 实现：绑定预览 / 拍照 / 录像用例；拍照（低延迟模式、内存 JPEG、主线程回调 + 单线程 IO 后处理）、录像开始 / 暂停 / 继续 / 停止与结束后保存、错误码中文提示；设置变化按需重绑（录像或拍照处理中延迟重绑）；闪光灯三档与录像常亮补光；缩放、点击对焦（`FocusMeteringAction`）；镜头切换与回退；相机不可用时中文错误信息与重试。
- 界面状态与 ViewModel：`CameraUiState`（单一界面状态与派生属性）+ `CameraViewModel`（操作翻译、回调归并、录像计时驱动、设置持久化、一次性 Snackbar 提示）；`CameraViewModelTest` 20 个单测（假引擎 + 内存偏好 + 单调时钟）。
- 取景界面 `CameraScreen`：全屏预览、三等分网格线、对焦圈、变焦档位胶囊与倍率标签、拍照 / 视频模式切换、快门（拍照转圈 / 录像红圆点 / 录制与暂停圆角方块）、暂停 / 继续辅助键、缩略图入口、前后摄切换、顶部录制计时胶囊、设置入口、相机不可用错误卡片与重试。
- 设置面板 `SettingsSheet`：照片画质（标准 90% / 高清 98%）、视频画质（720P / 1080P / 4K，注明自动回退）、水印开关（仅照片）、网格线开关，底部说明保存位置。
- 最近拍摄预览 `PhotoPreviewScreen`：照片采样解码全屏显示；视频使用系统 `VideoView` 循环播放、点击暂停 / 继续；顶部文件名与拍摄时间（视频带时长），底部保存位置提示；返回键关闭。
- 权限与根界面 `CameraApp` / `PermissionScreen`：权限引导页、被拒后前往系统设置、返回前台自动复查、Snackbar 提示；`MainActivity` 锁定竖屏并开启 edge-to-edge。
- 主题与组件：`CameraTheme`（`CameraPalette` / `CameraShapes` / `CameraTypography`，包裹 `ZenKitTheme` 深色）、自绘 `CameraIcons`、通用按钮 / 分段选择 / 开关行组件。
- 单元测试共 56 个（8 个 domain 测试类 36 个 + `CameraViewModelTest` 20 个），全部通过。
- 中文文档：`README.md`、`CHANGELOG.md`、`TODO.md`。

### Changed

- 变焦倍率标签取整判断：`ZoomPolicy.formatLabel` 按四舍五入后的整数判断是否 ≥10 倍，避免 9.96x 显示为「10.0x」（现显示「10x」）。
- 应用图标由占位矢量图标替换为 ZenKit v2 统一相机图标（key=`camera`）：`zenkit-app-icons-v2/png/camera-foreground.png` / `camera-background.png` 重命名放入 `mipmap-xxxhdpi/` 作为 Adaptive Icon 前景 / 背景层，`mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_round.xml` 改为引用 `@mipmap/ic_launcher_foreground` / `@mipmap/ic_launcher_background`，并由 `camera.png` 缩放生成 mdpi–xxxhdpi 的 `ic_launcher.png` / `ic_launcher_round.png` 传统图标兜底；删除占位用的 `drawable/ic_launcher_foreground.xml` / `ic_launcher_background.xml`。
