package com.aptledger.app.data.db.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.aptledger.app.data.db.Converters;
import com.aptledger.app.data.db.entity.PaymentRecordEntity;
import com.aptledger.app.domain.model.PaymentChannel;
import java.lang.Class;
import java.lang.Exception;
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
public final class PaymentRecordDao_Impl implements PaymentRecordDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<PaymentRecordEntity> __insertionAdapterOfPaymentRecordEntity;

  private final Converters __converters = new Converters();

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public PaymentRecordDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfPaymentRecordEntity = new EntityInsertionAdapter<PaymentRecordEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `payment_records` (`id`,`billId`,`leaseId`,`amountCents`,`channel`,`paidAt`,`notes`) VALUES (nullif(?, 0),?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PaymentRecordEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getBillId());
        statement.bindLong(3, entity.getLeaseId());
        statement.bindLong(4, entity.getAmountCents());
        final String _tmp = __converters.fromPaymentChannel(entity.getChannel());
        statement.bindString(5, _tmp);
        statement.bindLong(6, entity.getPaidAt());
        statement.bindString(7, entity.getNotes());
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM payment_records";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final PaymentRecordEntity payment,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfPaymentRecordEntity.insertAndReturnId(payment);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<PaymentRecordEntity> payments,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfPaymentRecordEntity.insert(payments);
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
  public Flow<List<PaymentRecordEntity>> observeAll() {
    final String _sql = "SELECT * FROM payment_records ORDER BY paidAt DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"payment_records"}, new Callable<List<PaymentRecordEntity>>() {
      @Override
      @NonNull
      public List<PaymentRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBillId = CursorUtil.getColumnIndexOrThrow(_cursor, "billId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "amountCents");
          final int _cursorIndexOfChannel = CursorUtil.getColumnIndexOrThrow(_cursor, "channel");
          final int _cursorIndexOfPaidAt = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAt");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<PaymentRecordEntity> _result = new ArrayList<PaymentRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaymentRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBillId;
            _tmpBillId = _cursor.getLong(_cursorIndexOfBillId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpAmountCents;
            _tmpAmountCents = _cursor.getLong(_cursorIndexOfAmountCents);
            final PaymentChannel _tmpChannel;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfChannel);
            _tmpChannel = __converters.toPaymentChannel(_tmp);
            final long _tmpPaidAt;
            _tmpPaidAt = _cursor.getLong(_cursorIndexOfPaidAt);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            _item = new PaymentRecordEntity(_tmpId,_tmpBillId,_tmpLeaseId,_tmpAmountCents,_tmpChannel,_tmpPaidAt,_tmpNotes);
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
  public Flow<List<PaymentRecordEntity>> observeByBillId(final long billId) {
    final String _sql = "SELECT * FROM payment_records WHERE billId = ? ORDER BY paidAt ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, billId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"payment_records"}, new Callable<List<PaymentRecordEntity>>() {
      @Override
      @NonNull
      public List<PaymentRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBillId = CursorUtil.getColumnIndexOrThrow(_cursor, "billId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "amountCents");
          final int _cursorIndexOfChannel = CursorUtil.getColumnIndexOrThrow(_cursor, "channel");
          final int _cursorIndexOfPaidAt = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAt");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<PaymentRecordEntity> _result = new ArrayList<PaymentRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaymentRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBillId;
            _tmpBillId = _cursor.getLong(_cursorIndexOfBillId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpAmountCents;
            _tmpAmountCents = _cursor.getLong(_cursorIndexOfAmountCents);
            final PaymentChannel _tmpChannel;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfChannel);
            _tmpChannel = __converters.toPaymentChannel(_tmp);
            final long _tmpPaidAt;
            _tmpPaidAt = _cursor.getLong(_cursorIndexOfPaidAt);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            _item = new PaymentRecordEntity(_tmpId,_tmpBillId,_tmpLeaseId,_tmpAmountCents,_tmpChannel,_tmpPaidAt,_tmpNotes);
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
  public Object getAll(final Continuation<? super List<PaymentRecordEntity>> $completion) {
    final String _sql = "SELECT * FROM payment_records ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PaymentRecordEntity>>() {
      @Override
      @NonNull
      public List<PaymentRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBillId = CursorUtil.getColumnIndexOrThrow(_cursor, "billId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "amountCents");
          final int _cursorIndexOfChannel = CursorUtil.getColumnIndexOrThrow(_cursor, "channel");
          final int _cursorIndexOfPaidAt = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAt");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<PaymentRecordEntity> _result = new ArrayList<PaymentRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaymentRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBillId;
            _tmpBillId = _cursor.getLong(_cursorIndexOfBillId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpAmountCents;
            _tmpAmountCents = _cursor.getLong(_cursorIndexOfAmountCents);
            final PaymentChannel _tmpChannel;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfChannel);
            _tmpChannel = __converters.toPaymentChannel(_tmp);
            final long _tmpPaidAt;
            _tmpPaidAt = _cursor.getLong(_cursorIndexOfPaidAt);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            _item = new PaymentRecordEntity(_tmpId,_tmpBillId,_tmpLeaseId,_tmpAmountCents,_tmpChannel,_tmpPaidAt,_tmpNotes);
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
  public Object getByBillId(final long billId,
      final Continuation<? super List<PaymentRecordEntity>> $completion) {
    final String _sql = "SELECT * FROM payment_records WHERE billId = ? ORDER BY paidAt ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, billId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PaymentRecordEntity>>() {
      @Override
      @NonNull
      public List<PaymentRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBillId = CursorUtil.getColumnIndexOrThrow(_cursor, "billId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "amountCents");
          final int _cursorIndexOfChannel = CursorUtil.getColumnIndexOrThrow(_cursor, "channel");
          final int _cursorIndexOfPaidAt = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAt");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<PaymentRecordEntity> _result = new ArrayList<PaymentRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaymentRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBillId;
            _tmpBillId = _cursor.getLong(_cursorIndexOfBillId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpAmountCents;
            _tmpAmountCents = _cursor.getLong(_cursorIndexOfAmountCents);
            final PaymentChannel _tmpChannel;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfChannel);
            _tmpChannel = __converters.toPaymentChannel(_tmp);
            final long _tmpPaidAt;
            _tmpPaidAt = _cursor.getLong(_cursorIndexOfPaidAt);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            _item = new PaymentRecordEntity(_tmpId,_tmpBillId,_tmpLeaseId,_tmpAmountCents,_tmpChannel,_tmpPaidAt,_tmpNotes);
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
      final Continuation<? super List<PaymentRecordEntity>> $completion) {
    final String _sql = "SELECT * FROM payment_records WHERE leaseId = ? ORDER BY paidAt ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, leaseId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PaymentRecordEntity>>() {
      @Override
      @NonNull
      public List<PaymentRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBillId = CursorUtil.getColumnIndexOrThrow(_cursor, "billId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "amountCents");
          final int _cursorIndexOfChannel = CursorUtil.getColumnIndexOrThrow(_cursor, "channel");
          final int _cursorIndexOfPaidAt = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAt");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<PaymentRecordEntity> _result = new ArrayList<PaymentRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaymentRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBillId;
            _tmpBillId = _cursor.getLong(_cursorIndexOfBillId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpAmountCents;
            _tmpAmountCents = _cursor.getLong(_cursorIndexOfAmountCents);
            final PaymentChannel _tmpChannel;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfChannel);
            _tmpChannel = __converters.toPaymentChannel(_tmp);
            final long _tmpPaidAt;
            _tmpPaidAt = _cursor.getLong(_cursorIndexOfPaidAt);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            _item = new PaymentRecordEntity(_tmpId,_tmpBillId,_tmpLeaseId,_tmpAmountCents,_tmpChannel,_tmpPaidAt,_tmpNotes);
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
  public Object getByPaidAtRange(final long startMillisInclusive, final long endMillisExclusive,
      final Continuation<? super List<PaymentRecordEntity>> $completion) {
    final String _sql = "SELECT * FROM payment_records WHERE paidAt >= ? AND paidAt < ? ORDER BY paidAt ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, startMillisInclusive);
    _argIndex = 2;
    _statement.bindLong(_argIndex, endMillisExclusive);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PaymentRecordEntity>>() {
      @Override
      @NonNull
      public List<PaymentRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBillId = CursorUtil.getColumnIndexOrThrow(_cursor, "billId");
          final int _cursorIndexOfLeaseId = CursorUtil.getColumnIndexOrThrow(_cursor, "leaseId");
          final int _cursorIndexOfAmountCents = CursorUtil.getColumnIndexOrThrow(_cursor, "amountCents");
          final int _cursorIndexOfChannel = CursorUtil.getColumnIndexOrThrow(_cursor, "channel");
          final int _cursorIndexOfPaidAt = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAt");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final List<PaymentRecordEntity> _result = new ArrayList<PaymentRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaymentRecordEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBillId;
            _tmpBillId = _cursor.getLong(_cursorIndexOfBillId);
            final long _tmpLeaseId;
            _tmpLeaseId = _cursor.getLong(_cursorIndexOfLeaseId);
            final long _tmpAmountCents;
            _tmpAmountCents = _cursor.getLong(_cursorIndexOfAmountCents);
            final PaymentChannel _tmpChannel;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfChannel);
            _tmpChannel = __converters.toPaymentChannel(_tmp);
            final long _tmpPaidAt;
            _tmpPaidAt = _cursor.getLong(_cursorIndexOfPaidAt);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            _item = new PaymentRecordEntity(_tmpId,_tmpBillId,_tmpLeaseId,_tmpAmountCents,_tmpChannel,_tmpPaidAt,_tmpNotes);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
