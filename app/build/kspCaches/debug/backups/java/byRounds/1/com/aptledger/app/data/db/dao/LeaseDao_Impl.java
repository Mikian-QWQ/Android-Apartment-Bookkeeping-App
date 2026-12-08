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
import com.aptledger.app.data.db.entity.LeaseEntity;
import com.aptledger.app.domain.model.LeaseStatus;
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
public final class LeaseDao_Impl implements LeaseDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<LeaseEntity> __insertionAdapterOfLeaseEntity;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<LeaseEntity> __updateAdapterOfLeaseEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public LeaseDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfLeaseEntity = new EntityInsertionAdapter<LeaseEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `leases` (`id`,`roomId`,`tenantName`,`tenantPhone`,`startDate`,`endDate`,`paymentCycleMonths`,`monthlyRentDay`,`initialWaterHundredths`,`initialElectricityHundredths`,`monthlyRentCents`,`depositCents`,`status`,`checkoutDate`,`checkoutWaterHundredths`,`checkoutElectricityHundredths`,`checkoutWaterFeeCents`,`checkoutElectricityFeeCents`,`checkoutUnpaidBillsCents`,`checkoutDeductionCents`,`checkoutDeductionNotes`,`depositRefundCents`,`createdAt`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final LeaseEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getRoomId());
        statement.bindString(3, entity.getTenantName());
        statement.bindString(4, entity.getTenantPhone());
        statement.bindString(5, entity.getStartDate());
        statement.bindString(6, entity.getEndDate());
        statement.bindLong(7, entity.getPaymentCycleMonths());
        statement.bindLong(8, entity.getMonthlyRentDay());
        statement.bindLong(9, entity.getInitialWaterHundredths());
        statement.bindLong(10, entity.getInitialElectricityHundredths());
        statement.bindLong(11, entity.getMonthlyRentCents());
        statement.bindLong(12, entity.getDepositCents());
        final String _tmp = __converters.fromLeaseStatus(entity.getStatus());
        statement.bindString(13, _tmp);
        if (entity.getCheckoutDate() == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.getCheckoutDate());
        }
        if (entity.getCheckoutWaterHundredths() == null) {
          statement.bindNull(15);
        } else {
          statement.bindLong(15, entity.getCheckoutWaterHundredths());
        }
        if (entity.getCheckoutElectricityHundredths() == null) {
          statement.bindNull(16);
        } else {
          statement.bindLong(16, entity.getCheckoutElectricityHundredths());
        }
        if (entity.getCheckoutWaterFeeCents() == null) {
          statement.bindNull(17);
        } else {
          statement.bindLong(17, entity.getCheckoutWaterFeeCents());
        }
        if (entity.getCheckoutElectricityFeeCents() == null) {
          statement.bindNull(18);
        } else {
          statement.bindLong(18, entity.getCheckoutElectricityFeeCents());
        }
        if (entity.getCheckoutUnpaidBillsCents() == null) {
          statement.bindNull(19);
        } else {
          statement.bindLong(19, entity.getCheckoutUnpaidBillsCents());
        }
        if (entity.getCheckoutDeductionCents() == null) {
          statement.bindNull(20);
        } else {
          statement.bindLong(20, entity.getCheckoutDeductionCents());
        }
        if (entity.getCheckoutDeductionNotes() == null) {
          statement.bindNull(21);
        } else {
          statement.bindString(21, entity.getCheckoutDeductionNotes());
        }
        if (entity.getDepositRefundCents() == null) {
          statement.bindNull(22);
        } else {
          statement.bindLong(22, entity.getDepositRefundCents());
        }
        statement.bindLong(23, entity.getCreatedAt());
        statement.bindLong(24, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfLeaseEntity = new EntityDeletionOrUpdateAdapter<LeaseEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `leases` SET `id` = ?,`roomId` = ?,`tenantName` = ?,`tenantPhone` = ?,`startDate` = ?,`endDate` = ?,`paymentCycleMonths` = ?,`monthlyRentDay` = ?,`initialWaterHundredths` = ?,`initialElectricityHundredths` = ?,`monthlyRentCents` = ?,`depositCents` = ?,`status` = ?,`checkoutDate` = ?,`checkoutWaterHundredths` = ?,`checkoutElectricityHundredths` = ?,`checkoutWaterFeeCents` = ?,`checkoutElectricityFeeCents` = ?,`checkoutUnpaidBillsCents` = ?,`checkoutDeductionCents` = ?,`checkoutDeductionNotes` = ?,`depositRefundCents` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final LeaseEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getRoomId());
        statement.bindString(3, entity.getTenantName());
        statement.bindString(4, entity.getTenantPhone());
        statement.bindString(5, entity.getStartDate());
        statement.bindString(6, entity.getEndDate());
        statement.bindLong(7, entity.getPaymentCycleMonths());
        statement.bindLong(8, entity.getMonthlyRentDay());
        statement.bindLong(9, entity.getInitialWaterHundredths());
        statement.bindLong(10, entity.getInitialElectricityHundredths());
        statement.bindLong(11, entity.getMonthlyRentCents());
        statement.bindLong(12, entity.getDepositCents());
        final String _tmp = __converters.fromLeaseStatus(entity.getStatus());
        statement.bindString(13, _tmp);
        if (entity.getCheckoutDate() == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.getCheckoutDate());
        }
        if (entity.getCheckoutWaterHundredths() == null) {
          statement.bindNull(15);
        } else {
          statement.bindLong(15, entity.getCheckoutWaterHundredths());
        }
        if (entity.getCheckoutElectricityHundredths() == null) {
          statement.bindNull(16);
        } else {
          statement.bindLong(16, entity.getCheckoutElectricityHundredths());
        }
        if (entity.getCheckoutWaterFeeCents() == null) {
          statement.bindNull(17);
        } else {
          statement.bindLong(17, entity.getCheckoutWaterFeeCents());
        }
        if (entity.getCheckoutElectricityFeeCents() == null) {
          statement.bindNull(18);
        } else {
          statement.bindLong(18, entity.getCheckoutElectricityFeeCents());
        }
        if (entity.getCheckoutUnpaidBillsCents() == null) {
          statement.bindNull(19);
        } else {
          statement.bindLong(19, entity.getCheckoutUnpaidBillsCents());
        }
        if (entity.getCheckoutDeductionCents() == null) {
          statement.bindNull(20);
        } else {
          statement.bindLong(20, entity.getCheckoutDeductionCents());
        }
        if (entity.getCheckoutDeductionNotes() == null) {
          statement.bindNull(21);
        } else {
          statement.bindString(21, entity.getCheckoutDeductionNotes());
        }
        if (entity.getDepositRefundCents() == null) {
          statement.bindNull(22);
        } else {
          statement.bindLong(22, entity.getDepositRefundCents());
        }
        statement.bindLong(23, entity.getCreatedAt());
        statement.bindLong(24, entity.getUpdatedAt());
        statement.bindLong(25, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM leases";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final LeaseEntity lease, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfLeaseEntity.insertAndReturnId(lease);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<LeaseEntity> leases,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfLeaseEntity.insert(leases);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final LeaseEntity lease, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfLeaseEntity.handle(lease);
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
  public Flow<List<LeaseEntity>> observeAll() {
    final String _sql = "SELECT * FROM leases ORDER BY createdAt DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"leases"}, new Callable<List<LeaseEntity>>() {
      @Override
      @NonNull
      public List<LeaseEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<LeaseEntity> _result = new ArrayList<LeaseEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LeaseEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Flow<List<LeaseEntity>> observeActiveLeases() {
    final String _sql = "SELECT * FROM leases WHERE status = 'ACTIVE' ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"leases"}, new Callable<List<LeaseEntity>>() {
      @Override
      @NonNull
      public List<LeaseEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<LeaseEntity> _result = new ArrayList<LeaseEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LeaseEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Flow<List<LeaseEntity>> observeByRoomId(final long roomId) {
    final String _sql = "SELECT * FROM leases WHERE roomId = ? ORDER BY startDate DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, roomId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"leases"}, new Callable<List<LeaseEntity>>() {
      @Override
      @NonNull
      public List<LeaseEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<LeaseEntity> _result = new ArrayList<LeaseEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LeaseEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getAll(final Continuation<? super List<LeaseEntity>> $completion) {
    final String _sql = "SELECT * FROM leases ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<LeaseEntity>>() {
      @Override
      @NonNull
      public List<LeaseEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<LeaseEntity> _result = new ArrayList<LeaseEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LeaseEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getById(final long id, final Continuation<? super LeaseEntity> $completion) {
    final String _sql = "SELECT * FROM leases WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<LeaseEntity>() {
      @Override
      @Nullable
      public LeaseEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final LeaseEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getActiveLeaseByRoomId(final long roomId,
      final Continuation<? super LeaseEntity> $completion) {
    final String _sql = "SELECT * FROM leases WHERE roomId = ? AND status = 'ACTIVE' LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, roomId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<LeaseEntity>() {
      @Override
      @Nullable
      public LeaseEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final LeaseEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getActiveLeases(final Continuation<? super List<LeaseEntity>> $completion) {
    final String _sql = "SELECT * FROM leases WHERE status = 'ACTIVE' ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<LeaseEntity>>() {
      @Override
      @NonNull
      public List<LeaseEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<LeaseEntity> _result = new ArrayList<LeaseEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LeaseEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getByRoomId(final long roomId,
      final Continuation<? super List<LeaseEntity>> $completion) {
    final String _sql = "SELECT * FROM leases WHERE roomId = ? ORDER BY startDate DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, roomId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<LeaseEntity>>() {
      @Override
      @NonNull
      public List<LeaseEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfRoomId = CursorUtil.getColumnIndexOrThrow(_cursor, "roomId");
          final int _cursorIndexOfTenantName = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantName");
          final int _cursorIndexOfTenantPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "tenantPhone");
          final int _cursorIndexOfStartDate = CursorUtil.getColumnIndexOrThrow(_cursor, "startDate");
          final int _cursorIndexOfEndDate = CursorUtil.getColumnIndexOrThrow(_cursor, "endDate");
          final int _cursorIndexOfPaymentCycleMonths = CursorUtil.getColumnIndexOrThrow(_cursor, "paymentCycleMonths");
          final int _cursorIndexOfMonthlyRentDay = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentDay");
          final int _cursorIndexOfInitialWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialWaterHundredths");
          final int _cursorIndexOfInitialElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "initialElectricityHundredths");
          final int _cursorIndexOfMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "monthlyRentCents");
          final int _cursorIndexOfDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositCents");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCheckoutDate = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDate");
          final int _cursorIndexOfCheckoutWaterHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterHundredths");
          final int _cursorIndexOfCheckoutElectricityHundredths = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityHundredths");
          final int _cursorIndexOfCheckoutWaterFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutWaterFeeCents");
          final int _cursorIndexOfCheckoutElectricityFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutElectricityFeeCents");
          final int _cursorIndexOfCheckoutUnpaidBillsCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutUnpaidBillsCents");
          final int _cursorIndexOfCheckoutDeductionCents = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionCents");
          final int _cursorIndexOfCheckoutDeductionNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "checkoutDeductionNotes");
          final int _cursorIndexOfDepositRefundCents = CursorUtil.getColumnIndexOrThrow(_cursor, "depositRefundCents");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<LeaseEntity> _result = new ArrayList<LeaseEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LeaseEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpRoomId;
            _tmpRoomId = _cursor.getLong(_cursorIndexOfRoomId);
            final String _tmpTenantName;
            _tmpTenantName = _cursor.getString(_cursorIndexOfTenantName);
            final String _tmpTenantPhone;
            _tmpTenantPhone = _cursor.getString(_cursorIndexOfTenantPhone);
            final String _tmpStartDate;
            _tmpStartDate = _cursor.getString(_cursorIndexOfStartDate);
            final String _tmpEndDate;
            _tmpEndDate = _cursor.getString(_cursorIndexOfEndDate);
            final int _tmpPaymentCycleMonths;
            _tmpPaymentCycleMonths = _cursor.getInt(_cursorIndexOfPaymentCycleMonths);
            final int _tmpMonthlyRentDay;
            _tmpMonthlyRentDay = _cursor.getInt(_cursorIndexOfMonthlyRentDay);
            final long _tmpInitialWaterHundredths;
            _tmpInitialWaterHundredths = _cursor.getLong(_cursorIndexOfInitialWaterHundredths);
            final long _tmpInitialElectricityHundredths;
            _tmpInitialElectricityHundredths = _cursor.getLong(_cursorIndexOfInitialElectricityHundredths);
            final long _tmpMonthlyRentCents;
            _tmpMonthlyRentCents = _cursor.getLong(_cursorIndexOfMonthlyRentCents);
            final long _tmpDepositCents;
            _tmpDepositCents = _cursor.getLong(_cursorIndexOfDepositCents);
            final LeaseStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.toLeaseStatus(_tmp);
            final String _tmpCheckoutDate;
            if (_cursor.isNull(_cursorIndexOfCheckoutDate)) {
              _tmpCheckoutDate = null;
            } else {
              _tmpCheckoutDate = _cursor.getString(_cursorIndexOfCheckoutDate);
            }
            final Long _tmpCheckoutWaterHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterHundredths)) {
              _tmpCheckoutWaterHundredths = null;
            } else {
              _tmpCheckoutWaterHundredths = _cursor.getLong(_cursorIndexOfCheckoutWaterHundredths);
            }
            final Long _tmpCheckoutElectricityHundredths;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityHundredths)) {
              _tmpCheckoutElectricityHundredths = null;
            } else {
              _tmpCheckoutElectricityHundredths = _cursor.getLong(_cursorIndexOfCheckoutElectricityHundredths);
            }
            final Long _tmpCheckoutWaterFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutWaterFeeCents)) {
              _tmpCheckoutWaterFeeCents = null;
            } else {
              _tmpCheckoutWaterFeeCents = _cursor.getLong(_cursorIndexOfCheckoutWaterFeeCents);
            }
            final Long _tmpCheckoutElectricityFeeCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutElectricityFeeCents)) {
              _tmpCheckoutElectricityFeeCents = null;
            } else {
              _tmpCheckoutElectricityFeeCents = _cursor.getLong(_cursorIndexOfCheckoutElectricityFeeCents);
            }
            final Long _tmpCheckoutUnpaidBillsCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutUnpaidBillsCents)) {
              _tmpCheckoutUnpaidBillsCents = null;
            } else {
              _tmpCheckoutUnpaidBillsCents = _cursor.getLong(_cursorIndexOfCheckoutUnpaidBillsCents);
            }
            final Long _tmpCheckoutDeductionCents;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionCents)) {
              _tmpCheckoutDeductionCents = null;
            } else {
              _tmpCheckoutDeductionCents = _cursor.getLong(_cursorIndexOfCheckoutDeductionCents);
            }
            final String _tmpCheckoutDeductionNotes;
            if (_cursor.isNull(_cursorIndexOfCheckoutDeductionNotes)) {
              _tmpCheckoutDeductionNotes = null;
            } else {
              _tmpCheckoutDeductionNotes = _cursor.getString(_cursorIndexOfCheckoutDeductionNotes);
            }
            final Long _tmpDepositRefundCents;
            if (_cursor.isNull(_cursorIndexOfDepositRefundCents)) {
              _tmpDepositRefundCents = null;
            } else {
              _tmpDepositRefundCents = _cursor.getLong(_cursorIndexOfDepositRefundCents);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new LeaseEntity(_tmpId,_tmpRoomId,_tmpTenantName,_tmpTenantPhone,_tmpStartDate,_tmpEndDate,_tmpPaymentCycleMonths,_tmpMonthlyRentDay,_tmpInitialWaterHundredths,_tmpInitialElectricityHundredths,_tmpMonthlyRentCents,_tmpDepositCents,_tmpStatus,_tmpCheckoutDate,_tmpCheckoutWaterHundredths,_tmpCheckoutElectricityHundredths,_tmpCheckoutWaterFeeCents,_tmpCheckoutElectricityFeeCents,_tmpCheckoutUnpaidBillsCents,_tmpCheckoutDeductionCents,_tmpCheckoutDeductionNotes,_tmpDepositRefundCents,_tmpCreatedAt,_tmpUpdatedAt);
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
    final String _sql = "SELECT COUNT(*) FROM leases WHERE roomId = ?";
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
