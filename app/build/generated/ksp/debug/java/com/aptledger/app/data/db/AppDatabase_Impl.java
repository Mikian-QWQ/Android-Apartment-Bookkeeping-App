package com.aptledger.app.data.db;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.aptledger.app.data.db.dao.BillDao;
import com.aptledger.app.data.db.dao.BillDao_Impl;
import com.aptledger.app.data.db.dao.BuildingDao;
import com.aptledger.app.data.db.dao.BuildingDao_Impl;
import com.aptledger.app.data.db.dao.ExpenseRecordDao;
import com.aptledger.app.data.db.dao.ExpenseRecordDao_Impl;
import com.aptledger.app.data.db.dao.LeaseDao;
import com.aptledger.app.data.db.dao.LeaseDao_Impl;
import com.aptledger.app.data.db.dao.MeterReadingDao;
import com.aptledger.app.data.db.dao.MeterReadingDao_Impl;
import com.aptledger.app.data.db.dao.PaymentRecordDao;
import com.aptledger.app.data.db.dao.PaymentRecordDao_Impl;
import com.aptledger.app.data.db.dao.RoomDao;
import com.aptledger.app.data.db.dao.RoomDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile BuildingDao _buildingDao;

  private volatile RoomDao _roomDao;

  private volatile LeaseDao _leaseDao;

  private volatile MeterReadingDao _meterReadingDao;

  private volatile BillDao _billDao;

  private volatile PaymentRecordDao _paymentRecordDao;

  private volatile ExpenseRecordDao _expenseRecordDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `buildings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `totalFloors` INTEGER NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `idx_buildings_name` ON `buildings` (`name`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `rooms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `buildingId` INTEGER NOT NULL, `roomNumber` TEXT NOT NULL, `floor` INTEGER NOT NULL, `standardMonthlyRentCents` INTEGER NOT NULL, `defaultDepositCents` INTEGER NOT NULL, `waterUnitPriceCents` INTEGER NOT NULL, `electricityUnitPriceCents` INTEGER NOT NULL, `internetFeeCents` INTEGER NOT NULL, `trashFeeCents` INTEGER NOT NULL, `propertyFeeCents` INTEGER NOT NULL, `sharedFeeCents` INTEGER NOT NULL, `otherFixedFeeCents` INTEGER NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`buildingId`) REFERENCES `buildings`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `idx_rooms_building_number` ON `rooms` (`buildingId`, `roomNumber`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rooms_buildingId` ON `rooms` (`buildingId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `leases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `roomId` INTEGER NOT NULL, `tenantName` TEXT NOT NULL, `tenantPhone` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `paymentCycleMonths` INTEGER NOT NULL, `monthlyRentDay` INTEGER NOT NULL, `initialWaterHundredths` INTEGER NOT NULL, `initialElectricityHundredths` INTEGER NOT NULL, `monthlyRentCents` INTEGER NOT NULL, `depositCents` INTEGER NOT NULL, `status` TEXT NOT NULL, `checkoutDate` TEXT, `checkoutWaterHundredths` INTEGER, `checkoutElectricityHundredths` INTEGER, `checkoutWaterFeeCents` INTEGER, `checkoutElectricityFeeCents` INTEGER, `checkoutUnpaidBillsCents` INTEGER, `checkoutDeductionCents` INTEGER, `checkoutDeductionNotes` TEXT, `depositRefundCents` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`roomId`) REFERENCES `rooms`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_leases_roomId` ON `leases` (`roomId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_leases_status` ON `leases` (`status`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `meter_readings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `roomId` INTEGER NOT NULL, `leaseId` INTEGER NOT NULL, `billingMonth` TEXT NOT NULL, `prevWaterHundredths` INTEGER NOT NULL, `currWaterHundredths` INTEGER NOT NULL, `waterUsageHundredths` INTEGER NOT NULL, `waterUnitPriceCents` INTEGER NOT NULL, `waterFeeCents` INTEGER NOT NULL, `prevElectricityHundredths` INTEGER NOT NULL, `currElectricityHundredths` INTEGER NOT NULL, `electricityUsageHundredths` INTEGER NOT NULL, `electricityUnitPriceCents` INTEGER NOT NULL, `electricityFeeCents` INTEGER NOT NULL, `isWaterMeterReset` INTEGER NOT NULL, `isElectricityMeterReset` INTEGER NOT NULL, `recordedAt` INTEGER NOT NULL, FOREIGN KEY(`roomId`) REFERENCES `rooms`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`leaseId`) REFERENCES `leases`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `idx_meter_lease_month` ON `meter_readings` (`leaseId`, `billingMonth`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_meter_readings_roomId` ON `meter_readings` (`roomId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_meter_readings_billingMonth` ON `meter_readings` (`billingMonth`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `bills` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `leaseId` INTEGER NOT NULL, `roomId` INTEGER NOT NULL, `buildingId` INTEGER NOT NULL, `billingMonth` TEXT NOT NULL, `dueDate` TEXT NOT NULL, `rentCents` INTEGER NOT NULL, `waterCents` INTEGER NOT NULL, `electricityCents` INTEGER NOT NULL, `fixedMiscCents` INTEGER NOT NULL, `fixedMiscBreakdownJson` TEXT NOT NULL, `otherAdjustmentCents` INTEGER NOT NULL, `totalAmountCents` INTEGER NOT NULL, `paidAmountCents` INTEGER NOT NULL, `status` TEXT NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`leaseId`) REFERENCES `leases`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`roomId`) REFERENCES `rooms`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`buildingId`) REFERENCES `buildings`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `idx_bills_lease_month` ON `bills` (`leaseId`, `billingMonth`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_buildingId` ON `bills` (`buildingId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_roomId` ON `bills` (`roomId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_billingMonth` ON `bills` (`billingMonth`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_status` ON `bills` (`status`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `payment_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `billId` INTEGER NOT NULL, `leaseId` INTEGER NOT NULL, `amountCents` INTEGER NOT NULL, `channel` TEXT NOT NULL, `paidAt` INTEGER NOT NULL, `notes` TEXT NOT NULL, FOREIGN KEY(`billId`) REFERENCES `bills`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`leaseId`) REFERENCES `leases`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_records_billId` ON `payment_records` (`billId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_records_leaseId` ON `payment_records` (`leaseId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_records_paidAt` ON `payment_records` (`paidAt`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `expense_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `buildingId` INTEGER, `roomId` INTEGER, `category` TEXT NOT NULL, `amountCents` INTEGER NOT NULL, `expenseDate` TEXT NOT NULL, `description` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`buildingId`) REFERENCES `buildings`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`roomId`) REFERENCES `rooms`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_records_buildingId` ON `expense_records` (`buildingId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_records_roomId` ON `expense_records` (`roomId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_records_expenseDate` ON `expense_records` (`expenseDate`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_records_category` ON `expense_records` (`category`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '301343c709cbcf85391654da594306f9')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `buildings`");
        db.execSQL("DROP TABLE IF EXISTS `rooms`");
        db.execSQL("DROP TABLE IF EXISTS `leases`");
        db.execSQL("DROP TABLE IF EXISTS `meter_readings`");
        db.execSQL("DROP TABLE IF EXISTS `bills`");
        db.execSQL("DROP TABLE IF EXISTS `payment_records`");
        db.execSQL("DROP TABLE IF EXISTS `expense_records`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsBuildings = new HashMap<String, TableInfo.Column>(7);
        _columnsBuildings.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBuildings.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBuildings.put("address", new TableInfo.Column("address", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBuildings.put("totalFloors", new TableInfo.Column("totalFloors", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBuildings.put("notes", new TableInfo.Column("notes", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBuildings.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBuildings.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBuildings = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesBuildings = new HashSet<TableInfo.Index>(1);
        _indicesBuildings.add(new TableInfo.Index("idx_buildings_name", true, Arrays.asList("name"), Arrays.asList("ASC")));
        final TableInfo _infoBuildings = new TableInfo("buildings", _columnsBuildings, _foreignKeysBuildings, _indicesBuildings);
        final TableInfo _existingBuildings = TableInfo.read(db, "buildings");
        if (!_infoBuildings.equals(_existingBuildings)) {
          return new RoomOpenHelper.ValidationResult(false, "buildings(com.aptledger.app.data.db.entity.BuildingEntity).\n"
                  + " Expected:\n" + _infoBuildings + "\n"
                  + " Found:\n" + _existingBuildings);
        }
        final HashMap<String, TableInfo.Column> _columnsRooms = new HashMap<String, TableInfo.Column>(16);
        _columnsRooms.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("buildingId", new TableInfo.Column("buildingId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("roomNumber", new TableInfo.Column("roomNumber", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("floor", new TableInfo.Column("floor", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("standardMonthlyRentCents", new TableInfo.Column("standardMonthlyRentCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("defaultDepositCents", new TableInfo.Column("defaultDepositCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("waterUnitPriceCents", new TableInfo.Column("waterUnitPriceCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("electricityUnitPriceCents", new TableInfo.Column("electricityUnitPriceCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("internetFeeCents", new TableInfo.Column("internetFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("trashFeeCents", new TableInfo.Column("trashFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("propertyFeeCents", new TableInfo.Column("propertyFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("sharedFeeCents", new TableInfo.Column("sharedFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("otherFixedFeeCents", new TableInfo.Column("otherFixedFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("notes", new TableInfo.Column("notes", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsRooms.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysRooms = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysRooms.add(new TableInfo.ForeignKey("buildings", "RESTRICT", "NO ACTION", Arrays.asList("buildingId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesRooms = new HashSet<TableInfo.Index>(2);
        _indicesRooms.add(new TableInfo.Index("idx_rooms_building_number", true, Arrays.asList("buildingId", "roomNumber"), Arrays.asList("ASC", "ASC")));
        _indicesRooms.add(new TableInfo.Index("index_rooms_buildingId", false, Arrays.asList("buildingId"), Arrays.asList("ASC")));
        final TableInfo _infoRooms = new TableInfo("rooms", _columnsRooms, _foreignKeysRooms, _indicesRooms);
        final TableInfo _existingRooms = TableInfo.read(db, "rooms");
        if (!_infoRooms.equals(_existingRooms)) {
          return new RoomOpenHelper.ValidationResult(false, "rooms(com.aptledger.app.data.db.entity.RoomEntity).\n"
                  + " Expected:\n" + _infoRooms + "\n"
                  + " Found:\n" + _existingRooms);
        }
        final HashMap<String, TableInfo.Column> _columnsLeases = new HashMap<String, TableInfo.Column>(24);
        _columnsLeases.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("roomId", new TableInfo.Column("roomId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("tenantName", new TableInfo.Column("tenantName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("tenantPhone", new TableInfo.Column("tenantPhone", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("startDate", new TableInfo.Column("startDate", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("endDate", new TableInfo.Column("endDate", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("paymentCycleMonths", new TableInfo.Column("paymentCycleMonths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("monthlyRentDay", new TableInfo.Column("monthlyRentDay", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("initialWaterHundredths", new TableInfo.Column("initialWaterHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("initialElectricityHundredths", new TableInfo.Column("initialElectricityHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("monthlyRentCents", new TableInfo.Column("monthlyRentCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("depositCents", new TableInfo.Column("depositCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutDate", new TableInfo.Column("checkoutDate", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutWaterHundredths", new TableInfo.Column("checkoutWaterHundredths", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutElectricityHundredths", new TableInfo.Column("checkoutElectricityHundredths", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutWaterFeeCents", new TableInfo.Column("checkoutWaterFeeCents", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutElectricityFeeCents", new TableInfo.Column("checkoutElectricityFeeCents", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutUnpaidBillsCents", new TableInfo.Column("checkoutUnpaidBillsCents", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutDeductionCents", new TableInfo.Column("checkoutDeductionCents", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("checkoutDeductionNotes", new TableInfo.Column("checkoutDeductionNotes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("depositRefundCents", new TableInfo.Column("depositRefundCents", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsLeases.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysLeases = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysLeases.add(new TableInfo.ForeignKey("rooms", "RESTRICT", "NO ACTION", Arrays.asList("roomId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesLeases = new HashSet<TableInfo.Index>(2);
        _indicesLeases.add(new TableInfo.Index("index_leases_roomId", false, Arrays.asList("roomId"), Arrays.asList("ASC")));
        _indicesLeases.add(new TableInfo.Index("index_leases_status", false, Arrays.asList("status"), Arrays.asList("ASC")));
        final TableInfo _infoLeases = new TableInfo("leases", _columnsLeases, _foreignKeysLeases, _indicesLeases);
        final TableInfo _existingLeases = TableInfo.read(db, "leases");
        if (!_infoLeases.equals(_existingLeases)) {
          return new RoomOpenHelper.ValidationResult(false, "leases(com.aptledger.app.data.db.entity.LeaseEntity).\n"
                  + " Expected:\n" + _infoLeases + "\n"
                  + " Found:\n" + _existingLeases);
        }
        final HashMap<String, TableInfo.Column> _columnsMeterReadings = new HashMap<String, TableInfo.Column>(17);
        _columnsMeterReadings.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("roomId", new TableInfo.Column("roomId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("leaseId", new TableInfo.Column("leaseId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("billingMonth", new TableInfo.Column("billingMonth", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("prevWaterHundredths", new TableInfo.Column("prevWaterHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("currWaterHundredths", new TableInfo.Column("currWaterHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("waterUsageHundredths", new TableInfo.Column("waterUsageHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("waterUnitPriceCents", new TableInfo.Column("waterUnitPriceCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("waterFeeCents", new TableInfo.Column("waterFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("prevElectricityHundredths", new TableInfo.Column("prevElectricityHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("currElectricityHundredths", new TableInfo.Column("currElectricityHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("electricityUsageHundredths", new TableInfo.Column("electricityUsageHundredths", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("electricityUnitPriceCents", new TableInfo.Column("electricityUnitPriceCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("electricityFeeCents", new TableInfo.Column("electricityFeeCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("isWaterMeterReset", new TableInfo.Column("isWaterMeterReset", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("isElectricityMeterReset", new TableInfo.Column("isElectricityMeterReset", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMeterReadings.put("recordedAt", new TableInfo.Column("recordedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysMeterReadings = new HashSet<TableInfo.ForeignKey>(2);
        _foreignKeysMeterReadings.add(new TableInfo.ForeignKey("rooms", "RESTRICT", "NO ACTION", Arrays.asList("roomId"), Arrays.asList("id")));
        _foreignKeysMeterReadings.add(new TableInfo.ForeignKey("leases", "RESTRICT", "NO ACTION", Arrays.asList("leaseId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesMeterReadings = new HashSet<TableInfo.Index>(3);
        _indicesMeterReadings.add(new TableInfo.Index("idx_meter_lease_month", true, Arrays.asList("leaseId", "billingMonth"), Arrays.asList("ASC", "ASC")));
        _indicesMeterReadings.add(new TableInfo.Index("index_meter_readings_roomId", false, Arrays.asList("roomId"), Arrays.asList("ASC")));
        _indicesMeterReadings.add(new TableInfo.Index("index_meter_readings_billingMonth", false, Arrays.asList("billingMonth"), Arrays.asList("ASC")));
        final TableInfo _infoMeterReadings = new TableInfo("meter_readings", _columnsMeterReadings, _foreignKeysMeterReadings, _indicesMeterReadings);
        final TableInfo _existingMeterReadings = TableInfo.read(db, "meter_readings");
        if (!_infoMeterReadings.equals(_existingMeterReadings)) {
          return new RoomOpenHelper.ValidationResult(false, "meter_readings(com.aptledger.app.data.db.entity.MeterReadingEntity).\n"
                  + " Expected:\n" + _infoMeterReadings + "\n"
                  + " Found:\n" + _existingMeterReadings);
        }
        final HashMap<String, TableInfo.Column> _columnsBills = new HashMap<String, TableInfo.Column>(18);
        _columnsBills.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("leaseId", new TableInfo.Column("leaseId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("roomId", new TableInfo.Column("roomId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("buildingId", new TableInfo.Column("buildingId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("billingMonth", new TableInfo.Column("billingMonth", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("dueDate", new TableInfo.Column("dueDate", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("rentCents", new TableInfo.Column("rentCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("waterCents", new TableInfo.Column("waterCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("electricityCents", new TableInfo.Column("electricityCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("fixedMiscCents", new TableInfo.Column("fixedMiscCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("fixedMiscBreakdownJson", new TableInfo.Column("fixedMiscBreakdownJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("otherAdjustmentCents", new TableInfo.Column("otherAdjustmentCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("totalAmountCents", new TableInfo.Column("totalAmountCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("paidAmountCents", new TableInfo.Column("paidAmountCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("notes", new TableInfo.Column("notes", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBills.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBills = new HashSet<TableInfo.ForeignKey>(3);
        _foreignKeysBills.add(new TableInfo.ForeignKey("leases", "RESTRICT", "NO ACTION", Arrays.asList("leaseId"), Arrays.asList("id")));
        _foreignKeysBills.add(new TableInfo.ForeignKey("rooms", "RESTRICT", "NO ACTION", Arrays.asList("roomId"), Arrays.asList("id")));
        _foreignKeysBills.add(new TableInfo.ForeignKey("buildings", "RESTRICT", "NO ACTION", Arrays.asList("buildingId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesBills = new HashSet<TableInfo.Index>(5);
        _indicesBills.add(new TableInfo.Index("idx_bills_lease_month", true, Arrays.asList("leaseId", "billingMonth"), Arrays.asList("ASC", "ASC")));
        _indicesBills.add(new TableInfo.Index("index_bills_buildingId", false, Arrays.asList("buildingId"), Arrays.asList("ASC")));
        _indicesBills.add(new TableInfo.Index("index_bills_roomId", false, Arrays.asList("roomId"), Arrays.asList("ASC")));
        _indicesBills.add(new TableInfo.Index("index_bills_billingMonth", false, Arrays.asList("billingMonth"), Arrays.asList("ASC")));
        _indicesBills.add(new TableInfo.Index("index_bills_status", false, Arrays.asList("status"), Arrays.asList("ASC")));
        final TableInfo _infoBills = new TableInfo("bills", _columnsBills, _foreignKeysBills, _indicesBills);
        final TableInfo _existingBills = TableInfo.read(db, "bills");
        if (!_infoBills.equals(_existingBills)) {
          return new RoomOpenHelper.ValidationResult(false, "bills(com.aptledger.app.data.db.entity.BillEntity).\n"
                  + " Expected:\n" + _infoBills + "\n"
                  + " Found:\n" + _existingBills);
        }
        final HashMap<String, TableInfo.Column> _columnsPaymentRecords = new HashMap<String, TableInfo.Column>(7);
        _columnsPaymentRecords.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaymentRecords.put("billId", new TableInfo.Column("billId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaymentRecords.put("leaseId", new TableInfo.Column("leaseId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaymentRecords.put("amountCents", new TableInfo.Column("amountCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaymentRecords.put("channel", new TableInfo.Column("channel", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaymentRecords.put("paidAt", new TableInfo.Column("paidAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaymentRecords.put("notes", new TableInfo.Column("notes", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysPaymentRecords = new HashSet<TableInfo.ForeignKey>(2);
        _foreignKeysPaymentRecords.add(new TableInfo.ForeignKey("bills", "RESTRICT", "NO ACTION", Arrays.asList("billId"), Arrays.asList("id")));
        _foreignKeysPaymentRecords.add(new TableInfo.ForeignKey("leases", "RESTRICT", "NO ACTION", Arrays.asList("leaseId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesPaymentRecords = new HashSet<TableInfo.Index>(3);
        _indicesPaymentRecords.add(new TableInfo.Index("index_payment_records_billId", false, Arrays.asList("billId"), Arrays.asList("ASC")));
        _indicesPaymentRecords.add(new TableInfo.Index("index_payment_records_leaseId", false, Arrays.asList("leaseId"), Arrays.asList("ASC")));
        _indicesPaymentRecords.add(new TableInfo.Index("index_payment_records_paidAt", false, Arrays.asList("paidAt"), Arrays.asList("ASC")));
        final TableInfo _infoPaymentRecords = new TableInfo("payment_records", _columnsPaymentRecords, _foreignKeysPaymentRecords, _indicesPaymentRecords);
        final TableInfo _existingPaymentRecords = TableInfo.read(db, "payment_records");
        if (!_infoPaymentRecords.equals(_existingPaymentRecords)) {
          return new RoomOpenHelper.ValidationResult(false, "payment_records(com.aptledger.app.data.db.entity.PaymentRecordEntity).\n"
                  + " Expected:\n" + _infoPaymentRecords + "\n"
                  + " Found:\n" + _existingPaymentRecords);
        }
        final HashMap<String, TableInfo.Column> _columnsExpenseRecords = new HashMap<String, TableInfo.Column>(8);
        _columnsExpenseRecords.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("buildingId", new TableInfo.Column("buildingId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("roomId", new TableInfo.Column("roomId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("amountCents", new TableInfo.Column("amountCents", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("expenseDate", new TableInfo.Column("expenseDate", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("description", new TableInfo.Column("description", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseRecords.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysExpenseRecords = new HashSet<TableInfo.ForeignKey>(2);
        _foreignKeysExpenseRecords.add(new TableInfo.ForeignKey("buildings", "SET NULL", "NO ACTION", Arrays.asList("buildingId"), Arrays.asList("id")));
        _foreignKeysExpenseRecords.add(new TableInfo.ForeignKey("rooms", "SET NULL", "NO ACTION", Arrays.asList("roomId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesExpenseRecords = new HashSet<TableInfo.Index>(4);
        _indicesExpenseRecords.add(new TableInfo.Index("index_expense_records_buildingId", false, Arrays.asList("buildingId"), Arrays.asList("ASC")));
        _indicesExpenseRecords.add(new TableInfo.Index("index_expense_records_roomId", false, Arrays.asList("roomId"), Arrays.asList("ASC")));
        _indicesExpenseRecords.add(new TableInfo.Index("index_expense_records_expenseDate", false, Arrays.asList("expenseDate"), Arrays.asList("ASC")));
        _indicesExpenseRecords.add(new TableInfo.Index("index_expense_records_category", false, Arrays.asList("category"), Arrays.asList("ASC")));
        final TableInfo _infoExpenseRecords = new TableInfo("expense_records", _columnsExpenseRecords, _foreignKeysExpenseRecords, _indicesExpenseRecords);
        final TableInfo _existingExpenseRecords = TableInfo.read(db, "expense_records");
        if (!_infoExpenseRecords.equals(_existingExpenseRecords)) {
          return new RoomOpenHelper.ValidationResult(false, "expense_records(com.aptledger.app.data.db.entity.ExpenseRecordEntity).\n"
                  + " Expected:\n" + _infoExpenseRecords + "\n"
                  + " Found:\n" + _existingExpenseRecords);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "301343c709cbcf85391654da594306f9", "15babaf3164775138100b8530419c02f");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "buildings","rooms","leases","meter_readings","bills","payment_records","expense_records");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `meter_readings`");
      _db.execSQL("DELETE FROM `payment_records`");
      _db.execSQL("DELETE FROM `bills`");
      _db.execSQL("DELETE FROM `leases`");
      _db.execSQL("DELETE FROM `rooms`");
      _db.execSQL("DELETE FROM `buildings`");
      _db.execSQL("DELETE FROM `expense_records`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(BuildingDao.class, BuildingDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(RoomDao.class, RoomDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(LeaseDao.class, LeaseDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(MeterReadingDao.class, MeterReadingDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(BillDao.class, BillDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(PaymentRecordDao.class, PaymentRecordDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ExpenseRecordDao.class, ExpenseRecordDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public BuildingDao buildingDao() {
    if (_buildingDao != null) {
      return _buildingDao;
    } else {
      synchronized(this) {
        if(_buildingDao == null) {
          _buildingDao = new BuildingDao_Impl(this);
        }
        return _buildingDao;
      }
    }
  }

  @Override
  public RoomDao roomDao() {
    if (_roomDao != null) {
      return _roomDao;
    } else {
      synchronized(this) {
        if(_roomDao == null) {
          _roomDao = new RoomDao_Impl(this);
        }
        return _roomDao;
      }
    }
  }

  @Override
  public LeaseDao leaseDao() {
    if (_leaseDao != null) {
      return _leaseDao;
    } else {
      synchronized(this) {
        if(_leaseDao == null) {
          _leaseDao = new LeaseDao_Impl(this);
        }
        return _leaseDao;
      }
    }
  }

  @Override
  public MeterReadingDao meterReadingDao() {
    if (_meterReadingDao != null) {
      return _meterReadingDao;
    } else {
      synchronized(this) {
        if(_meterReadingDao == null) {
          _meterReadingDao = new MeterReadingDao_Impl(this);
        }
        return _meterReadingDao;
      }
    }
  }

  @Override
  public BillDao billDao() {
    if (_billDao != null) {
      return _billDao;
    } else {
      synchronized(this) {
        if(_billDao == null) {
          _billDao = new BillDao_Impl(this);
        }
        return _billDao;
      }
    }
  }

  @Override
  public PaymentRecordDao paymentRecordDao() {
    if (_paymentRecordDao != null) {
      return _paymentRecordDao;
    } else {
      synchronized(this) {
        if(_paymentRecordDao == null) {
          _paymentRecordDao = new PaymentRecordDao_Impl(this);
        }
        return _paymentRecordDao;
      }
    }
  }

  @Override
  public ExpenseRecordDao expenseRecordDao() {
    if (_expenseRecordDao != null) {
      return _expenseRecordDao;
    } else {
      synchronized(this) {
        if(_expenseRecordDao == null) {
          _expenseRecordDao = new ExpenseRecordDao_Impl(this);
        }
        return _expenseRecordDao;
      }
    }
  }
}
