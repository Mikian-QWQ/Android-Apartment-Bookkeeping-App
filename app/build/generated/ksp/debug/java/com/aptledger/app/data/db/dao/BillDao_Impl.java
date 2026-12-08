package com.aptledger.app.data.db.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.aptledger.app.data.db.Converters;
import com.aptledger.app.data.db.entity.BillEntity;
import com.aptledger.app.domain.model.BillStatus;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class BillDao_Impl implements BillDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<BillEntity> __insertionAdapterOfBillEntity;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<BillEntity> __updateAdapterOfBillEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public BillDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfBillEntity = new EntityInsertionAdapter<BillEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `bills` (`id`,`leaseId`,`roomId`,`buildingId`,`billingMonth`,`dueDate`,`rentCents`,`waterCents`,`electricityCents`,`fixedMiscCents`,`fixedMiscBreakdownJson`,`otherAdjustmentCents`,`totalAmountCents`,`paidAmountCents`,`status`,`notes`,`createdAt`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BillEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getLeaseId());
        statement.bindLong(3, entity.getRoomId());
        statement.bindLong(4, entity.getBuildingId());
        statement.bindString(5, entity.getBillingMonth());
        statement.bindString(6, entity.getDueDate());
        statement.bindLong(7, entity.getRentCents());
        statement.bindLong(8, entity.getWaterCents());
        statement.bindLong(9, entity.getElectricityCents());
        statement.bindLong(10, entity.getFixedMiscCents());
        statement.bindString(11, entity.getFixedMiscBreakdownJson());
        statement.bindLong(12, entity.getOtherAdjustmentCents());
        statement.bindLong(13, entity.getTotalAmountCents());
        statement.bindLong(14, entity.getPaidAmountCents());
        final String _tmp = __converters.fromBillStatus(entity.getStatus());
        statement.bindString(15, _tmp);
        statement.bindString(16, entity.getNotes());
        statement.bindLong(17, entity.getCreatedAt());
        statement.bindLong(18, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfBillEntity = new EntityDeletionOrUpdateAdapter<BillEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `bills` SET `id` = ?,`leaseId` = ?,`roomId` = ?,`buildingId` = ?,`billingMonth` = ?,`dueDate` = ?,`rentCents` = ?,`waterCents` = ?,`electricityCents` = ?,`fixedMiscCents` = ?,`fixedMiscBreakdownJson` = ?,`otherAdjustmentCents` = ?,`totalAmountCents` = ?,`paidAmountCents` = ?,`status` = ?,`notes` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BillEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getLeaseId());
        statement.bindLong(3, entity.getRoomId());
        statement.bindLong(4, entity.getBuildingId());
        statement.bindString(5, entity.getBillingMonth());
        statement.bindString(6, entity.getDueDate());
        statement.bindLong(7, entity.getRentCents());
        statement.bindLong(8, entity.getWaterCents());
        statement.bindLong(9, entity.getElectricityCents());
        statement.bindLong(10, entity.getFixedMiscCents());
        statement.bindString(11, entity.getFixedMiscBreakdownJson());
        statement.bindLong(12, entity.getOtherAdjustmentCents());
        statement.bindLong(13, entity.getTotalAmountCents());
        statement.bindLong(14, entity.getPaidAmountCents());
        final String _tmp = __converters.fromBillStatus(entity.getStatus());
        statement.bindString(15, _tmp);
        statement.bindString(16, entity.getNotes());
        statement.bindLong(17, entity.getCreatedAt());
        statement.bindLong(18, entity.getUpdatedAt());
        statement.bindLong(19, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM bills";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final BillEntity bill, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfBillEntity.insertAndReturnId(bill);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<BillEntity> bills,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfBillEntity.insert(bills);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final BillEntity bill, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfBillEntity.handle(bill);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAll.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<BillEntity>> observeAll() {
    final String _sql = "SELECT * FROM bills ORDER BY billingMonth DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"bills"}, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<BillEntity>> observeByMonth(final String billingMonth) {
    final String _sql = "SELECT * FROM bills WHERE billingMonth = ? ORDER BY id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, billingMonth);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"bills"}, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<BillEntity>> observeByRoomId(final long roomId) {
    final String _sql = "SELECT * FROM bills WHERE roomId = ? ORDER BY billingMonth DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, roomId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"bills"}, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAll(final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final long id, final Continuation<? super BillEntity> $completion) {
    final String _sql = "SELECT * FROM bills WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<BillEntity>() {
      @Override
      @Nullable
      public BillEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final BillEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getByLeaseAndMonth(final long leaseId, final String billingMonth,
      final Continuation<? super BillEntity> $completion) {
    final String _sql = "SELECT * FROM bills WHERE leaseId = ? AND billingMonth = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<BillEntity>() {
      @Override
      @Nullable
      public BillEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final BillEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getByMonth(final String billingMonth,
      final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills WHERE billingMonth = ? ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getByLeaseId(final long leaseId,
      final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills WHERE leaseId = ? ORDER BY billingMonth DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getUnpaidOrPartialByLeaseId(final long leaseId,
      final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills WHERE leaseId = ? AND status != 'PAID' ORDER BY billingMonth ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getUnpaidOrPartialUpToMonthByLeaseId(final long leaseId,
      final String maxBillingMonth, final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills WHERE leaseId = ? AND status != 'PAID' AND billingMonth <= ? ORDER BY billingMonth ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, maxBillingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAfterMonthByLeaseId(final long leaseId, final String billingMonth,
      final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills WHERE leaseId = ? AND billingMonth > ? ORDER BY billingMonth ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAllUnpaidOrPartial(final Continuation<? super List<BillEntity>> $completion) {
    final String _sql = "SELECT * FROM bills WHERE status != 'PAID' ORDER BY dueDate ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BillEntity>>() {
      @Override
      @NonNull
      public List<BillEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "rentCents");
          final int _cursorIndexOfWaterCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterCents");
          final int _cursorIndexOfElectricityCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityCents");
          final int _cursorIndexOfFixedMiscCents = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscCents");
          final int _cursorIndexOfFixedMiscBreakdownJson = CursorUtil.getColumnIndexOrThrow(_cursor, "fixedMiscBreakdownJson");
          final int _cursorIndexOfOtherAdjustmentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherAdjustmentCents");
          final int _cursorIndexOfTotalAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "totalAmountCents");
          final int _cursorIndexOfPaidAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmountCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<BillEntity> _result = new ArrayList<BillEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BillEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final String _tmpDueDate;
            _tmpDueDate = _cursor.getString(_cursorIndexOfDueDate);
            final long _tmpRentCents;
            _tmpRentCents = _cursor.getLong(_cursorIndexOfRentCents);
            final long _tmpWaterCents;
            _tmpWaterCents = _cursor.getLong(_cursorIndexOfWaterCents);
            final long _tmpElectricityCents;
            _tmpElectricityCents = _cursor.getLong(_cursorIndexOfElectricityCents);
            final long _tmpFixedMiscCents;
            _tmpFixedMiscCents = _cursor.getLong(_cursorIndexOfFixedMiscCents);
            final String _tmpFixedMiscBreakdownJson;
            _tmpFixedMiscBreakdownJson = _cursor.getString(_cursorIndexOfFixedMiscBreakdownJson);
            final long _tmpOtherAdjustmentCents;
            _tmpOtherAdjustmentCents = _cursor.getLong(_cursorIndexOfOtherAdjustmentCents);
            final long _tmpTotalAmountCents;
            _tmpTotalAmountCents = _cursor.getLong(_cursorIndexOfTotalAmountCents);
            final long _tmpPaidAmountCents;
            _tmpPaidAmountCents = _cursor.getLong(_cursorIndexOfPaidAmountCents);
            final BillStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toBillStatus(_tmp);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new BillEntity(_tmpId,_tmpLeaseId,_tmpRoomId,_tmpBuildingId,_tmpBillingMonth,_tmpDueDate,_tmpRentCents,_tmpWaterCents,_tmpElectricityCents,_tmpFixedMiscCents,_tmpFixedMiscBreakdownJson,_tmpOtherAdjustmentCents,_tmpTotalAmountCents,_tmpPaidAmountCents,_tmpStatus,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object countByRoomId(final long roomId, final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM bills WHERE roomId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, roomId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object countByBuildingId(final long buildingId,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM bills WHERE buildingId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, buildingId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
