# Apartment Accounting & Property Management APK — Technical Specification (`SPEC.md`)

**Project Name**: 公寓记账 (`com.aptledger.app`)  
**Workspace Root**: `/Users/mikan/Desktop/geminiDemos` (Note: leave existing empty `neProject/` directory untouched)  
**Target Platform**: Android (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`)  
**Source of Truth**: `ORIGINAL_REQUEST.md` (Requirements `R1`–`R4` and all Acceptance Criteria)

---

## 1. Non-Negotiable Constraints & Acceptance Criteria

1. **R1 — 经营看板与房源租约管理**:
   - Home Dashboard KPIs: 本月应收, 本月已收, 本月未收/欠租, 本月支出, 本月净利润, 当前空置率.
   - Home Dashboard Alerts: 临近交租日提醒 (due within 5 days), 逾期未交租标红高亮, 租约即将到期提醒 (ending within 30 days or past end date while still active).
   - Two-level Property Hierarchy: 楼栋/小区 (`Building`) -> 房间 (`RoomEntity`).
   - Room Statuses: `已租` (`RENTED`), `空置` (`VACANT`), `待收租` (`PENDING_RENT`), `即将到期` (`EXPIRING_SOON`).
   - Room Pricing & Misc Config: 标准月租, 默认押金, 水费单价 (元/吨), 电费单价 (元/度), 固定杂费 (网费, 垃圾费, 物业费, 公摊费, 其他固定杂费).
   - Tenant Check-in (`入住登记`): 姓名, 手机号, 租约起止日期, 付款周期 (月数), 每月收租日 (`1..31`), 初始水表底数, 初始电表底数, 约定月租, 实收押金.
   - Tenant Check-out (`退房结算`): 退房水/电底数, 未结清账单与当期水电结算, 扣费项列表及备注, 应退押金 (or 租客需补缴), 结构化结算清单.
2. **R2 — 抄表算费、账单与收支报表**:
   - Batch meter reading entry (`批量抄表`) with automatic usage (`curr - prev`) and fee (`usage * unitPrice`) calculation.
   - One-click monthly bill generation (`一键生成月度账单` = 房租 + 水费 + 电费 + 固定杂费).
   - Share bill to WeChat (`微信分享`): formatted Chinese text (`Intent.ACTION_SEND` `text/plain` + clipboard copy) AND high-resolution long-image receipt PNG (`Bitmap`/`Canvas` + `FileProvider` `Intent.ACTION_SEND` `image/png`, targeting WeChat `com.tencent.mm` when installed and falling back to system share chooser).
   - Full & partial payment write-off (`全额/部分收款销账`) with payment channels (`微信`, `支付宝`, `银行卡`, `现金`, `其他`).
   - Daily expense recording (`日常支出`): `维修费`, `保洁费`, `家具家电采购`, `大房东租金成本`, `公摊水电`, `中介费`, `其他`, optionally linked to `Building` and/or `RoomEntity`.
   - Monthly & Yearly Income/Expense & Net Profit Reports (`按月/按年收支汇总与净利润报表`).
3. **R3 — 离线存储、数据导出备份与安全性**:
   - Strictly offline local SQLite persistence via Room (`apt_ledger.db`). **Zero `INTERNET` permission** in `AndroidManifest.xml`.
   - One-click export to both **Excel (`.xlsx`)** and **CSV (`.csv` with UTF-8 BOM)**.
   - Local backup & restore (`.json` / `.aptbak.json`) with **SHA-256 checksum integrity verification** verified before modifying the live DB, executed atomically inside a single Room transaction.
   - Parameterized SQL only (Room `@Query` bind parameters / `@Insert`/`@Update`/`@Delete`), strict input validation, CSV formula-injection neutralization, `android:allowBackup="false"`, and zero hardcoded secrets.
4. **R4 — 可安装 APK 交付**:
   - Build clean directly installable Android APK (`app/build/outputs/apk/debug/app-debug.apk`) inside `/Users/mikan/Desktop/geminiDemos` (and optionally a locally signed release APK if a signing config is provided; never claim an unsigned `app-release-unsigned.apk` is installable).
   - Verified via unit tests, Android Lint/security audit, and emulator installation + cold launch + full E2E UI & persistence verification without crashes or ANRs.

---

## 2. Environment, Build System & Toolchain Compatibility

- **Host Observation**:
  - Host OS: macOS `arm64`. Note that `/Users/mikan/Desktop/geminiDemos` may require `BypassSandbox: true` in shell commands.
  - Default `java` on PATH is Oracle JDK 25 (`/Library/Java/JavaVirtualMachines/jdk-25.jdk/Contents/Home`).
  - **CRITICAL JDK COMPATIBILITY RULE**: AGP `8.7.3` + Gradle `8.11.1` do NOT support running the Gradle daemon on JDK 25. Milestone 1 MUST use JDK 17 (preferring Amazon Corretto JDK 17 at `$HOME/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home`, or another local JDK 17/21 installation if Homebrew SSL to `ghcr.io` fails) and configure `org.gradle.java.home` in `gradle.properties` so `./gradlew` runs deterministically without touching system-wide Java defaults.
- **Android SDK Setup** (via `~/.local/bin/android sdk`):
  - Verify exact package identifiers with `android sdk list --all`, then install:
    - `platforms/android-35` (or `platforms;android-35`)
    - `build-tools/35.0.0` (or `build-tools;35.0.0`)
    - `platform-tools`
    - `emulator`
    - `system-images/android-35/google_apis/arm64-v8a` (for Apple Silicon AVD verification)
  - Write `local.properties` (gitignored, not committed if git exists) with `sdk.dir=/Users/mikan/Library/Android/sdk` (or exact `android info` SDK path).
- **Build & KSP Configuration (`app/build.gradle.kts`, `app/proguard-rules.pro`)**:
  - Configure `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts` (required since `AppDatabase` sets `exportSchema = true`).
  - Configure `buildTypes.release { isMinifyEnabled = false }` (or keep `app/proguard-rules.pro` populated with Room `@Entity`/`@Dao` and `kotlinx.serialization` `@Serializable` keep rules so R8 never strips reflection/serialization metadata if minification is enabled).
- **Tech Stack & Versions** (`gradle/libs.versions.toml`):
  - **AGP**: `8.7.3`
  - **Kotlin**: `2.0.21` (with `org.jetbrains.kotlin.plugin.compose` `2.0.21`)
  - **KSP**: `2.0.21-1.0.27` (for Room annotation processing; avoid kapt)
  - **Gradle Wrapper**: `8.11.1`
  - **Jetpack Compose BOM**: `2024.10.01` (`material3`, `material-icons-extended`, `ui`, `ui-tooling-preview`, `navigation-compose` `2.8.3`)
  - **Room**: `2.6.1` (`room-runtime`, `room-ktx`, `room-compiler`, `room-testing`)
  - **Kotlin Serialization JSON**: `1.7.3` (`kotlinx-serialization-json`, for backup JSON & structured breakdown JSON)
  - **Coroutines**: `1.9.0`
  - **Testing**: `junit:4.13.2`, `kotlinx-coroutines-test:1.9.0`, `androidx.room:room-testing:2.6.1`, `org.robolectric:robolectric:4.13` (for JVM Room/Canvas/Export/Backup tests), `androidx.test.ext:junit:1.2.1`, `androidx.compose.ui:ui-test-junit4`.
  - **Zero heavy POI / network libraries**: Pure-Kotlin OOXML `.xlsx` writer using `java.util.zip.ZipOutputStream` + `android.util.Xml` / deterministic XML builder (avoids Apache POI method-count bloat and XML parser conflicts on Android).

---

## 3. Package & Module Architecture

Single Android Gradle module `:app` under `/Users/mikan/Desktop/geminiDemos/app` with strict internal package boundaries:

```text
com.aptledger.app/
├── AptLedgerApp.kt                 # Application subclass holding AppContainer
├── MainActivity.kt                 # Single-activity Compose host
├── di/
│   └── AppContainer.kt             # Manual DI container (DB, DAOs, Services, Repo, IO)
├── data/
│   ├── db/
│   │   ├── AppDatabase.kt          # RoomDatabase (version = 1, exportSchema = true)
│   │   ├── Converters.kt           # Enum converters
│   │   ├── entity/                 # 7 Room @Entity classes
│   │   └── dao/                    # 7 Room @Dao interfaces (parameterized @Query only)
│   └── repository/
│       └── ApartmentRepository.kt  # Transactional write orchestration & reactive Flow queries
├── domain/
│   ├── model/                      # Domain models, enums, UI/report DTOs, ValidationResult
│   ├── util/                       # MoneyUtils, DateUtils, InputValidator, ClockProvider
│   └── service/                    # Pure/deterministic domain engines:
│       ├── RoomStatusResolver.kt
│       ├── DashboardCalculator.kt
│       ├── MeterBillingEngine.kt
│       ├── CheckoutSettlementEngine.kt
│       └── ReportAggregator.kt
├── export/
│   ├── CsvExporter.kt              # UTF-8 BOM CSV + formula injection neutralization
│   ├── XlsxExporter.kt             # Pure-Kotlin OOXML SpreadsheetML (.xlsx) zip writer
│   └── ExportCoordinator.kt        # Collects snapshot & writes to SAF URI or cache file
├── backup/
│   ├── BackupModels.kt             # Versioned @Serializable envelope & table DTOs
│   ├── ChecksumUtils.kt            # SHA-256 canonical digest
│   └── BackupManager.kt            # Export & checksum-verified atomic restore
├── share/
│   ├── BillTextFormatter.kt        # Chinese text receipt formatter
│   ├── BillImageGenerator.kt       # Android Canvas/Bitmap 1080px long-image generator
│   └── ShareHelper.kt              # FileProvider URI + Intent.ACTION_SEND (WeChat / chooser)
└── ui/
    ├── theme/                      # Material 3 Chinese-friendly theme & status colors
    ├── navigation/                 # BottomNav + Screen routes
    ├── components/                 # Shared MoneyTextField, StatusBadge, DatePickerField, ConfirmDialog
    ├── dashboard/                  # DashboardScreen + DashboardViewModel
    ├── properties/                 # PropertyListScreen, RoomDetailScreen, Building/Room/Lease dialogs
    ├── billing/                    # BillingScreen (Bills + Batch Meter tabs), PaymentDialog, ShareSheet
    ├── expenses/                   # ExpensesAndReportsScreen (Expenses + Monthly/Yearly Reports)
    └── settings/                   # SettingsBackupScreen (Export CSV/XLSX, Backup, Restore, Privacy)
```

---

## 4. Canonical Data Types, Precision & Formatting Rules

1. **Monetary Values (`*Cents: Long`)**:
   - All monetary values are stored in integer **fen/cents** (`1 CNY = 100L`).
   - Parsing user input string (`MoneyUtils.parseYuanToCents(input: String): Long?`):
     - Trims whitespace; rejects empty, non-numeric, `NaN`/`Infinity`, or more than 2 fractional digits.
     - Uses `BigDecimal(trimmed).movePointRight(2)` verifying exact integer or `scale <= 2` (`setScale(0, RoundingMode.UNNECESSARY)` after `movePointRight(2)` — or rejecting >2 decimal places explicitly).
     - Enforces safe bounds: `abs(cents) <= 100_000_000_00L` (1亿元) to prevent `Long` overflow during multiplications and annual sums.
   - Formatting (`MoneyUtils.formatYuan(cents: Long, withSymbol: Boolean = true): String`):
     - Exact 2 decimal places, e.g. `150050L` -> `"¥1,500.50"` (or `"1500.50"` for input fields / CSV numeric cells). Negative values formatted as `"-¥500.00"`.
2. **Meter Readings (`*Hundredths: Long`)**:
   - Stored in integer **hundredths of a unit** (`scale = 100`, e.g., `125.5` kWh -> `12550L`, `40` tons -> `4000L`).
   - Parsing (`MoneyUtils.parseReadingToHundredths(input: String): Long?`):
     - Rejects negative readings, `> 2` decimal places, or values `> 99_999_999_99L`.
   - Usage & Fee Calculation (`MeterBillingEngine.computeUtilityFeeCents`):
     - `usageHundredths = currHundredths - prevHundredths` (must be `>= 0` unless `isMeterReset == true`, in which case `usageHundredths = currHundredths`).
     - `feeCents = BigDecimal(usageHundredths).multiply(BigDecimal(unitPriceCents)).divide(BigDecimal(100), 0, RoundingMode.HALF_UP).toLong()`
     - Example: `usage = 25.50` (`2550L`), `unitPrice = ¥0.85` (`85L`) -> `2550 * 85 / 100 = 2167.5` -> `RoundingMode.HALF_UP` = `2168L` (`¥21.68`).
3. **Dates & Time (`DateUtils`, `ClockProvider`)**:
   - Calendar dates stored as ISO-8601 `YYYY-MM-DD` strings (`LocalDate.toString()`).
   - Billing months stored as ISO-8601 `YYYY-MM` strings (`YearMonth.toString()`).
   - Audit timestamps (`createdAt`, `updatedAt`, `recordedAt`, `paidAt`) stored as UTC epoch milliseconds (`Long`), interpreted in `ClockProvider.zoneId()` (defaults to `ZoneId.systemDefault()`).
   - Inject `ClockProvider` (`fun today(): LocalDate`, `fun currentMonth(): YearMonth`, `fun nowMillis(): Long`, `fun zoneId(): ZoneId`) everywhere in domain services and repositories so unit tests run with fixed deterministic dates!
   - **Due Date Clamping**: For `billingMonth` (`YearMonth`) and `monthlyRentDay` (`1..31`):
     `dueDay = minOf(monthlyRentDay, billingMonth.lengthOfMonth())` -> `billingMonth.atDay(dueDay)`.

---

## 5. Room SQLite Schema (`AppDatabase`, `version = 1`)

All queries MUST use Room `@Insert`, `@Update`, `@Delete`, or `@Query` with `:param` bind arguments. No raw string-concatenated SQL is permitted anywhere.

### 5.1 Enums & TypeConverters
- `RoomStatus` (derived in domain; NOT persisted as stale source-of-truth): `VACANT`, `RENTED`, `PENDING_RENT`, `EXPIRING_SOON`.
- `LeaseStatus`: `ACTIVE`, `CHECKED_OUT`.
- `BillStatus`: `UNPAID`, `PARTIAL`, `PAID`.
- `PaymentChannel`: `WECHAT`, `ALIPAY`, `BANK_CARD`, `CASH`, `OTHER`, `DEPOSIT_OFFSET` (for checkout deposit deduction write-off).
- `ExpenseCategory`: `REPAIR`, `CLEANING`, `FURNITURE_APPLIANCE`, `MASTER_LANDLORD_RENT`, `SHARED_UTILITIES`, `AGENCY_FEE`, `OTHER`.
- **`Converters.kt` Requirement**: All persisted enums (`LeaseStatus`, `BillStatus`, `PaymentChannel`, `ExpenseCategory`) MUST be converted via `.name` `String` (`enumValueOf<T>(value)`) so SQLite columns store exact uppercase enum names (e.g., `'ACTIVE'`, `'CHECKED_OUT'`), guaranteeing `WHERE status = 'ACTIVE'` in the partial unique index `idx_leases_single_active_per_room` matches persisted column values.

### 5.2 Entities & Constraints

1. **`buildings`** (`BuildingEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `name: String` (`UNIQUE` index `idx_buildings_name`)
   - `address: String`
   - `totalFloors: Int` (default `1`, `>= 1`)
   - `notes: String`
   - `createdAt: Long`, `updatedAt: Long`

2. **`rooms`** (`RoomEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `buildingId: Long` (FK -> `buildings.id`, `onDelete = ForeignKey.RESTRICT`)
   - `roomNumber: String`
   - `floor: Int`
   - `standardMonthlyRentCents: Long` (`>= 0`)
   - `defaultDepositCents: Long` (`>= 0`)
   - `waterUnitPriceCents: Long` (`>= 0`, per ton)
   - `electricityUnitPriceCents: Long` (`>= 0`, per kWh)
   - `internetFeeCents: Long` (`>= 0`)
   - `trashFeeCents: Long` (`>= 0`)
   - `propertyFeeCents: Long` (`>= 0`)
   - `sharedFeeCents: Long` (`>= 0`)
   - `otherFixedFeeCents: Long` (`>= 0`)
   - `notes: String`
   - `createdAt: Long`, `updatedAt: Long`
   - **Indices**: `UNIQUE(buildingId, roomNumber)` (`idx_rooms_building_number`), `Index(buildingId)`.

3. **`leases`** (`LeaseEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `roomId: Long` (FK -> `rooms.id`, `onDelete = ForeignKey.RESTRICT`)
   - `tenantName: String`
   - `tenantPhone: String`
   - `startDate: String` (`YYYY-MM-DD`)
   - `endDate: String` (`YYYY-MM-DD`, must be `>= startDate`)
   - `paymentCycleMonths: Int` (`>= 1`, default `1`)
   - `monthlyRentDay: Int` (`1..31`, default `1`)
   - `initialWaterHundredths: Long` (`>= 0`)
   - `initialElectricityHundredths: Long` (`>= 0`)
   - `monthlyRentCents: Long` (`>= 0`)
   - `depositCents: Long` (`>= 0`)
   - `status: LeaseStatus` (`ACTIVE` | `CHECKED_OUT`)
   - `checkoutDate: String?`
   - `checkoutWaterHundredths: Long?`
   - `checkoutElectricityHundredths: Long?`
   - `checkoutWaterFeeCents: Long?`
   - `checkoutElectricityFeeCents: Long?`
   - `checkoutUnpaidBillsCents: Long?`
   - `checkoutDeductionCents: Long?`
   - `checkoutDeductionNotes: String?` (JSON array of `{title, amountCents}` + remarks)
   - `depositRefundCents: Long?` (signed: `>= 0` refund to tenant; `< 0` tenant owes `-depositRefundCents`)
   - `createdAt: Long`, `updatedAt: Long`
   - **Indices**: `Index(roomId)`, `Index(status)`.
   - **DB Defense-in-Depth Partial Unique Index** (created in `RoomDatabase.Callback.onCreate` via static constant DDL):
     `CREATE UNIQUE INDEX IF NOT EXISTS idx_leases_single_active_per_room ON leases(roomId) WHERE status = 'ACTIVE'`

4. **`meter_readings`** (`MeterReadingEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `roomId: Long` (FK -> `rooms.id`, `onDelete = ForeignKey.RESTRICT`)
   - `leaseId: Long` (FK -> `leases.id`, `onDelete = ForeignKey.RESTRICT`)
   - `billingMonth: String` (`YYYY-MM`)
   - `prevWaterHundredths: Long`, `currWaterHundredths: Long`, `waterUsageHundredths: Long`, `waterUnitPriceCents: Long`, `waterFeeCents: Long`
   - `prevElectricityHundredths: Long`, `currElectricityHundredths: Long`, `electricityUsageHundredths: Long`, `electricityUnitPriceCents: Long`, `electricityFeeCents: Long`
   - `isWaterMeterReset: Boolean` (default `false`)
   - `isElectricityMeterReset: Boolean` (default `false`)
   - `recordedAt: Long`
   - **Indices**: `UNIQUE(leaseId, billingMonth)` (`idx_meter_lease_month`), `Index(roomId)`, `Index(billingMonth)`.

5. **`bills`** (`BillEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `leaseId: Long` (FK -> `leases.id`, `onDelete = ForeignKey.RESTRICT`)
   - `roomId: Long` (FK -> `rooms.id`, `onDelete = ForeignKey.RESTRICT`)
   - `buildingId: Long` (FK -> `buildings.id`, `onDelete = ForeignKey.RESTRICT`)
   - `billingMonth: String` (`YYYY-MM`)
   - `dueDate: String` (`YYYY-MM-DD`)
   - `rentCents: Long`
   - `waterCents: Long`
   - `electricityCents: Long`
   - `fixedMiscCents: Long` (sum of internet + trash + property + shared + otherFixed)
   - `fixedMiscBreakdownJson: String` (JSON snapshot `{internet, trash, property, shared, other}`)
   - `otherAdjustmentCents: Long` (signed adjustment, default `0L`, ensures `totalAmountCents >= 0`)
   - `totalAmountCents: Long` (`rent + water + electricity + fixedMisc + otherAdjustment`)
   - `paidAmountCents: Long` (`0 <= paidAmountCents <= totalAmountCents`)
   - `status: BillStatus` (`UNPAID` | `PARTIAL` | `PAID`)
   - `notes: String`
   - `createdAt: Long`, `updatedAt: Long`
   - **Indices**: `UNIQUE(leaseId, billingMonth)` (`idx_bills_lease_month`), `Index(buildingId)`, `Index(roomId)`, `Index(billingMonth)`, `Index(status)`.

6. **`payment_records`** (`PaymentRecordEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `billId: Long` (FK -> `bills.id`, `onDelete = ForeignKey.RESTRICT`)
   - `leaseId: Long` (FK -> `leases.id`, `onDelete = ForeignKey.RESTRICT`)
   - `amountCents: Long` (`> 0`)
   - `channel: PaymentChannel`
   - `paidAt: Long` (epoch millis)
   - `notes: String`
   - **Indices**: `Index(billId)`, `Index(leaseId)`, `Index(paidAt)`.

7. **`expense_records`** (`ExpenseRecordEntity`):
   - `id: Long` (PK, `autoGenerate = true`)
   - `buildingId: Long?` (FK -> `buildings.id`, `onDelete = ForeignKey.SET_NULL`)
   - `roomId: Long?` (FK -> `rooms.id`, `onDelete = ForeignKey.SET_NULL`)
   - `category: ExpenseCategory`
   - `amountCents: Long` (`> 0`)
   - `expenseDate: String` (`YYYY-MM-DD`)
   - `description: String`
   - `createdAt: Long`
   - **Indices**: `Index(buildingId)`, `Index(roomId)`, `Index(expenseDate)`, `Index(category)`.

---

## 6. Exact Domain Logic, State Machines & Mathematical Formulas

### 6.1 Room Status & Alerts (`RoomStatusResolver`)
Given `today: LocalDate`, `dueSoonWindowDays = 5L`, `expiringWindowDays = 30L`:
- If no `ACTIVE` lease exists for the room:
  - `primaryStatus = RoomStatus.VACANT`, `isOverdue = false`, `isDueSoon = false`, `isExpiringSoon = false`.
- If an `ACTIVE` lease exists:
  - For all bills of this `ACTIVE` lease with `status != BillStatus.PAID` (`remainingCents = totalAmountCents - paidAmountCents > 0`):
    - `hasOverdueBill = any { LocalDate.parse(it.dueDate).isBefore(today) }`
    - `hasDueSoonBill = any { !LocalDate.parse(it.dueDate).isBefore(today) && !LocalDate.parse(it.dueDate).isAfter(today.plusDays(5)) }`
    - `overdueAmountCents = sumOf { if (LocalDate.parse(it.dueDate).isBefore(today)) it.totalAmountCents - it.paidAmountCents else 0L }`
  - `isExpiringSoon = !LocalDate.parse(activeLease.endDate).isAfter(today.plusDays(30))` (true when remaining days `<= 30`, including already past `endDate` while not checked out).
  - **Primary Status Priority** (for room filter tabs & main badge):
    1. `if (hasOverdueBill || hasDueSoonBill) -> RoomStatus.PENDING_RENT`
    2. `else if (isExpiringSoon) -> RoomStatus.EXPIRING_SOON`
    3. `else -> RoomStatus.RENTED`
  - **Alert Badges** (independent booleans so nothing is masked): UI renders red `"逾期"` badge whenever `isOverdue == true`, amber `"临近交租"` when `isDueSoon == true`, orange `"即将到期"` when `isExpiringSoon == true`.
  - **Unbilled Lease Reminder (`hasUnbilledRentDueSoon`)**: Independently compute for `currentMonth: YearMonth` whether any `ACTIVE` lease has `YearMonth.from(LocalDate.parse(lease.startDate)) <= currentMonth`, NO `BillEntity` generated for `currentMonth`, and `today >= currentMonth.atDay(minOf(lease.monthlyRentDay, currentMonth.lengthOfMonth())).minusDays(5)`. Surface these leases in the Dashboard alerts & Billing header (`"待生成本月账单"`) with a one-tap `"立即生成本月账单"` action.

### 6.2 Dashboard KPIs (`DashboardCalculator`)
Given `currentMonth: YearMonth`, `today: LocalDate`, `zoneId: ZoneId`:
- `monthReceivableCents` (**本月应收**): `SUM(bill.totalAmountCents)` where `bill.billingMonth == currentMonth.toString()`.
- `monthCollectedCents` (**本月已收**): `SUM(payment.amountCents)` where `Instant.ofEpochMilli(payment.paidAt).atZone(zoneId).toLocalDate()` belongs to `currentMonth` (cash-basis collected in month, including all `PaymentRecord`s received in `currentMonth`).
- `monthUnpaidCents` (**本月未收**): `SUM(bill.totalAmountCents - bill.paidAmountCents)` where `bill.billingMonth == currentMonth.toString()` and `bill.status != PAID`.
- `totalArrearsCents` (**累计欠租**): `SUM(bill.totalAmountCents - bill.paidAmountCents)` across ALL bills with `bill.status != PAID` (surfaced alongside `monthUnpaidCents` on the `本月未收/欠租` card!).
- `monthExpenseCents` (**本月支出**): `SUM(expense.amountCents)` where `expense.expenseDate` starts with `currentMonth.toString()` (i.e. `YYYY-MM-*`).
- `monthNetProfitCents` (**本月净利润**): `monthCollectedCents - monthExpenseCents` (cash-basis net profit, strictly consistent with Monthly Report!).
- `vacancyRatePercent` (**当前空置率**):
  - `if (totalRooms == 0) 0.0 else (vacantRooms * 100.0) / totalRooms` (displayed to 1 decimal place, e.g., `25.0%`; `0.0%` when `totalRooms == 0`).

### 6.3 Meter Reading & Monthly Bill Generation (`MeterBillingEngine`)
- **Pre-fill previous reading** for `(lease, billingMonth)`:
  - Find the most recent `MeterReadingEntity` for `lease.id` with `billingMonth < targetMonth` (ordered by `billingMonth DESC LIMIT 1`). If none exists, use `lease.initialWaterHundredths` and `lease.initialElectricityHundredths`.
- **Validation**:
  - `currWaterHundredths >= 0` and `currElectricityHundredths >= 0`.
  - If `!isWaterMeterReset && currWaterHundredths < prevWaterHundredths` -> reject with validation error `"本期水表读数不能小于上期读数"`.
  - If `!isElectricityMeterReset && currElectricityHundredths < prevElectricityHundredths` -> reject with validation error `"本期电表读数不能小于上期读数"`.
- **One-Click Monthly Bill Generation (`generateMonthlyBills(billingMonth: YearMonth, buildingId: Long?)`)**:
  - Queries all `ACTIVE` leases (filtered by `buildingId` if provided) whose lease period overlaps `billingMonth` (`YearMonth.from(LocalDate.parse(lease.startDate)) <= billingMonth` and `YearMonth.from(LocalDate.parse(lease.endDate)) >= billingMonth`, or all `ACTIVE` leases if landlord bills overdue holdover month — include all `ACTIVE` leases with `startMonth <= billingMonth` so holdover tenants still get billed!).
  - **Idempotency & Unpaid Bill Sync**: If a `BillEntity` already exists for `(lease.id, billingMonth.toString())`:
    - If `bill.status == PAID` or `bill.status == PARTIAL`, always skip (increment `skippedExistingCount`).
    - If `bill.status == UNPAID`: when `overwriteUnpaid == false` (default), skip (increment `skippedExistingCount`); when `overwriteUnpaid == true` (e.g., after batch meter reading update or explicit refresh), recalculate `rentCents`, `waterCents`, `electricityCents`, `fixedMiscCents`, `fixedMiscBreakdownJson`, and `totalAmountCents = rentCents + waterCents + electricityCents + fixedMiscCents + bill.otherAdjustmentCents`, while **preserving** `bill.otherAdjustmentCents`, `bill.notes`, and `bill.createdAt` and updating `bill.updatedAt = now`.
    - When `saveBatchMeterReadings` saves/updates a reading for `(leaseId, billingMonth)` and an `UNPAID` bill already exists for that `(leaseId, billingMonth)`, automatically refresh that `UNPAID` bill's water/electricity fees using the `overwriteUnpaid = true` rule (preserving `otherAdjustmentCents`, `notes`, `createdAt`) so meter readings and unpaid bills never silently diverge.
  - **Rent calculation**:
    - `monthsSinceStart = ChronoUnit.MONTHS.between(YearMonth.from(startDate), billingMonth)`
    - If `lease.paymentCycleMonths <= 1` -> `rentCents = lease.monthlyRentCents`
    - Else (`paymentCycleMonths > 1`) -> if `monthsSinceStart >= 0 && monthsSinceStart % lease.paymentCycleMonths == 0L`, `rentCents = lease.monthlyRentCents * lease.paymentCycleMonths`, else `0L`.
  - **Water & Electricity**: Taken from `MeterReadingEntity` for `(lease.id, billingMonth)` if recorded; otherwise `0L` (with `hasMeterReading = false` indicator in UI so landlord knows to meter first or edit).
  - **Fixed Misc**: `room.internetFeeCents + room.trashFeeCents + room.propertyFeeCents + room.sharedFeeCents + room.otherFixedFeeCents` + JSON breakdown.
  - `totalAmountCents = rentCents + waterCents + electricityCents + fixedMiscCents`.
  - `dueDate = billingMonth.atDay(minOf(lease.monthlyRentDay, billingMonth.lengthOfMonth())).toString()`.

### 6.4 Payment Write-Off (`ApartmentRepository.recordPayment`)
Executed inside Room `@Transaction` (allowed on any `UNPAID` or `PARTIAL` bill regardless of whether its `Lease.status` is `ACTIVE` or `CHECKED_OUT`, so unpaid post-checkout balances can still be collected):
- Validate `amountCents > 0`.
- Load `bill`; verify `bill.status != PAID` and `amountCents <= (bill.totalAmountCents - bill.paidAmountCents)` (reject overpayment with `"收款金额不能超过待收余额"`).
- Insert `PaymentRecordEntity`.
- Compute `newPaid = bill.paidAmountCents + amountCents`.
- `newStatus = when { newPaid >= bill.totalAmountCents -> BillStatus.PAID; newPaid > 0 -> BillStatus.PARTIAL; else -> BillStatus.UNPAID }`.
- Update `BillEntity` (`paidAmountCents = newPaid`, `status = newStatus`, `updatedAt = now`).

### 6.5 Checkout Settlement (`CheckoutSettlementEngine` + `ApartmentRepository.checkoutLease`)
- **Pre-validation**:
  - Lease must be `ACTIVE`.
  - `checkoutDate >= LocalDate.parse(lease.startDate)`.
  - `checkoutWaterHundredths >= lastRecordedOrInitialWater` (unless reset flag).
  - `checkoutElectricityHundredths >= lastRecordedOrInitialElectricity` (unless reset flag).
  - Every `DeductionItem.amountCents >= 0`, `title.isNotBlank()`.
- **Calculation**:
  - `unpaidBillsCents = sumOf(bill.totalAmountCents - bill.paidAmountCents)` for `leaseId` where `status != PAID`.
  - `finalWaterFeeCents` & `finalElectricityFeeCents` computed via `MeterBillingEngine.computeUtilityFeeCents` from delta since last `MeterReading` (or `initial` reading).
  - `totalDeductionsCents = deductions.sumOf { it.amountCents }`.
  - `totalSettlementChargesCents = unpaidBillsCents + finalWaterFeeCents + finalElectricityFeeCents + totalDeductionsCents`.
  - `depositRemainingForBills = maxOf(0L, lease.depositCents - finalWaterFeeCents - finalElectricityFeeCents - totalDeductionsCents)` (checkout final utilities and itemized deductions are covered from deposit first; remaining deposit offsets unpaid bills).
  - `depositRefundCents = lease.depositCents - totalSettlementChargesCents`.
- **Atomic Checkout Transaction & Cash-Basis Accounting Consistency**:
  - Settle `unpaidBills`: iterate unpaid/partial bills of `leaseId` (oldest `billingMonth` first) with `remainingBudget = depositRemainingForBills`; while `remainingBudget > 0`, compute `offsetCents = minOf(bill.totalAmountCents - bill.paidAmountCents, remainingBudget)`, insert `PaymentRecordEntity(billId = bill.id, leaseId = lease.id, amountCents = offsetCents, channel = PaymentChannel.DEPOSIT_OFFSET, paidAt = now, notes = "退房押金抵扣")`, update `bill.paidAmountCents` & `bill.status` (`PAID` or `PARTIAL`), and decrement `remainingBudget -= offsetCents`.
  - Any unpaid bill balance remaining after `depositRemainingForBills` is exhausted stays `UNPAID`/`PARTIAL` so it remains collectable via `recordPayment` and accurately reflected in `totalArrearsCents`.
  - **Cash-Basis Reconciliation Rule**: Checkout `DEPOSIT_OFFSET` `PaymentRecordEntity` rows realize previously billed rent/utility receivables and ARE counted in `DashboardCalculator.monthCollectedCents` and `ReportAggregator.collectedCents` (no double counting because initial check-in deposit receipt is never recorded as `PaymentRecordEntity`). Final unbilled checkout utilities and itemized deductions retained from deposit are recorded in `LeaseEntity` checkout fields (`checkoutWaterFeeCents`, `checkoutElectricityFeeCents`, `checkoutDeductionCents`, `depositRefundCents`) and displayed on the Checkout Settlement Sheet rather than creating duplicate `BillEntity` rows (preserving `UNIQUE(leaseId, billingMonth)`).
  - Update `LeaseEntity` with all checkout fields, `status = LeaseStatus.CHECKED_OUT`, `updatedAt = now`.
  - Because `Lease.status` is now `CHECKED_OUT`, `RoomStatusResolver` immediately derives `RoomStatus.VACANT`.

### 6.6 Safe Delete Invariants (`ApartmentRepository.deleteBuilding`, `ApartmentRepository.deleteRoom`)
- Because Room FKs use `ForeignKey.RESTRICT`, `deleteBuilding(buildingId)` MUST first check `roomDao.countByBuildingId(buildingId) == 0`; if `> 0`, return `ValidationResult.Error("请先删除该楼栋下的全部房间")` without invoking DAO `@Delete`.
- `deleteRoom(roomId)` MUST first check `leaseDao.countByRoomId(roomId) == 0 && billDao.countByRoomId(roomId) == 0 && meterReadingDao.countByRoomId(roomId) == 0`; if any `> 0`, return `ValidationResult.Error("该房间存在租约、抄表或账单记录，不可删除")` without invoking DAO `@Delete`.

### 6.7 Monthly & Yearly Reports (`ReportAggregator`)
- **Monthly Breakdown (for a selected `year: Int`)**: returns 12 `MonthlyReportRow` items (`YYYY-01`..`YYYY-12`):
  - `receivableCents`: `SUM(Bill.totalAmountCents)` where `billingMonth == YYYY-MM`
  - `collectedCents`: `SUM(PaymentRecord.amountCents)` where `paidAt` falls in `YYYY-MM`
  - `unpaidCents`: `SUM(Bill.totalAmountCents - Bill.paidAmountCents)` where `billingMonth == YYYY-MM` and `status != PAID`
  - `expenseCents`: `SUM(ExpenseRecord.amountCents)` where `expenseDate` starts with `YYYY-MM`
  - `netProfitCents`: `collectedCents - expenseCents`
- **Yearly Summary**: aggregates across all months in each year (`receivableCents`, `collectedCents`, `expenseCents`, `netProfitCents`, `unpaidCents`).
- **Breakdowns** (for selected month or year):
  - Expense breakdown by `ExpenseCategory` (`Map<ExpenseCategory, Long>`).
  - Building breakdown (`BuildingReportRow`: buildingName, receivable, collected, expense, netProfit).

---

## 7. Export (CSV / XLSX), Backup/Restore (SHA-256) & WeChat Share Contracts

### 7.1 CSV & XLSX Export (`export/`)
- **CSV (`CsvExporter`)**:
  - Exports a single **unified multi-section `.csv` file** containing clearly titled sections (`账单明细`, `收款记录`, `支出明细`, `租约台账`, `房源配置`, `月度汇总`).
  - Prepends UTF-8 BOM `\uFEFF` so Microsoft Excel & WPS open Chinese headers without garbled text.
  - **CSV Formula-Injection Defense (String vs Numeric Cells)**: Any **string/text** cell (such as tenant name, building name, room number, notes, description) whose raw or trimmed content starts with `=`, `+`, `-`, `@`, `\t`, or `\r` MUST be prefixed with a leading single quote `'` before RFC-4180 quoting (`"..."` with `""` escaping). **Numeric** cells (monetary amounts in Yuan such as `-500.00` net profit or `-200.00` deposit owed, meter readings, counts) MUST be formatted strictly as plain numbers (`-?\d+(\.\d{2})?`) without a leading `'` so spreadsheets preserve numeric values.
- **XLSX (`XlsxExporter`)**:
  - Pure-Kotlin OOXML `.xlsx` generator via `ZipOutputStream`:
    - `[Content_Types].xml`, `_rels/.rels`, `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`, `xl/styles.xml`, and 6 worksheets (`账单明细`, `收款记录`, `支出明细`, `租约台账`, `房源配置`, `月度汇总`).
    - Uses `t="inlineStr"` (`<is><t>...</t></is>`) for text (XML-escaped `&`, `<`, `>`, `"`, `'`, control chars stripped) and `t="n"` for numeric amounts (in Yuan with 2 decimals).
    - Zero external POI dependencies.

### 7.2 Local Backup & Restore (`backup/`)
- **Format (`BackupEnvelope`)**:
  ```json
  {
    "formatVersion": 1,
    "schemaVersion": 1,
    "appVersion": "1.0.0",
    "exportedAt": 1765163944000,
    "sha256": "<lowercase 64-char hex SHA-256 of canonical payload string>",
    "payload": {
      "buildings": [...],
      "rooms": [...],
      "leases": [...],
      "meterReadings": [...],
      "bills": [...],
      "paymentRecords": [...],
      "expenseRecords": [...]
    }
  }
  ```
- **Deterministic Checksum**:
  - Canonical `payload` JSON is serialized with `Json { encodeDefaults = true; explicitNulls = true }` over tables sorted by `id ASC`.
  - `ChecksumUtils.sha256Hex(canonicalPayloadJson.toByteArray(Charsets.UTF_8))`.
  - On Restore: parse `BackupEnvelope`, re-serialize `payload` with the identical canonical `Json` configuration (`encodeDefaults = true; explicitNulls = true`) to guarantee deterministic whitespace-independent verification, and verify `sha256` before touching the database.
  - **Fail-Closed Pre-Transaction & Atomic Restore Verification**:
    - Check `formatVersion == 1` and `schemaVersion <= CURRENT_DB_VERSION`.
    - Compare `computedSha256 == envelope.sha256` (constant-time `MessageDigest.isEqual`). On mismatch -> abort immediately with `BackupIntegrityException("备份文件完整性校验失败，文件可能已损坏或被篡改")` WITHOUT touching the database!
    - **Pre-Transaction Structural & Referential Integrity Checks** (abort before wiping live DB on any failure):
      - All entity primary keys `id > 0` and unique within each table.
      - Valid enum names, valid ISO-8601 dates/months, bounded monetary & meter values.
      - Foreign-key referential integrity across `payload` (`rooms.buildingId` in `buildings`, `leases.roomId` in `rooms`, `meterReadings.roomId/leaseId`, `bills.leaseId/roomId/buildingId`, `paymentRecords.billId/leaseId`, non-null `expenseRecords.buildingId/roomId`).
      - At most 1 `ACTIVE` lease per `roomId`.
    - Execute inside `AppDatabase.runInTransaction { ... }`:
      1. **Exact `DELETE` order (child-to-parent)**: `payment_records` -> `bills` -> `meter_readings` -> `expense_records` -> `leases` -> `rooms` -> `buildings`.
      2. **Exact `INSERT` order (parent-to-child)**: `buildings` -> `rooms` -> `leases` -> `meter_readings` -> `bills` -> `payment_records` -> `expense_records`.
      Any SQL exception automatically rolls back so existing data remains intact.

### 7.3 WeChat Share (`share/`)
- **Text Share (`BillTextFormatter`)**: Generates clean Chinese bill receipt text (楼栋房号、租客、账单月份、交租截止日、明细拆分：房租/水费含起止读数及单价/电费含起止读数及单价/固定杂费、合计应收、已收、待付金额、备注). Copies to clipboard + launches `Intent.ACTION_SEND` (`text/plain`).
- **Long-Image Receipt Share (`BillImageGenerator` + `ShareHelper`)**:
  - Renders a crisp `1080px`-wide `Bitmap` (`ARGB_8888`) via Android `Canvas` + `Paint` / `StaticLayout` on a background dispatcher (`Dispatchers.IO` / `Dispatchers.Default`) with header banner, room/tenant info, itemized table, highlighted total & unpaid balance, and footer timestamp. Long `notes` MUST be wrapped via `StaticLayout` and bounded (e.g., max `300` chars / `6` lines with ellipsis) so `Bitmap` height stays safely bounded (`<= 4096px`).
  - Saves PNG to `context.cacheDir/shared_bills/bill_<billId>_<ts>.png` (cleaning old temp files > 24h).
  - Exposes URI via `FileProvider` (`authority = "${applicationId}.fileprovider"`, `res/xml/file_paths.xml` `<cache-path name="shared_bills" path="shared_bills/" />`).
  - Launches `Intent.ACTION_SEND` (`image/png`, `FLAG_GRANT_READ_URI_PERMISSION`) with `intent.clipData = ClipData.newRawUri("", uri)` so URI read permissions propagate reliably on Android 11–15 (`targetSdk = 35`). If user taps "分享到微信", checks `PackageManager` for `"com.tencent.mm"` (with `<queries><package android:name="com.tencent.mm" /></queries>` declared in `AndroidManifest.xml`) — if installed, sets `intent.setPackage("com.tencent.mm")`, otherwise falls back cleanly to `Intent.createChooser(...)` with a helpful toast if WeChat is absent.

---

## 8. Security & Privacy Invariants

1. **Offline-Only Guarantee**: `AndroidManifest.xml` MUST NOT declare `android.permission.INTERNET` or `android.permission.ACCESS_NETWORK_STATE`. No `HttpURLConnection`, `OkHttp`, `Retrofit`, or telemetry SDKs.
2. **No Unencrypted Auto-Backup**: `android:allowBackup="false"` in `AndroidManifest.xml`.
3. **Zero SQL Injection**: All database operations use Room `@Insert`/`@Update`/`@Delete` or `@Query` with `:bindParam`. Zero `rawQuery` with string interpolation.
4. **Input Validation (`InputValidator`)**:
   - Required names (`building.name`, `room.roomNumber`, `lease.tenantName`): trimmed non-blank, max length `64`.
   - Phone (`tenantPhone`): trimmed non-blank, `7..20` digits/allowed `+ -` chars (supports Chinese 11-digit mobile `1[3-9]\d{9}` and landline/overseas formats without crashing on valid numbers, rejects invalid letters/control chars).
   - Numeric money & meter readings: validated via `MoneyUtils`, rejecting negative prices/fees, negative readings, meter rollback without reset flag, overpayment, and overflow (`> 1亿元`).
   - Date ordering: `endDate >= startDate`, `checkoutDate >= startDate`.
5. **Safe File, URI & Package Visibility Handling**:
   - `FileProvider` scoped exclusively to `shared_bills/` cache path and `exports/` files path (`exported="false"`, `grantUriPermissions="true"`).
   - `AndroidManifest.xml` declares `<queries><package android:name="com.tencent.mm" /></queries>` for WeChat share visibility on API 30+, and `ShareHelper` sets `intent.clipData = ClipData.newRawUri("", uri)` with `FLAG_GRANT_READ_URI_PERMISSION`.
   - Export filenames sanitized (`replace(Regex("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]"), "_")`).
6. **Zero Hardcoded Secrets**: No API keys, passwords, tokens, or private keys in source or resources.

---

## 9. UI & Navigation Structure (`ui/`)

4-tab Material 3 Bottom Navigation (`NavigationBar`) + Settings/Backup top action.
- **API 35 Edge-to-Edge Requirement**: `MainActivity` MUST call `enableEdgeToEdge()`, pass `Scaffold`'s `innerPadding` cleanly to screen content, and apply `Modifier.imePadding()` on scrollable forms/dialogs/sheets so `targetSdk = 35` system bars and software keyboards never obscure inputs or action buttons.
1. **`看板` (`DashboardScreen`)**:
   - Month selector (`YYYY-MM`), 6 KPI cards (`本月应收`, `本月已收`, `本月未收/欠租`, `本月支出`, `本月净利润`, `当前空置率`).
   - Highlighted Alerts list:
     - 逾期未交租 (red card/badge highlight, room, tenant, overdue days & amount, quick `"去收款"` button)
     - 临近交租日 (`<= 5` days, amber badge)
     - 待生成本月账单提醒 (active leases within 5 days of or past `monthlyRentDay` with no bill generated for `currentMonth`, quick `"立即生成本月账单"` action)
     - 租约即将到期 (`<= 30` days, orange badge, quick `"办理退房"` / `"查看"`)
   - Quick Action row: `办理入住`, `批量抄表`, `记一笔支出`, `导出/备份`.
2. **`房源` (`PropertyListScreen` & `RoomDetailScreen`)**:
   - Building filter chips + Status filter chips (`全部`, `已租`, `待收租`, `即将到期`, `空置`).
   - Add/Edit/Delete Building & Add/Edit/Delete Room dialogs (with standard rent, deposit, water/electricity unit prices, fixed misc fees).
   - Room cards with status badge + secondary alert badges.
   - `RoomDetailScreen`: room pricing summary, active lease info, `"办理入住"` (when vacant) / `"退房结算"` (when active, opens full interactive Settlement Sheet with live calculation & confirmation), lease history, and room bills.
3. **`账单` (`BillingScreen`)**:
   - Segmented switch: `月度账单` | `批量抄表`.
   - `月度账单`: Month selector, building filter, status filter (`全部`/`未付`/`部分`/`已付`), `"一键生成本月账单"` button, bill list with overdue red highlight, `"收款销账"` dialog (amount + channel selector), `"分享账单"` sheet (preview text, copy text, share text, generate & preview/share long-image PNG).
   - `批量抄表`: Month selector, building filter, list of active rooms with pre-filled `上期水/电底数`, inline input for `本期水/电读数`, optional `"换表重置"` toggle, live calculated usage & fee, `"保存全部抄表"`.
4. **`收支` (`ExpensesAndReportsScreen`)**:
   - Segmented switch: `日常支出` | `收支报表`.
   - `日常支出`: Month filter, `"记支出"` dialog (category, amount, date, optional building/room link, description), expense list with delete option.
   - `收支报表`: `按月` / `按年` mode toggle + year/month selector, summary KPIs (`应收`, `实收`, `支出`, `净利润`, `未收`), monthly breakdown table (Jan–Dec) or yearly table, expense category breakdown bars, building profit breakdown.
5. **`设置与备份` (`SettingsBackupScreen`)**:
   - One-click `"导出 Excel (.xlsx)"` (SAF `CreateDocument` + fallback save/share).
   - One-click `"导出 CSV (.csv)"` (SAF `CreateDocument` + fallback save/share).
   - `"生成本地备份 (.json)"` (writes SHA-256 checksummed JSON via SAF or app backup dir + share).
   - `"从本地备份恢复"` (SAF `OpenDocument`, verifies SHA-256 checksum, shows summary confirmation dialog, restores atomically).
   - Offline privacy & security status summary.

---

## 10. Disjoint Milestones & File Ownership

| Milestone | Scope & Deliverables | Owned Files / Directories (Disjoint) | Dependencies |
| :--- | :--- | :--- | :--- |
| **M1: Bootstrap, SDK & Data/Domain Foundation** | Install/verify JDK 17 (Corretto 17) & Android SDK 35; create Gradle project at `/Users/mikan/Desktop/geminiDemos`; `AndroidManifest.xml` + `file_paths.xml`; Room entities, DAOs, AppDatabase (`room.schemaLocation`), TypeConverters (`.name` String), core domain models/utils/validators, initial `AppContainer` (DB/DAOs/Validators). | `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/**`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/**` (including `res/xml/file_paths.xml`), `app/src/main/java/com/aptledger/app/AptLedgerApp.kt`, `di/AppContainer.kt` (initial setup), `data/db/**`, `domain/model/**`, `domain/util/**` | None |
| **M2: Core Business Engines, Repository & Unit Tests** | `ApartmentRepository` (including safe-delete checks & checkout settlement transaction), `RoomStatusResolver`, `DashboardCalculator`, `MeterBillingEngine`, `CheckoutSettlementEngine`, `ReportAggregator`; wire repo/services into `AppContainer.kt`; exhaustive unit tests covering all R1/R2 math & boundary cases. | `app/src/main/java/com/aptledger/app/data/repository/**`, `app/src/main/java/com/aptledger/app/domain/service/**`, `di/AppContainer.kt` (sequential update after M1), `app/src/test/java/com/aptledger/app/domain/**`, `app/src/test/java/com/aptledger/app/data/**` | M1 |
| **M3: Export (CSV/XLSX), Backup/Restore & WeChat Share** | `CsvExporter`, `XlsxExporter`, `ExportCoordinator`, `BackupManager`, `ChecksumUtils`, `BillTextFormatter`, `BillImageGenerator`, `ShareHelper`; wire IO/share helpers into `AppContainer.kt`; unit tests for CSV injection/numeric preservation, valid XLSX zip/XML, SHA-256 tamper rejection, atomic rollback, bill text & bitmap rendering. | `app/src/main/java/com/aptledger/app/export/**`, `app/src/main/java/com/aptledger/app/backup/**`, `app/src/main/java/com/aptledger/app/share/**`, `di/AppContainer.kt` (sequential update after M2), `app/src/test/java/com/aptledger/app/io/**` | M1, M2 |
| **M4: Compose UI Screens, Navigation & ViewModels** | Material 3 theme, edge-to-edge `MainActivity.kt`, 4-tab navigation, all screens & ViewModels (`Dashboard`, `Properties`/`RoomDetail`/`CheckIn`/`Checkout`, `Billing`/`BatchMeter`/`Payment`/`Share`, `Expenses`/`Reports`, `SettingsBackup`). | `app/src/main/java/com/aptledger/app/MainActivity.kt`, `app/src/main/java/com/aptledger/app/ui/**` | M1, M2, M3 |
| **M5: Instrumented E2E Tests, Security Audit & APK Gate** | Write Android instrumented/Compose UI tests, boot arm64 emulator, install APK, run full E2E flow & process-kill persistence test, verify export/backup/restore on device, run security & lint audit, produce final directly installable APK. | `app/src/androidTest/**` (plus any surgical bug fixes coordinated via orchestrator if tests expose defects) | M1–M4 |

---

## 11. Canonical Verification & Gate Commands

All commands run from `/Users/mikan/Desktop/geminiDemos` (with `JAVA_HOME` set to JDK 17/21 and Android SDK configured):

1. **Compile & Unit Tests (M1–M4 gate)**:
   ```bash
   ./gradlew testDebugUnitTest --stacktrace
   ```
   *Required checks*: 100% pass across all unit tests (meter billing, bill generation, payment write-off, checkout settlement, dashboard KPIs, room statuses/alerts, monthly/yearly reports, CSV injection/BOM, XLSX OOXML structure, SHA-256 backup/tamper/rollback, input validation).

2. **Build Directly Installable APK (M4/M5 gate)**:
   ```bash
   ./gradlew assembleDebug --stacktrace
   ```
   *Primary directly installable APK artifact*: `app/build/outputs/apk/debug/app-debug.apk` (signed with debug keystore for immediate emulator/phone installation). Optional release check (`./gradlew assembleRelease`) builds `app-release-unsigned.apk` with `isMinifyEnabled = false` (or Room/serialization keep rules) for compilation verification only — never treat an unsigned release APK as installable without local signing.

3. **Static Lint & Security Audit (M5 gate)**:
   ```bash
   ./gradlew lintDebug
   ```
   Plus static verification checks:
   - Confirm `AndroidManifest.xml` (including merged manifest in `app/build/intermediates/merged_manifest/debug/processDebugManifest/AndroidManifest.xml`) contains **NO** `android.permission.INTERNET` and has `android:allowBackup="false"`.
   - Confirm zero raw string-concatenated SQL (`rawQuery`, `execSQL` outside static DDL index creation) and zero hardcoded credentials/URLs/tokens.

4. **Instrumented Tests & Emulator E2E Verification (M5 gate)**:
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```
   And live emulator deployment & interaction check via `android` CLI / `adb`:
   - `android install --apks=app/build/outputs/apk/debug/app-debug.apk`
   - `android run` (cold launch, inspect `android layout` / `android screen capture`, check `adb logcat` for zero crashes/ANRs).
   - Walk through E2E user journey (create building & room -> check-in -> batch meter reading & generate bill -> open share text/long-image -> record payment -> add expense & inspect monthly/yearly report -> export CSV/XLSX -> create backup -> clear/modify data -> restore backup -> force-stop & relaunch app to verify SQLite persistence).
