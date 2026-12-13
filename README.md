# 公寓记账 (`com.aptledger.app`)

面向个人房东、二房东与小型公寓经营者的**纯离线原生 Android 记账与房源管理 App**。全部数据保存在手机本地 SQLite 数据库，**不申请任何网络权限**，免注册、无月费，开箱即用。

- **版本**：`v1.0.1` (`versionCode = 2`)
- **支持系统**：Android 8.0+ (`minSdk = 26`, `targetSdk = 35`)
- **技术栈**：Kotlin `2.0.21` · Jetpack Compose (Material 3) · Room SQLite (v2, 支持 v1→v2 平滑迁移) · Gradle `8.11.1` / AGP `8.7.3`

---

## 获取与安装

- **方式一（推荐）**：前往本仓库 **GitHub Releases** 页面下载最新 `.apk` 安装包，传到安卓手机点击即可安装（`v1.0.1` 支持直接覆盖 `v1.0.0` 平滑升级，数据自动迁移不丢失）。
- **方式二（自行构建）**：克隆仓库后执行 `./gradlew assembleDebug`，在 `app/build/outputs/apk/debug/app-debug.apk` 获取安装包。

---

## 核心功能

1. **经营看板**
   - 本月应收、已收、未收/欠租、本月支出、本月净利润、当前空置率一目了然。
   - 自动提醒：临近交租日、逾期未交租标红高亮、租约即将到期。
2. **房源与租约管理**
   - 支持**楼栋/小区 → 房间**两级管理，区分已租、空置、待收租、即将到期状态，支持**房间归档停用与恢复**（归档后隐藏并剔除空置率统计，完整保留历史报表）。
   - 支持配置标准月租、默认押金、水电单价及网费/垃圾费/物业费/公摊费等固定杂费。
   - 完整覆盖**办理入住**（租客信息、18 位身份证号校验与脱敏查看、付款周期、收租日、初始水电底数）、**入住后随时补录/修改租客信息**、**退房结算**（退房水电底数、未结账单、扣费项、应退押金结算单），以及**历史退房记录/空置房间的强确认彻底删除**。
3. **批量抄表、月度账单与微信分享**
   - 批量录入本期水/电表读数（支持换表重置），自动计算用量与水电费，一键生成月度账单（房租 + 水电 + 固定杂费）；编辑历史抄表自动联动重算后续读数链并保留历史单价，保护已收款账单不被覆盖。
   - 支持将账单生成**中文文本**或 **1080px 高清长图**，直接分享到微信或复制发送。
   - 支持全额/部分收款销账、账单金额调整，并记录收款渠道（微信、支付宝、银行卡、现金等）。
4. **日常支出与收支报表**
   - 记录维修费、保洁费、家具家电采购、大房东租金成本、公摊水电、中介费等支出，可关联到具体房间或楼栋。
   - 提供**按月 / 按年**及分楼栋收支汇总与净利润统计报表。
5. **离线存储、导出与备份**
   - 纯本地 Room SQLite 离线存储，**零 `INTERNET` 权限**，不上传任何数据。
   - 支持一键导出 **Excel (`.xlsx`)** 与 **CSV (`.csv`, UTF-8 BOM + 防公式注入 + 18 位身份证号表格文本保护)**。
   - 支持本地备份与恢复（带 **SHA-256 完整性校验**与交叉归属校验，单事务原子还原，向下兼容 `v1.0.0` 旧版备份）。

---

## 目录结构

```text
Android-Apartment-Bookkeeping-App/
├── README.md                        # 项目说明（本文件）
├── LICENSE                          # MIT 开源协议
├── docs/
│   └── SPEC.md                      # 技术规格书（需求、架构、数据表设计）
├── app/
│   ├── build.gradle.kts             # 应用构建配置
│   ├── schemas/                     # Room 数据库导出 Schema (v1 / v2)
│   └── src/
│       ├── main/java/com/aptledger/app/
│       │   ├── data/                # Room DB (v2 + MIGRATION_1_2)、7 张核心表 Entity/DAO、Repository
│       │   ├── domain/              # 领域模型、工具类与 5 大计算引擎
│       │   ├── export/              # 纯 Kotlin CSV / XLSX 导出
│       │   ├── backup/              # SHA-256 校验本地备份与恢复
│       │   ├── share/               # 微信文本与 1080px 长图账单生成/分享
│       │   ├── di/                  # 手动依赖注入容器 (AppContainer)
│       │   └── ui/                  # Jetpack Compose 界面（看板/房源/账单/收支/设置）
│       ├── test/                    # JVM 单元测试（17 个套件，82 个用例）
│       └── androidTest/             # Android 端到端 UI 与真机导出/备份仪器测试
├── gradle/                          # Gradle Wrapper 与版本目录 (libs.versions.toml)
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## 开发与构建指南

### 环境要求
- **JDK 17**（或 JDK 21；AGP `8.7.3` + Gradle `8.11.1` 不兼容 JDK 25）。如系统默认 Java 非 17，请先设置 `JAVA_HOME` 或在 `~/.gradle/gradle.properties` 中配置 `org.gradle.java.home`。
- **Android SDK 35**（`platforms/android-35`、`build-tools/35.0.0`、`platform-tools`），在项目根目录创建 `local.properties`（已忽略提交）配置 `sdk.dir=<你的 Android SDK 路径>`。

### 常用命令

```bash
# 运行全部 JVM 单元测试（82/82）
./gradlew testDebugUnitTest

# 运行 Android Lint 静态检查（0 错误）
./gradlew lintDebug

# 构建可安装 Debug APK（产物位于 app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug

# 启动模拟器或连接真机后，运行端到端仪器测试
./gradlew connectedDebugAndroidTest
```

---

## 验证状态

- **JVM 单元测试**：17 个套件，**82 / 82 全部通过**（覆盖算费、账单、退房结算、看板、报表、备份恢复、v1→v2 数据库迁移、旧版备份兼容及边界/安全回归测试）。
- **Android Lint**：**0 错误**；已安装应用确认零 `INTERNET` 权限。
- **说明**：当前默认构建产出为 Debug 签名包（可直接安装使用）；如需上架或正式分发，请自行配置本地 keystore 构建 Release 签名包（切勿将 keystore 提交至代码仓库）。

---

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
