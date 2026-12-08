# 公寓记账 (`com.aptledger.app`)

面向个人房东、二房东与小型公寓经营者的**纯离线原生 Android 记账与房源管理 App**。全部数据保存在手机本地 SQLite 数据库，**不申请任何网络权限**，开箱即用。

- **版本**：`v1.0.0` (`versionCode = 1`)
- **支持系统**：Android 8.0+ (`minSdk = 26`, `targetSdk = 35`)
- **技术栈**：Kotlin `2.0.21` · Jetpack Compose (Material 3) · Room SQLite · Gradle `8.11.1` / AGP `8.7.3`

---

## 直接安装使用

已构建好的可安装 APK 位于：

- [`dist/公寓记账-v1.0.0-debug.apk`](dist/公寓记账-v1.0.0-debug.apk)（与 [`app/build/outputs/apk/debug/app-debug.apk`](app/build/outputs/apk/debug/app-debug.apk) 一致，约 17 MB）

将该 APK 文件传到安卓手机（微信/数据线等），点击允许“安装未知来源应用”即可直接安装使用。

---

## 核心功能

1. **经营看板**
   - 本月应收、已收、未收/欠租、本月支出、本月净利润、当前空置率一目了然。
   - 自动提醒：临近交租日、逾期未交租标红高亮、租约即将到期。
2. **房源与租约管理**
   - 支持**楼栋/小区 → 房间**两级管理，区分已租、空置、待收租、即将到期状态。
   - 支持配置标准月租、默认押金、水电单价及网费/垃圾费/物业费/公摊费等固定杂费。
   - 完整覆盖**办理入住**（租客信息、付款周期、收租日、初始水电底数）与**退房结算**（退房水电底数、未结账单、扣费项、应退押金结算单）。
3. **批量抄表、月度账单与微信分享**
   - 批量录入本期水/电表读数，自动计算用量与水电费，一键生成月度账单（房租 + 水电 + 固定杂费）。
   - 支持将账单生成**中文文本**或 **1080px 高清长图**，直接分享到微信或复制发送。
   - 支持全额/部分收款销账，并记录收款渠道（微信、支付宝、银行卡、现金等）。
4. **日常支出与收支报表**
   - 记录维修费、保洁费、家具家电采购、大房东租金成本、公摊水电、中介费等支出，可关联到具体房间或楼栋。
   - 提供**按月 / 按年**收支汇总与净利润统计报表。
5. **离线存储、导出与备份**
   - 纯本地 Room SQLite 离线存储，**零 `INTERNET` 权限**，不上传任何数据。
   - 支持一键导出 **Excel (`.xlsx`)** 与 **CSV (`.csv`, UTF-8 BOM + 防公式注入)**。
   - 支持本地备份与恢复（带 **SHA-256 完整性校验**，恢复在单事务内原子执行）。

---

## 目录结构

```text
geminiDemos/
├── README.md                        # 项目说明（本文件）
├── dist/
│   └── 公寓记账-v1.0.0-debug.apk     # 可直接安装的安卓 APK
├── docs/
│   ├── SPEC.md                      # 完整技术规格书（需求、架构、数据表设计）
│   ├── GATE_RESULT.md               # 最终测试与验收报告
│   └── HANDOFF.md                   # 开发过程与交接记录
├── app/
│   ├── build.gradle.kts             # 应用构建配置
│   ├── schemas/                     # Room 数据库导出 Schema (v1)
│   └── src/
│       ├── main/java/com/aptledger/app/
│       │   ├── data/                # Room DB、7 张核心表 Entity/DAO、Repository
│       │   ├── domain/              # 领域模型、工具类与 5 大计算引擎
│       │   ├── export/              # 纯 Kotlin CSV / XLSX 导出
│       │   ├── backup/              # SHA-256 校验本地备份与恢复
│       │   ├── share/               # 微信文本与 1080px 长图账单生成/分享
│       │   ├── di/                  # 手动依赖注入容器 (AppContainer)
│       │   └── ui/                  # Jetpack Compose 界面（看板/房源/账单/收支/设置）
│       ├── test/                    # JVM 单元测试（16 个套件，74 个用例）
│       └── androidTest/             # Android 端到端 UI 与真机导出/备份仪器测试
├── gradle/                          # Gradle Wrapper 与版本目录 (libs.versions.toml)
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties                # 已固定使用 JDK 17
```

---

## 开发与构建指南

### 环境要求
- **JDK 17**（注意：AGP `8.7.3` + Gradle `8.11.1` 不兼容 JDK 25；本机已在 `gradle.properties` 中配置 `org.gradle.java.home` 指向 Amazon Corretto JDK 17）。
- **Android SDK 35**（`platforms/android-35`、`build-tools/35.0.0`、`platform-tools`），路径配置在 `local.properties`（已忽略提交）。

### 常用命令

```bash
# 运行全部 JVM 单元测试（74/74）
./gradlew testDebugUnitTest

# 运行 Android Lint 静态检查（0 错误）
./gradlew lintDebug

# 构建可安装 Debug APK（产物位于 app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug

# 启动模拟器或连接真机后，运行端到端仪器测试（4/4）
./gradlew connectedDebugAndroidTest
```

> 本地依赖已缓存时，以上命令均可追加 `--offline` 离线运行。

---

## 验证状态与已知说明

完整验收记录见 [`docs/GATE_RESULT.md`](docs/GATE_RESULT.md)：

- **单元测试**：16 个套件，74/74 全部通过（覆盖算费、账单、退房结算、看板、报表、备份恢复、安全边界探针及代码审查 BUG-01~11 回归测试）。
- **静态检查**：`lintDebug` 0 错误；已安装应用确认无 `INTERNET` 权限。
- **模拟器端到端测试**：Android 15 (API 35) 模拟器 4/4 通过，冷启动正常（无 Crash/ANR），重启数据持久保留。
- **待真机人工体验项**：当前未在装有微信的真机上实测微信分享跳转与 WPS/Excel 打开导出的 `.xlsx` 文件；当前提供的是 Debug 签名包，如需上架或正式分发请自行配置本地 keystore 构建 Release 签名包。
