# 工程化基线（Camera）

更新于 2027-01-01。记录本仓 CI、测试、覆盖率与静态检查的现状，作为后续趋势对比的基线。

构建环境：Gradle `9.8.2`、AGP `9.4.1`、Kotlin `2.4.21`、JVM `17`。

## CI（CNB）

`.cnb.yml` 在 `main.push` 下包含 `build-and-test` 与 `sync-to-github`，在 `main.pull_request` 下包含 `pull-request-check`：

- `main.push`：`build-and-test` 运行单测、构建 debug APK、ktlint 检查、Kover XML 报告与覆盖率门槛验证；全部通过后由 `sync-to-github` 同步到 GitHub 同名仓库。
- `main.pull_request`：PR 创建、重新打开或源分支推送时触发 `pull-request-check`，运行同样的单测、构建、ktlint 与覆盖率检查；不引用密钥仓库、不同步 GitHub。
- 构建环境：`ci/android.Dockerfile`（`eclipse-temurin:17-jdk-jammy` + Android cmdline-tools + `platforms;android-36`、`build-tools;36.0.0`、`platform-tools`），由 CNB 的 `docker.build` 构建并缓存。
- 公共库：通过 JitPack 坐标 `com.github.h1s97x:common:v0.1.0` 解析（`settings.gradle.kts` 中 JitPack 仓库置于首位且仅匹配该 group，腾讯镜像排除该 group；首次解析需要联网），流水线不克隆 `zenkit-common`。本地如需源码联调，仍可通过 `-PzenkitCommonPath=<zenkit-common 目录>` 走 composite build。
- 命令（`build-and-test` 与 `pull-request-check` 相同）：

  ```bash
  chmod +x ./gradlew
  ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck \
    :app:koverXmlReportDebug :app:koverVerifyDebug \
    --no-daemon --console=plain
  ```

- Gradle 缓存：声明 `gradle:/root/.gradle:copy-on-write` 数据卷。

## 本地基线（2027-01-01，0.0.5）

- `:app:testDebugUnitTest`：29 个测试类、253 项单元测试全部通过（0 失败 / 0 错误 / 0 跳过）。
- `:app:assembleDebug`：构建成功，产物 `app/build/outputs/apk/debug/app-debug.apk`（15,510,728 字节，versionCode `5` / versionName `0.0.5`，未申请 `INTERNET` 权限）。
- `:app:ktlintCheck`：主源码、单测源码与 Kotlin 脚本均通过，0 项告警。
- `:app:koverXmlReportDebug` 与 `:app:koverVerifyDebug`：通过，debug 变体行覆盖率不低于 15% 的门槛校验通过。
- 本地命令：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck :app:koverXmlReportDebug :app:koverVerifyDebug`（使用本地 `zenkit-common` 时追加 `-PzenkitCommonPath=<zenkit-common 路径>`；未运行 `gradlew --stop`）。

## 覆盖率（Kover）

- 已接入 Kover Gradle 插件 `0.9.11`（`org.jetbrains.kotlinx.kover`，Apache-2.0）：版本写在 `gradle/libs.versions.toml`，根 `build.gradle.kts` 声明 `apply false`，`app/build.gradle.kts` 应用插件；未新增运行时依赖。
- 最低门槛：`app/build.gradle.kts` 中为 `debug` 变体配置 Kover `verify` 规则 `minBound(15)`（默认 `CoverageUnit.LINE`、`AggregationType.COVERED_PERCENTAGE`），即 `:app` debug 变体行覆盖率不得低于 15%；低于门槛时 `:app:koverVerifyDebug` 失败并阻断流水线。已本地验证：临时将门槛调至 99 时任务报 `Rule violated: lines covered percentage is 19.544900, but expected minimum is 99` 并失败，恢复 15 后通过；该任务已纳入 CNB 的 `main.push` 与 `main.pull_request` 流水线。
- 生成报告：

  ```bash
  ./gradlew :app:koverHtmlReportDebug :app:koverXmlReportDebug
  ```

  报告位置：`app/build/reports/kover/htmlDebug/index.html`、`app/build/reports/kover/reportDebug.xml`（JaCoCo 兼容格式）。报告与验证任务会自动触发该构建变体的单元测试。
- 基线（2027-01-01，0.0.5，`:app` debug 变体，253 项 JVM 单元测试）：

  | 指标 | 已覆盖 / 总数 | 覆盖率 |
  | --- | --- | --- |
  | 行（LINE） | 919 / 4702 | 19.54% |
  | 指令（INSTRUCTION） | 7461 / 43397 | 17.19% |
  | 分支（BRANCH） | 636 / 2239 | 28.41% |
  | 方法（METHOD） | 247 / 679 | 36.38% |
  | 类（CLASS） | 50 / 126 | 39.68% |

- 说明：当前只统计本地 JVM 单元测试（不含 `androidTest` / 真机插桩测试），统计范围包含 Compose UI 与生成的 `BuildConfig` 等。门槛 15% 按当前行覆盖率 19.54% 留约 4.5 个百分点余量设置，用于防止覆盖率回退；剩余未覆盖行大多位于 Compose 界面、依赖 `Context` / `ContentResolver` / `MediaStore` 的存储与输出代码、`CameraXController` 等绑定 CameraX 生命周期的代码，纯 JVM 单测无法触达，如需继续提升需引入 Robolectric 或仪器化测试。
- 历史基线：2026-12-30（165 项单测）行覆盖率 16.34%（559 / 3421）；之后陆续补齐预览、拍照策略与音量键 / 逐帧等纯逻辑单测，2027-01-01（253 项单测）升至 19.54%（919 / 4702）。

## 静态检查（ktlint）

- 已接入 ktlint Gradle 插件 `15.0.1`（`org.jlleitschuh.gradle.ktlint`，使用插件默认 ktlint `1.5.0`）：版本写在 `gradle/libs.versions.toml`，根 `build.gradle.kts` 声明 `apply false`，`app/build.gradle.kts` 应用插件；未额外接入 detekt。
- 配置（根 `.editorconfig`）：采用 `ktlint_code_style = intellij_idea` 对齐现有写法；`ktlint_function_naming_ignore_when_annotated_with = Composable` 允许 Compose 组件首字母大写；关闭 6 条换行类规则（`argument-list-wrapping`、`class-signature`、`comment-wrapping`、`condition-wrapping`、`function-signature`、`multiline-if-else`），其余规则全部启用。
- 为通过检查只做了不改变语义的格式化修正：10 个 main 源码文件：import 排序与移除未使用 import，`takePicture` 回调参数换行并补尾逗号，枚举末尾分号格式，字段声明前补空行。
- 当前基线：`./gradlew :app:ktlintCheck` **0 项告警**（含 `ktlintKotlinScriptCheck` 对 `app/build.gradle.kts` 的检查）；已纳入 CNB 的 `build-and-test` 与 `pull-request-check` 流水线。
- 后续可逐步开启上述关闭的规则并在 CI 中收紧，不建议使用 `ignoreFailures` 掩盖新告警。
