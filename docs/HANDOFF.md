# 公寓记账 Android App（`com.aptledger.app`）工作交接文档（HANDOFF）

> **交接时间**：2026-12-08 14:50 (UTC+8)  
> **项目根目录**：`/Users/mikan/Desktop/geminiDemos`（注意：保留目录下原有的空目录 `neProject/` 勿删）  
> ⚠️ **最新状态（2026-12-08 15:32 更新，以此为准）**：团队因额度耗尽（429）中断，所有后台 Agent 已手动停止。Android 模拟器 `aptledger_api35`（`emulator-5554`，android-35 aosp_atd arm64-v8a）**已创建并成功开机过**；`./gradlew connectedDebugAndroidTest` 已在模拟器上开始运行，但**还没有确认的结果**，`GATE_RESULT.md` 也**尚未生成**。中断前测试 Agent 正在修改 `app/src/androidTest/java/com/aptledger/app/AptLedgerE2EComposeTest.kt`（最后修改时间约 15:00），**该文件可能改到一半，接手后先检查它能否编译**。（15:37 用户已执行 `adb emu kill` 关闭模拟器，详见第 7 节。）

> ✅ **最新状态（2026-12-08 15:53，以此为准，会覆盖下面更早的状态说明）**：**全部验收通过，项目已完成。** 单测 61/61、lint 0 错误、模拟器 E2E 4/4、冷启动无 Crash/ANR、无 INTERNET 权限。详见 [GATE_RESULT.md](GATE_RESULT.md) 和第 8 节。

> （以下为历史状态）**当时总体进度**：**约 95% 完成** — 全部功能代码、单元测试、静态检查、代码安全审查与可安装 Debug APK 均已完成并通过，**仅剩最后一步 Android 模拟器/真机端到端实测验收（Milestone 5）**。

---

## 1. 项目概览与交付物现状

- **应用名称**：公寓记账（`com.aptledger.app`）
- **技术栈**：原生 Android — Kotlin `2.0.21` + Jetpack Compose（Material 3, BOM `2024.10.01`）+ Room SQLite `2.6.1`（KSP `2.0.21-1.0.27`）+ Gradle `8.11.1` / AGP `8.7.3`
- **系统支持**：`minSdk = 26`（Android 8.0+），`targetSdk = 35`，`compileSdk = 35`
- **隐私与安全**：纯本地离线 SQLite（`apt_ledger.db`），**零 `INTERNET` 权限**，`android:allowBackup="false"`，全参数化 Room 查询，CSV 防公式注入，备份/恢复采用 SHA-256 完整性校验 + 单事务原子还原。
- **已产出的可安装 APK**：
  - 主安装包：`/Users/mikan/Desktop/geminiDemos/app/build/outputs/apk/debug/app-debug.apk`（约 17 MB，可直接传到安卓手机安装使用）
  - 仪器测试包：`/Users/mikan/Desktop/geminiDemos/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`（约 981 KB）

---

## 2. 本机环境与构建避坑指南（接手必看）

1. **JDK 版本（关键）**：
   - 本机系统默认 `java` 为 Oracle JDK 25，**AGP 8.7.3 + Gradle 8.11.1 不兼容 JDK 25**。
   - 已安装 **Amazon Corretto JDK 17**，并已在项目 `gradle.properties` 中配置 `org.gradle.java.home` 指向 JDK 17；运行 `./gradlew` 时请勿覆盖为 JDK 25。
2. **Android SDK & 工具链（已安装就绪）**：
   - CLI 工具：`~/.local/bin/android`（Android CLI 插件）
   - SDK 路径：`/Users/mikan/Library/Android/sdk`（已写入 `local.properties`）
   - 已安装组件：`platforms/android-35`、`build-tools/35.0.0`、`platform-tools`（`adb`/`sqlite3`）、`emulator` 及 `system-images/android-35/aosp_atd/arm64-v8a`（Apple Silicon 适配镜像）。
3. **Maven 镜像**：
   - `settings.gradle.kts` 与 `app/build.gradle.kts` 已配置可用依赖仓库镜像，直接 `./gradlew` 即可离线/在线稳定构建。
4. **纯 Kotlin 导出（无重型依赖）**：
   - `.xlsx` 导出使用纯 Kotlin OOXML + `ZipOutputStream` 实现，未引入 Apache POI，避免方法数膨胀与 XML 解析冲突。

---

## 3. 代码架构与核心模块索引

代码位于 `/Users/mikan/Desktop/geminiDemos/app/src/main/java/com/aptledger/app/`：

```text
com.aptledger.app/
├── AptLedgerApp.kt                 # Application 入口，持有 AppContainer
├── MainActivity.kt                 # 单 Activity Compose 宿主
├── di/
│   └── AppContainer.kt             # 手动依赖注入容器（DB / DAO / Service / Repo / IO）
├── data/
│   ├── db/
│   │   ├── AppDatabase.kt          # RoomDatabase (v1, exportSchema = true, schemas/1.json 已生成)
│   │   ├── Converters.kt           # 枚举类型转换器
│   │   ├── entity/                 # 7 张核心表 Entity（buildings, rooms, leases, meter_readings, bills, transactions 等）
│   │   └── dao/                    # 7 个 DAO（全部参数化 @Query）
│   └── repository/
│       └── ApartmentRepository.kt  # 事务编排与响应式 Flow 查询
├── domain/
│   ├── model/                      # 领域模型、枚举、DTO、ValidationResult
│   ├── util/                       # MoneyUtils, DateUtils, InputValidator, ClockProvider
│   └── service/                    # 5 大纯逻辑计算引擎：
│       ├── RoomStatusResolver.kt   # 房间状态（已租/空置/待收租/即将到期）与临期/逾期判定
│       ├── DashboardCalculator.kt  # 首页经营看板 KPI（应收/已收/欠租/支出/净利润/空置率）
│       ├── MeterBillingEngine.kt   # 批量抄表算费与月度账单汇总（房租+水电+固定杂费）
│       ├── CheckoutSettlementEngine.kt # 退房结算（退房底数、扣费项、应退押金/补缴）
│       └── ReportAggregator.kt     # 按月/按年收支汇总与净利润报表
├── export/
│   ├── CsvExporter.kt              # UTF-8 BOM CSV + 防公式注入转义
│   ├── XlsxExporter.kt             # 纯 Kotlin OOXML (.xlsx) 生成器
│   └── ExportCoordinator.kt        # SAF URI / 缓存文件导出协调
├── backup/
│   ├── BackupModels.kt             # 版本化 @Serializable 备份结构
│   ├── ChecksumUtils.kt            # SHA-256 摘要校验
│   └── BackupManager.kt            # 备份导出与先验校验+单事务原子恢复
├── share/
│   ├── BillTextFormatter.kt        # 中文账单文本格式化
│   ├── BillImageGenerator.kt       # Canvas/Bitmap 1080px 高清长图账单渲染
│   └── ShareHelper.kt              # FileProvider + Intent.ACTION_SEND（微信优先/系统分享兜底）
└── ui/
    ├── theme/                      # Material 3 主题与中文排版（Theme.kt, Type.kt）
    ├── navigation/                 # AptLedgerAppShell 底部导航与路由
    ├── components/                 # CommonComponents.kt（金额输入、状态徽章、弹窗等）
    ├── dashboard/                  # DashboardScreen + DashboardViewModel
    ├── properties/                 # PropertyListScreen, RoomDetailScreen, PropertyDialogs
    ├── billing/                    # BillingScreen（账单与批量抄表）, BillingViewModel, 收款/分享弹窗
    ├── expenses/                   # ExpensesAndReportsScreen（日常支出 + 月/年利润报表）
    └── settings/                   # SettingsBackupScreen（导出 CSV/XLSX、备份、恢复、隐私说明）
```

### 配套测试代码
- **JVM 单元测试**（`app/src/test/java/com/aptledger/app/`，共 15 个套件）：
  - 核心引擎与仓库测试：`ApartmentRepositoryTest.kt`、`MeterBillingEngineTest.kt`、`RoomStatusResolverTest.kt`、`CheckoutSettlementEngineTest.kt`、`ReportAggregatorTest.kt` 等
  - I/O 测试（`test/.../io/`）：`BackupManagerTest.kt`、`BillShareTest.kt`、`FileProviderTestHelper.kt`、CSV/XLSX 导出测试
  - 安全与边界对抗测试（`test/.../challenge/`）：`AdversarialRegressionTest.kt`
- **Android 仪器 / 端到端测试**（`app/src/androidTest/java/com/aptledger/app/`）：
  - `AptLedgerE2EComposeTest.kt`：完整业务链路 UI 端到端测试
  - `DeviceExportBackupInstrumentedTest.kt`：真机/模拟器侧导出、备份与恢复持久化测试

---

## 4. 已完成阶段与验收记录

| 阶段 | 内容 | 状态 | 说明 |
| :--- | :--- | :--- | :--- |
| **规格设计** | 架构与需求细化 `SPEC.md`（527 行） | **已完成并评审通过** | 详设位于文末参考路径 |
| **Milestone 1** | Gradle/SDK 配置、Room DB、Entities/DAOs、领域工具类 | **已完成** | KSP 已导出 `app/schemas/.../1.json` |
| **Milestone 2** | 5 大业务计算引擎 + Repository + 单元测试 | **已完成** | 全套业务与 Robolectric Room 集成测试落地 |
| **Milestone 3** | CSV/XLSX 导出、SHA-256 备份恢复、微信文本/1080px 长图分享、DI | **已完成** | 含 `file_paths.xml`（`shared_bills/`、`exports/`、`backups/`） |
| **Milestone 4** | 全套 Jetpack Compose UI 与 ViewModel | **已完成** | 首页看板、房源/房间、抄表出账、收支报表、设置备份 |
| **Gate 2 审计** | 双路代码审查（后端/I/O/Manifest + UI）+ 安全/边界挑战 | **全部 PASS** | 已修复 `backups/` FileProvider 路径、SAF `try/catch`、弹窗防重保护、响应式 UI 刷新等 7 项问题；安全探针 6/6 通过，无硬编码密钥/无未授权联网 |
| **静态检查 & 单测** | `./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest` | **全部 PASS** | 单元测试 **61 / 61 通过**；`lintDebug` **0 错误**；APK 构建成功 |
| **Milestone 5** | Android 模拟器 AVD 实机级安装与 E2E 验收 | **待完成（进行中）** | 模拟器与系统镜像已下载完成，正处于 AVD 创建与 `connectedDebugAndroidTest` 执行前夕 |

---

## 5. 后续 Agent 接手执行清单（Next Steps）

后续接手（无论是 Antigravity、Kimi Code 还是 DeepSeek Harness）请按以下顺序直接推进：

### 第 1 步：快速复核当前构建与单测（约 30 秒）
```bash
cd /Users/mikan/Desktop/geminiDemos
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```
确认 `61/61` 单元测试与 `lintDebug` 仍为全绿。

### 第 2 步：启动模拟器（或连接安卓真机）并跑端到端仪器测试
0. 先检查 `AptLedgerE2EComposeTest.kt` 是否完整、能否编译（`./gradlew assembleDebugAndroidTest`），因为中断时它正在被修改。AVD `aptledger_api35` 已经创建，不用重新创建。
1. 检查是否已有在线设备或已创建的 AVD：
   ```bash
   adb devices
   ~/.local/bin/android avd list
   ```
2. 若无运行中模拟器，创建并启动 Android 35 arm64 AVD（镜像已下载至 SDK），待 `adb shell getprop sys.boot_completed` 返回 `1` 后运行：
   ```bash
   cd /Users/mikan/Desktop/geminiDemos
   ./gradlew connectedDebugAndroidTest
   ```
3. 验证两个核心仪器测试套件全部通过：
   - `AptLedgerE2EComposeTest`（建楼栋/房间 -> 入住 -> 批量抄表出账 -> 触发微信文本/长图分享 -> 收款销账 -> 支出与月/年报表 -> 退房结算 -> 重启数据持久化）
   - `DeviceExportBackupInstrumentedTest`（CSV/XLSX 文件字段完整性 + 备份/清空/恢复原子还原）

### 第 3 步：冷启动与人工/ADB 冒烟检查
```bash
adb install -r /Users/mikan/Desktop/geminiDemos/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.aptledger.app/.MainActivity
adb logcat -d | grep -E "FATAL EXCEPTION|ANR in com.aptledger.app" || echo "No Crash/ANR"
```
确保安装、冷启动与 5 个底部导航页切换无 Crash/ANR。

### 第 4 步：（可选）后期 Bug 排查 / Release 正式签名包
- 如果发现模拟器 E2E 中的任何 UI 或测试偶发问题，修复后重跑全量 `testDebugUnitTest` + `connectedDebugAndroidTest` + `lintDebug`。
- 若用户需要正式签名的 Release APK，生成本地 keystore 并配置 `signingConfigs.release` 后执行 `./gradlew assembleRelease`（注意：不要把未签名的 `app-release-unsigned.apk` 交付给用户，当前 `app-debug.apk` 已可直接安装到手机）。

---

## 6. 参考文档路径

- 完整技术规格书（527 行）：`/Users/mikan/.gemini/antigravity/scratch/teamwork/3231ea7b-35da-4759-a23a-b20e8f01ef98/.agents/teamwork/orchestrator_2/SPEC.md`
- 用户确认的原始需求与验收标准：`/Users/mikan/.gemini/antigravity/scratch/teamwork/3231ea7b-35da-4759-a23a-b20e8f01ef98/.agents/teamwork/ORIGINAL_REQUEST.md`
- 团队成员与审计记录：`/Users/mikan/.gemini/antigravity/scratch/teamwork/3231ea7b-35da-4759-a23a-b20e8f01ef98/.agents/teamwork/orchestrator_2/PEERS.md`

---

## 7. 续写：中断后的会话记录（2026-12-08 15:40 更新）

### 7.1 时间线
| 时间 (UTC+8) | 事件 |
| :--- | :--- |
| 14:51 | 首版 HANDOFF.md 写完（第 1–6 节） |
| 14:51 | 模拟器 `aptledger_api35` 创建并开机为 `emulator-5554`；M5 测试 Agent 开始跑 `./gradlew connectedDebugAndroidTest` |
| 14:55 / 15:00 | 测试 Agent 两次修改 `AptLedgerE2EComposeTest.kt`（说明 E2E 测试第一次跑时**可能有用例失败**，正在修，原因不明） |
| 15:10 | Teamwork 协调器报 `RESOURCE_EXHAUSTED (429)` 额度耗尽，停止运行 |
| 15:32 | 用户要求停止，所有后台 Agent 已 `kill_all`（团队已全部结束，**不能恢复**，只能新开） |
| 15:37 | 用户执行 `adb emu kill` 关闭模拟器（返回 `OK: killing emulator, bye bye`）。刚执行完时 `adb devices` 仍显示 `emulator-5554 device`，这是关机延迟；接手时请再确认一次 |

### 7.2 本机环境补充说明（实际踩到的坑）
- **`adb` 不在用户的 PATH 里**，终端直接敲 `adb` 会报 `command not found`。请用完整路径：
  ```bash
  ~/Library/Android/sdk/platform-tools/adb devices
  ```
  或者先加 PATH：`export PATH="$HOME/Library/Android/sdk/platform-tools:$HOME/Library/Android/sdk/emulator:$PATH"`
- **JDK 17 配置已确认**：`gradle.properties` 中已有
  `org.gradle.java.home=/Users/mikan/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home`（15:39 读文件确认）。
- **Antigravity 沙箱限制**：Antigravity 在默认沙箱中无法 `ls` `/Users/mikan/Desktop/geminiDemos`（报 `Operation not permitted`），但读写单个文件可以。需要在该目录执行 `./gradlew` / `adb` 时，可能要用 `BypassSandbox: true`，或者让用户在自己的终端里运行。
- **残留模拟器排查**：若 `adb devices` 一直显示设备，执行 `pkill -f qemu-system`，再执行 `~/Library/Android/sdk/platform-tools/adb kill-server`。

### 7.3 哪些已核实、哪些没核实
| 内容 | 状态 | 依据 |
| :--- | :--- | :--- |
| 单元测试 61/61 通过、lint 0 错误、APK 构建成功 | 团队报告，交接人未亲自复跑 | Teamwork 06:02Z 进度报告 + `PEERS.md` |
| Gate 2 审查与安全探针 PASS | 团队报告 | `PEERS.md` |
| `gradle.properties` 指向 JDK 17 | **已亲自确认** | 读文件 |
| 模拟器 E2E（`connectedDebugAndroidTest`）结果 | **未知**，没跑完 | — |
| `AptLedgerE2EComposeTest.kt` 是否完整、能否编译 | **未知**，中断时正在修改 | — |
| `GATE_RESULT.md` | **不存在** | — |
| `app-debug.apk` 是否包含 14:51 之后的改动 | 应该包含：之后只改了 androidTest 代码，主 APK 不受影响。但 Gate 2 修复之后有没有重新打包，未确认，建议重新 `assembleDebug` | — |

### 7.4 接手第一步（建议按顺序执行）
```bash
cd /Users/mikan/Desktop/geminiDemos
# 1) 看 E2E 测试文件是否完整（重点看文件末尾括号是否闭合、有没有 TODO）
tail -50 app/src/androidTest/java/com/aptledger/app/AptLedgerE2EComposeTest.kt
# 2) 全量编译 + 单测 + lint（同时验证 androidTest 能编译）
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
# 3) 启动已建好的 AVD（不用重建）
~/Library/Android/sdk/emulator/emulator -avd aptledger_api35 -no-snapshot &
~/Library/Android/sdk/platform-tools/adb wait-for-device
~/Library/Android/sdk/platform-tools/adb shell getprop sys.boot_completed   # 返回 1 再继续
# 4) 跑 E2E
./gradlew connectedDebugAndroidTest
# 测试报告：app/build/reports/androidTests/connected/index.html
```
5. E2E 若失败：先读 HTML 报告定位用例。判断是**测试代码写错**（选择器/等待时序）还是**App 真有 Bug**，App 的 Bug 修在 `app/src/main/**`，并重跑第 2、4 步。
6. 全部通过后，按 `ORIGINAL_REQUEST.md` 的验收标准逐条核对，写 `GATE_RESULT.md`（列出每条标准 + 证据/命令输出），然后更新本文档顶部状态。

### 7.5 可选的后续增强（用户未要求，仅供参考）
- 正式签名的 Release APK（需本地生成 keystore，**不要提交到仓库**）
- 在真机上人工走查一遍：微信长图分享实际效果、导出文件能否用 WPS/Excel 打开

---

## 8. 收尾：Milestone 5 完成（2026-12-08 15:53 更新）

- 15:10 那次 E2E 失败的原因已查明：`AptLedgerE2EComposeTest.kt` 在 `scenario.recreate()` 之后直接等待 `screen_dashboard`，但 App 会恢复到上一次的标签页（房源）。已修复为重建后先点击 `nav_tab_dashboard`。**App 源码没有改动。**
- 亲自复跑的结果：`testDebugUnitTest` 61/61、`lintDebug` 0 错误、`connectedDebugAndroidTest` 4/4、`adb install` + 冷启动 629ms、无 Crash/ANR、无 INTERNET 权限。
- 已生成验收报告 `GATE_RESULT.md`（逐条对应验收标准，并列出剩余风险）。
- 运行 `./gradlew`/`adb` 需要在沙箱外执行（Antigravity 要用 `BypassSandbox: true`）；加 `--offline` 即可构建，依赖已缓存。
- 模拟器无窗口启动命令：`~/Library/Android/sdk/emulator/emulator -avd aptledger_api35 -no-snapshot -no-window -no-audio -no-boot-anim`（截图会是黑屏，用 `adb shell uiautomator dump` 查看界面内容）。

**后续可选工作**（用户尚未要求）：真机安装并实际分享到微信；用 Excel/WPS 打开导出的 `.xlsx`；制作 Release 签名包（keystore 不要提交）；处理 lint 警告（主要是依赖版本升级提示）。
