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
import com.aptledger.app.data.db.entity.MeterReadingEntity;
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
public final class MeterReadingDao_Impl implements MeterReadingDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<MeterReadingEntity> __insertionAdapterOfMeterReadingEntity;

  private final EntityDeletionOrUpdateAdapter<MeterReadingEntity> __updateAdapterOfMeterReadingEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public MeterReadingDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfMeterReadingEntity = new EntityInsertionAdapter<MeterReadingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `meter_readings` (`id`,`roomId`,`leaseId`,`billingMonth`,`prevWaterHundredths`,`currWaterHundredths`,`waterUsageHundredths`,`waterUnitPriceCents`,`waterFeeCents`,`prevElectricityHundredths`,`currElectricityHundredths`,`electricityUsageHundredths`,`electricityUnitPriceCents`,`electricityFeeCents`,`isWaterMeterReset`,`isElectricityMeterReset`,`recordedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final MeterReadingEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getRoomId());
        statement.bindLong(3, entity.getLeaseId());
        statement.bindString(4, entity.getBillingMonth());
        statement.bindLong(5, entity.getPrevWaterHundredths());
        statement.bindLong(6, entity.getCurrWaterHundredths());
        statement.bindLong(7, entity.getWaterUsageHundredths());
        statement.bindLong(8, entity.getWaterUnitPriceCents());
        statement.bindLong(9, entity.getWaterFeeCents());
        statement.bindLong(10, entity.getPrevElectricityHundredths());
        statement.bindLong(11, entity.getCurrElectricityHundredths());
        statement.bindLong(12, entity.getElectricityUsageHundredths());
        statement.bindLong(13, entity.getElectricityUnitPriceCents());
        statement.bindLong(14, entity.getElectricityFeeCents());
        final int _tmp = entity.isWaterMeterReset() ? 1 : 0;
        statement.bindLong(15, _tmp);
        final int _tmp_1 = entity.isElectricityMeterReset() ? 1 : 0;
        statement.bindLong(16, _tmp_1);
        statement.bindLong(17, entity.getRecordedAt());
      }
    };
    this.__updateAdapterOfMeterReadingEntity = new EntityDeletionOrUpdateAdapter<MeterReadingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `meter_readings` SET `id` = ?,`roomId` = ?,`leaseId` = ?,`billingMonth` = ?,`prevWaterHundredths` = ?,`currWaterHundredths` = ?,`waterUsageHundredths` = ?,`waterUnitPriceCents` = ?,`waterFeeCents` = ?,`prevElectricityHundredths` = ?,`currElectricityHundredths` = ?,`electricityUsageHundredths` = ?,`electricityUnitPriceCents` = ?,`electricityFeeCents` = ?,`isWaterMeterReset` = ?,`isElectricityMeterReset` = ?,`recordedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final MeterReadingEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getRoomId());
        statement.bindLong(3, entity.getLeaseId());
        statement.bindString(4, entity.getBillingMonth());
        statement.bindLong(5, entity.getPrevWaterHundredths());
        statement.bindLong(6, entity.getCurrWaterHundredths());
        statement.bindLong(7, entity.getWaterUsageHundredths());
        statement.bindLong(8, entity.getWaterUnitPriceCents());
        statement.bindLong(9, entity.getWaterFeeCents());
        statement.bindLong(10, entity.getPrevElectricityHundredths());
        statement.bindLong(11, entity.getCurrElectricityHundredths());
        statement.bindLong(12, entity.getElectricityUsageHundredths());
        statement.bindLong(13, entity.getElectricityUnitPriceCents());
        statement.bindLong(14, entity.getElectricityFeeCents());
        final int _tmp = entity.isWaterMeterReset() ? 1 : 0;
        statement.bindLong(15, _tmp);
        final int _tmp_1 = entity.isElectricityMeterReset() ? 1 : 0;
        statement.bindLong(16, _tmp_1);
        statement.bindLong(17, entity.getRecordedAt());
        statement.bindLong(18, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM meter_readings";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final MeterReadingEntity reading,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfMeterReadingEntity.insertAndReturnId(reading);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<MeterReadingEntity> readings,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfMeterReadingEntity.insert(readings);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final MeterReadingEntity reading,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfMeterReadingEntity.handle(reading);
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
  public Flow<List<MeterReadingEntity>> observeAll() {
    final String _sql = "SELECT * FROM meter_readings ORDER BY billingMonth DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"meter_readings"}, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Flow<List<MeterReadingEntity>> observeByMonth(final String billingMonth) {
    final String _sql = "SELECT * FROM meter_readings WHERE billingMonth = ? ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, billingMonth);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"meter_readings"}, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Flow<List<MeterReadingEntity>> observeByRoomId(final long roomId) {
    final String _sql = "SELECT * FROM meter_readings WHERE roomId = ? ORDER BY billingMonth DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, roomId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"meter_readings"}, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Object getAll(final Continuation<? super List<MeterReadingEntity>> $completion) {
    final String _sql = "SELECT * FROM meter_readings ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Object getById(final long id, final Continuation<? super MeterReadingEntity> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<MeterReadingEntity>() {
      @Override
      @Nullable
      public MeterReadingEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final MeterReadingEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _result = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
      final Continuation<? super MeterReadingEntity> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE leaseId = ? AND billingMonth = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<MeterReadingEntity>() {
      @Override
      @Nullable
      public MeterReadingEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final MeterReadingEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _result = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Object getLatestBeforeMonth(final long leaseId, final String billingMonth,
      final Continuation<? super MeterReadingEntity> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE leaseId = ? AND billingMonth < ? ORDER BY billingMonth DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<MeterReadingEntity>() {
      @Override
      @Nullable
      public MeterReadingEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final MeterReadingEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _result = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Object getAfterMonth(final long leaseId, final String billingMonth,
      final Continuation<? super List<MeterReadingEntity>> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE leaseId = ? AND billingMonth > ? ORDER BY billingMonth ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Object getLatestUpToMonth(final long leaseId, final String maxBillingMonth,
      final Continuation<? super MeterReadingEntity> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE leaseId = ? AND billingMonth <= ? ORDER BY billingMonth DESC, id DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    _argIndex = 2;
    _statement.bindString(_argIndex, maxBillingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<MeterReadingEntity>() {
      @Override
      @Nullable
      public MeterReadingEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final MeterReadingEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _result = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
  public Object getLatestForLease(final long leaseId,
      final Continuation<? super MeterReadingEntity> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE leaseId = ? ORDER BY billingMonth DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<MeterReadingEntity>() {
      @Override
      @Nullable
      public MeterReadingEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final MeterReadingEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _result = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
      final Continuation<? super List<MeterReadingEntity>> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE billingMonth = ? ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, billingMonth);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
      final Continuation<? super List<MeterReadingEntity>> $completion) {
    final String _sql = "SELECT * FROM meter_readings WHERE leaseId = ? ORDER BY billingMonth DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<MeterReadingEntity>>() {
      @Override
      @NonNull
      public List<MeterReadingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfBillingMonth = CursorUtil.getColumnIndexOrThrow(_cursor, "billingMonth");
          final int _cursorIndexOfPrevWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevWaterHundredths");
          final int _cursorIndexOfCurrWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currWaterHundredths");
          final int _cursorIndexOfWaterUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUsageHundredths");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterFeeCents");
          final int _cursorIndexOfPrevElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "prevElectricityHundredths");
          final int _cursorIndexOfCurrElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "currElectricityHundredths");
          final int _cursorIndexOfElectricityUsageHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUsageHundredths");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityFeeCents");
          final int _cursorIndexOfIsWaterMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isWaterMeterReset");
          final int _cursorIndexOfIsElectricityMeterReset = CursorUtil.getColumnIndexOrThrow(_cursor, "isElectricityMeterReset");
          final int _cursorIndexOfRecordedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "recordedAt");
          final List<MeterReadingEntity> _result = new ArrayList<MeterReadingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final MeterReadingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final String _tmpBillingMonth;
            _tmpBillingMonth = _cursor.getString(_cursorIndexOfBillingMonth);
            final long _tmpPrevWaterHundredths;
            _tmpPrevWaterHundredths = _cursor.getLong(_cursorIndexOfPrevWaterHundredths);
            final long _tmpCurrWaterHundredths;
            _tmpCurrWaterHundredths = _cursor.getLong(_cursorIndexOfCurrWaterHundredths);
            final long _tmpWaterUsageHundredths;
            _tmpWaterUsageHundredths = _cursor.getLong(_cursorIndexOfWaterUsageHundredths);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpWaterFeeCents;
            _tmpWaterFeeCents = _cursor.getLong(_cursorIndexOfWaterFeeCents);
            final long _tmpPrevElectricityHundredths;
            _tmpPrevElectricityHundredths = _cursor.getLong(_cursorIndexOfPrevElectricityHundredths);
            final long _tmpCurrElectricityHundredths;
            _tmpCurrElectricityHundredths = _cursor.getLong(_cursorIndexOfCurrElectricityHundredths);
            final long _tmpElectricityUsageHundredths;
            _tmpElectricityUsageHundredths = _cursor.getLong(_cursorIndexOfElectricityUsageHundredths);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpElectricityFeeCents;
            _tmpElectricityFeeCents = _cursor.getLong(_cursorIndexOfElectricityFeeCents);
            final boolean _tmpIsWaterMeterReset;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsWaterMeterReset);
            _tmpIsWaterMeterReset = _tmp != 0;
            final boolean _tmpIsElectricityMeterReset;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsElectricityMeterReset);
            _tmpIsElectricityMeterReset = _tmp_1 != 0;
            final long _tmpRecordedAt;
            _tmpRecordedAt = _cursor.getLong(_cursorIndexOfRecordedAt);
            _item = new MeterReadingEntity(_tmpId,_tmpRoomId,_tmpLeaseId,_tmpBillingMonth,_tmpPrevWaterHundredths,_tmpCurrWaterHundredths,_tmpWaterUsageHundredths,_tmpWaterUnitPriceCents,_tmpWaterFeeCents,_tmpPrevElectricityHundredths,_tmpCurrElectricityHundredths,_tmpElectricityUsageHundredths,_tmpElectricityUnitPriceCents,_tmpElectricityFeeCents,_tmpIsWaterMeterReset,_tmpIsElectricityMeterReset,_tmpRecordedAt);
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
    final String _sql = "SELECT COUNT(*) FROM meter_readings WHERE roomId = ?";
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
