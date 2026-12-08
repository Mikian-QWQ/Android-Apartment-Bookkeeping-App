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
import com.aptledger.app.data.db.entity.RoomEntity;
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
public final class RoomDao_Impl implements RoomDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<RoomEntity> __insertionAdapterOfRoomEntity;

  private final EntityDeletionOrUpdateAdapter<RoomEntity> __updateAdapterOfRoomEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public RoomDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfRoomEntity = new EntityInsertionAdapter<RoomEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `rooms` (`id`,`buildingId`,`roomNumber`,`floor`,`standardMonthlyRentCents`,`defaultDepositCents`,`waterUnitPriceCents`,`electricityUnitPriceCents`,`internetFeeCents`,`trashFeeCents`,`propertyFeeCents`,`sharedFeeCents`,`otherFixedFeeCents`,`notes`,`createdAt`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final RoomEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getBuildingId());
        statement.bindString(3, entity.getRoomNumber());
        statement.bindLong(4, entity.getFloor());
        statement.bindLong(5, entity.getStandardMonthlyRentCents());
        statement.bindLong(6, entity.getDefaultDepositCents());
        statement.bindLong(7, entity.getWaterUnitPriceCents());
        statement.bindLong(8, entity.getElectricityUnitPriceCents());
        statement.bindLong(9, entity.getInternetFeeCents());
        statement.bindLong(10, entity.getTrashFeeCents());
        statement.bindLong(11, entity.getPropertyFeeCents());
        statement.bindLong(12, entity.getSharedFeeCents());
        statement.bindLong(13, entity.getOtherFixedFeeCents());
        statement.bindString(14, entity.getNotes());
        statement.bindLong(15, entity.getCreatedAt());
        statement.bindLong(16, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfRoomEntity = new EntityDeletionOrUpdateAdapter<RoomEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `rooms` SET `id` = ?,`buildingId` = ?,`roomNumber` = ?,`floor` = ?,`standardMonthlyRentCents` = ?,`defaultDepositCents` = ?,`waterUnitPriceCents` = ?,`electricityUnitPriceCents` = ?,`internetFeeCents` = ?,`trashFeeCents` = ?,`propertyFeeCents` = ?,`sharedFeeCents` = ?,`otherFixedFeeCents` = ?,`notes` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final RoomEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getBuildingId());
        statement.bindString(3, entity.getRoomNumber());
        statement.bindLong(4, entity.getFloor());
        statement.bindLong(5, entity.getStandardMonthlyRentCents());
        statement.bindLong(6, entity.getDefaultDepositCents());
        statement.bindLong(7, entity.getWaterUnitPriceCents());
        statement.bindLong(8, entity.getElectricityUnitPriceCents());
        statement.bindLong(9, entity.getInternetFeeCents());
        statement.bindLong(10, entity.getTrashFeeCents());
        statement.bindLong(11, entity.getPropertyFeeCents());
        statement.bindLong(12, entity.getSharedFeeCents());
        statement.bindLong(13, entity.getOtherFixedFeeCents());
        statement.bindString(14, entity.getNotes());
        statement.bindLong(15, entity.getCreatedAt());
        statement.bindLong(16, entity.getUpdatedAt());
        statement.bindLong(17, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM rooms WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM rooms";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final RoomEntity room, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfRoomEntity.insertAndReturnId(room);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<RoomEntity> rooms,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfRoomEntity.insert(rooms);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final RoomEntity room, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfRoomEntity.handle(room);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final long id, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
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
  public Flow<List<RoomEntity>> observeAll() {
    final String _sql = "SELECT * FROM rooms ORDER BY buildingId ASC, floor ASC, roomNumber ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"rooms"}, new Callable<List<RoomEntity>>() {
      @Override
      @NonNull
      public List<RoomEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfRoomNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "roomNumber");
          final int _cursorIndexOfFloor = CursorUtil.getColumnIndexOrThrow(_cursor, "floor");
          final int _cursorIndexOfStandardMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "standardMonthlyRentCents");
          final int _cursorIndexOfDefaultDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "defaultDepositCents");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfInternetFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "internetFeeCents");
          final int _cursorIndexOfTrashFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "trashFeeCents");
          final int _cursorIndexOfPropertyFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "propertyFeeCents");
          final int _cursorIndexOfSharedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "sharedFeeCents");
          final int _cursorIndexOfOtherFixedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherFixedFeeCents");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<RoomEntity> _result = new ArrayList<RoomEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RoomEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpRoomNumber;
            _tmpRoomNumber = _cursor.getString(_cursorIndexOfRoomNumber);
            final int _tmpFloor;
            _tmpFloor = _cursor.getInt(_cursorIndexOfFloor);
            final long _tmpStandardMonthlyRentCents;
            _tmpStandardMonthlyRentCents = _cursor.getLong(_cursorIndexOfStandardMonthlyRentCents);
            final long _tmpDefaultDepositCents;
            _tmpDefaultDepositCents = _cursor.getLong(_cursorIndexOfDefaultDepositCents);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpInternetFeeCents;
            _tmpInternetFeeCents = _cursor.getLong(_cursorIndexOfInternetFeeCents);
            final long _tmpTrashFeeCents;
            _tmpTrashFeeCents = _cursor.getLong(_cursorIndexOfTrashFeeCents);
            final long _tmpPropertyFeeCents;
            _tmpPropertyFeeCents = _cursor.getLong(_cursorIndexOfPropertyFeeCents);
            final long _tmpSharedFeeCents;
            _tmpSharedFeeCents = _cursor.getLong(_cursorIndexOfSharedFeeCents);
            final long _tmpOtherFixedFeeCents;
            _tmpOtherFixedFeeCents = _cursor.getLong(_cursorIndexOfOtherFixedFeeCents);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new RoomEntity(_tmpId,_tmpBuildingId,_tmpRoomNumber,_tmpFloor,_tmpStandardMonthlyRentCents,_tmpDefaultDepositCents,_tmpWaterUnitPriceCents,_tmpElectricityUnitPriceCents,_tmpInternetFeeCents,_tmpTrashFeeCents,_tmpPropertyFeeCents,_tmpSharedFeeCents,_tmpOtherFixedFeeCents,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Flow<List<RoomEntity>> observeByBuilding(final long buildingId) {
    final String _sql = "SELECT * FROM rooms WHERE buildingId = ? ORDER BY floor ASC, roomNumber ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, buildingId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"rooms"}, new Callable<List<RoomEntity>>() {
      @Override
      @NonNull
      public List<RoomEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfRoomNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "roomNumber");
          final int _cursorIndexOfFloor = CursorUtil.getColumnIndexOrThrow(_cursor, "floor");
          final int _cursorIndexOfStandardMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "standardMonthlyRentCents");
          final int _cursorIndexOfDefaultDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "defaultDepositCents");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfInternetFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "internetFeeCents");
          final int _cursorIndexOfTrashFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "trashFeeCents");
          final int _cursorIndexOfPropertyFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "propertyFeeCents");
          final int _cursorIndexOfSharedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "sharedFeeCents");
          final int _cursorIndexOfOtherFixedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherFixedFeeCents");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<RoomEntity> _result = new ArrayList<RoomEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RoomEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpRoomNumber;
            _tmpRoomNumber = _cursor.getString(_cursorIndexOfRoomNumber);
            final int _tmpFloor;
            _tmpFloor = _cursor.getInt(_cursorIndexOfFloor);
            final long _tmpStandardMonthlyRentCents;
            _tmpStandardMonthlyRentCents = _cursor.getLong(_cursorIndexOfStandardMonthlyRentCents);
            final long _tmpDefaultDepositCents;
            _tmpDefaultDepositCents = _cursor.getLong(_cursorIndexOfDefaultDepositCents);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpInternetFeeCents;
            _tmpInternetFeeCents = _cursor.getLong(_cursorIndexOfInternetFeeCents);
            final long _tmpTrashFeeCents;
            _tmpTrashFeeCents = _cursor.getLong(_cursorIndexOfTrashFeeCents);
            final long _tmpPropertyFeeCents;
            _tmpPropertyFeeCents = _cursor.getLong(_cursorIndexOfPropertyFeeCents);
            final long _tmpSharedFeeCents;
            _tmpSharedFeeCents = _cursor.getLong(_cursorIndexOfSharedFeeCents);
            final long _tmpOtherFixedFeeCents;
            _tmpOtherFixedFeeCents = _cursor.getLong(_cursorIndexOfOtherFixedFeeCents);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new RoomEntity(_tmpId,_tmpBuildingId,_tmpRoomNumber,_tmpFloor,_tmpStandardMonthlyRentCents,_tmpDefaultDepositCents,_tmpWaterUnitPriceCents,_tmpElectricityUnitPriceCents,_tmpInternetFeeCents,_tmpTrashFeeCents,_tmpPropertyFeeCents,_tmpSharedFeeCents,_tmpOtherFixedFeeCents,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getAll(final Continuation<? super List<RoomEntity>> $completion) {
    final String _sql = "SELECT * FROM rooms ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<RoomEntity>>() {
      @Override
      @NonNull
      public List<RoomEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfRoomNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "roomNumber");
          final int _cursorIndexOfFloor = CursorUtil.getColumnIndexOrThrow(_cursor, "floor");
          final int _cursorIndexOfStandardMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "standardMonthlyRentCents");
          final int _cursorIndexOfDefaultDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "defaultDepositCents");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfInternetFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "internetFeeCents");
          final int _cursorIndexOfTrashFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "trashFeeCents");
          final int _cursorIndexOfPropertyFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "propertyFeeCents");
          final int _cursorIndexOfSharedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "sharedFeeCents");
          final int _cursorIndexOfOtherFixedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherFixedFeeCents");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<RoomEntity> _result = new ArrayList<RoomEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RoomEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpRoomNumber;
            _tmpRoomNumber = _cursor.getString(_cursorIndexOfRoomNumber);
            final int _tmpFloor;
            _tmpFloor = _cursor.getInt(_cursorIndexOfFloor);
            final long _tmpStandardMonthlyRentCents;
            _tmpStandardMonthlyRentCents = _cursor.getLong(_cursorIndexOfStandardMonthlyRentCents);
            final long _tmpDefaultDepositCents;
            _tmpDefaultDepositCents = _cursor.getLong(_cursorIndexOfDefaultDepositCents);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpInternetFeeCents;
            _tmpInternetFeeCents = _cursor.getLong(_cursorIndexOfInternetFeeCents);
            final long _tmpTrashFeeCents;
            _tmpTrashFeeCents = _cursor.getLong(_cursorIndexOfTrashFeeCents);
            final long _tmpPropertyFeeCents;
            _tmpPropertyFeeCents = _cursor.getLong(_cursorIndexOfPropertyFeeCents);
            final long _tmpSharedFeeCents;
            _tmpSharedFeeCents = _cursor.getLong(_cursorIndexOfSharedFeeCents);
            final long _tmpOtherFixedFeeCents;
            _tmpOtherFixedFeeCents = _cursor.getLong(_cursorIndexOfOtherFixedFeeCents);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new RoomEntity(_tmpId,_tmpBuildingId,_tmpRoomNumber,_tmpFloor,_tmpStandardMonthlyRentCents,_tmpDefaultDepositCents,_tmpWaterUnitPriceCents,_tmpElectricityUnitPriceCents,_tmpInternetFeeCents,_tmpTrashFeeCents,_tmpPropertyFeeCents,_tmpSharedFeeCents,_tmpOtherFixedFeeCents,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getById(final long id, final Continuation<? super RoomEntity> $completion) {
    final String _sql = "SELECT * FROM rooms WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<RoomEntity>() {
      @Override
      @Nullable
      public RoomEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfRoomNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "roomNumber");
          final int _cursorIndexOfFloor = CursorUtil.getColumnIndexOrThrow(_cursor, "floor");
          final int _cursorIndexOfStandardMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "standardMonthlyRentCents");
          final int _cursorIndexOfDefaultDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "defaultDepositCents");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfInternetFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "internetFeeCents");
          final int _cursorIndexOfTrashFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "trashFeeCents");
          final int _cursorIndexOfPropertyFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "propertyFeeCents");
          final int _cursorIndexOfSharedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "sharedFeeCents");
          final int _cursorIndexOfOtherFixedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherFixedFeeCents");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final RoomEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpRoomNumber;
            _tmpRoomNumber = _cursor.getString(_cursorIndexOfRoomNumber);
            final int _tmpFloor;
            _tmpFloor = _cursor.getInt(_cursorIndexOfFloor);
            final long _tmpStandardMonthlyRentCents;
            _tmpStandardMonthlyRentCents = _cursor.getLong(_cursorIndexOfStandardMonthlyRentCents);
            final long _tmpDefaultDepositCents;
            _tmpDefaultDepositCents = _cursor.getLong(_cursorIndexOfDefaultDepositCents);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpInternetFeeCents;
            _tmpInternetFeeCents = _cursor.getLong(_cursorIndexOfInternetFeeCents);
            final long _tmpTrashFeeCents;
            _tmpTrashFeeCents = _cursor.getLong(_cursorIndexOfTrashFeeCents);
            final long _tmpPropertyFeeCents;
            _tmpPropertyFeeCents = _cursor.getLong(_cursorIndexOfPropertyFeeCents);
            final long _tmpSharedFeeCents;
            _tmpSharedFeeCents = _cursor.getLong(_cursorIndexOfSharedFeeCents);
            final long _tmpOtherFixedFeeCents;
            _tmpOtherFixedFeeCents = _cursor.getLong(_cursorIndexOfOtherFixedFeeCents);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new RoomEntity(_tmpId,_tmpBuildingId,_tmpRoomNumber,_tmpFloor,_tmpStandardMonthlyRentCents,_tmpDefaultDepositCents,_tmpWaterUnitPriceCents,_tmpElectricityUnitPriceCents,_tmpInternetFeeCents,_tmpTrashFeeCents,_tmpPropertyFeeCents,_tmpSharedFeeCents,_tmpOtherFixedFeeCents,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getByBuildingId(final long buildingId,
      final Continuation<? super List<RoomEntity>> $completion) {
    final String _sql = "SELECT * FROM rooms WHERE buildingId = ? ORDER BY floor ASC, roomNumber ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, buildingId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<RoomEntity>>() {
      @Override
      @NonNull
      public List<RoomEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfRoomNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "roomNumber");
          final int _cursorIndexOfFloor = CursorUtil.getColumnIndexOrThrow(_cursor, "floor");
          final int _cursorIndexOfStandardMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "standardMonthlyRentCents");
          final int _cursorIndexOfDefaultDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "defaultDepositCents");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfInternetFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "internetFeeCents");
          final int _cursorIndexOfTrashFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "trashFeeCents");
          final int _cursorIndexOfPropertyFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "propertyFeeCents");
          final int _cursorIndexOfSharedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "sharedFeeCents");
          final int _cursorIndexOfOtherFixedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherFixedFeeCents");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<RoomEntity> _result = new ArrayList<RoomEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RoomEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpRoomNumber;
            _tmpRoomNumber = _cursor.getString(_cursorIndexOfRoomNumber);
            final int _tmpFloor;
            _tmpFloor = _cursor.getInt(_cursorIndexOfFloor);
            final long _tmpStandardMonthlyRentCents;
            _tmpStandardMonthlyRentCents = _cursor.getLong(_cursorIndexOfStandardMonthlyRentCents);
            final long _tmpDefaultDepositCents;
            _tmpDefaultDepositCents = _cursor.getLong(_cursorIndexOfDefaultDepositCents);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpInternetFeeCents;
            _tmpInternetFeeCents = _cursor.getLong(_cursorIndexOfInternetFeeCents);
            final long _tmpTrashFeeCents;
            _tmpTrashFeeCents = _cursor.getLong(_cursorIndexOfTrashFeeCents);
            final long _tmpPropertyFeeCents;
            _tmpPropertyFeeCents = _cursor.getLong(_cursorIndexOfPropertyFeeCents);
            final long _tmpSharedFeeCents;
            _tmpSharedFeeCents = _cursor.getLong(_cursorIndexOfSharedFeeCents);
            final long _tmpOtherFixedFeeCents;
            _tmpOtherFixedFeeCents = _cursor.getLong(_cursorIndexOfOtherFixedFeeCents);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new RoomEntity(_tmpId,_tmpBuildingId,_tmpRoomNumber,_tmpFloor,_tmpStandardMonthlyRentCents,_tmpDefaultDepositCents,_tmpWaterUnitPriceCents,_tmpElectricityUnitPriceCents,_tmpInternetFeeCents,_tmpTrashFeeCents,_tmpPropertyFeeCents,_tmpSharedFeeCents,_tmpOtherFixedFeeCents,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getByBuildingAndNumber(final long buildingId, final String roomNumber,
      final Continuation<? super RoomEntity> $completion) {
    final String _sql = "SELECT * FROM rooms WHERE buildingId = ? AND roomNumber = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, buildingId);
    _argIndex = 2;
    _statement.bindString(_argIndex, roomNumber);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<RoomEntity>() {
      @Override
      @Nullable
      public RoomEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBuildingId = CursorUtil.getColumnIndexOrThrow(_cursor, "buildingId");
          final int _cursorIndexOfRoomNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "roomNumber");
          final int _cursorIndexOfFloor = CursorUtil.getColumnIndexOrThrow(_cursor, "floor");
          final int _cursorIndexOfStandardMonthlyRentCents = CursorUtil.getColumnIndexOrThrow(_cursor, "standardMonthlyRentCents");
          final int _cursorIndexOfDefaultDepositCents = CursorUtil.getColumnIndexOrThrow(_cursor, "defaultDepositCents");
          final int _cursorIndexOfWaterUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "waterUnitPriceCents");
          final int _cursorIndexOfElectricityUnitPriceCents = CursorUtil.getColumnIndexOrThrow(_cursor, "electricityUnitPriceCents");
          final int _cursorIndexOfInternetFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "internetFeeCents");
          final int _cursorIndexOfTrashFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "trashFeeCents");
          final int _cursorIndexOfPropertyFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "propertyFeeCents");
          final int _cursorIndexOfSharedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "sharedFeeCents");
          final int _cursorIndexOfOtherFixedFeeCents = CursorUtil.getColumnIndexOrThrow(_cursor, "otherFixedFeeCents");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final RoomEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBuildingId;
            _tmpBuildingId = _cursor.getLong(_cursorIndexOfBuildingId);
            final String _tmpRoomNumber;
            _tmpRoomNumber = _cursor.getString(_cursorIndexOfRoomNumber);
            final int _tmpFloor;
            _tmpFloor = _cursor.getInt(_cursorIndexOfFloor);
            final long _tmpStandardMonthlyRentCents;
            _tmpStandardMonthlyRentCents = _cursor.getLong(_cursorIndexOfStandardMonthlyRentCents);
            final long _tmpDefaultDepositCents;
            _tmpDefaultDepositCents = _cursor.getLong(_cursorIndexOfDefaultDepositCents);
            final long _tmpWaterUnitPriceCents;
            _tmpWaterUnitPriceCents = _cursor.getLong(_cursorIndexOfWaterUnitPriceCents);
            final long _tmpElectricityUnitPriceCents;
            _tmpElectricityUnitPriceCents = _cursor.getLong(_cursorIndexOfElectricityUnitPriceCents);
            final long _tmpInternetFeeCents;
            _tmpInternetFeeCents = _cursor.getLong(_cursorIndexOfInternetFeeCents);
            final long _tmpTrashFeeCents;
            _tmpTrashFeeCents = _cursor.getLong(_cursorIndexOfTrashFeeCents);
            final long _tmpPropertyFeeCents;
            _tmpPropertyFeeCents = _cursor.getLong(_cursorIndexOfPropertyFeeCents);
            final long _tmpSharedFeeCents;
            _tmpSharedFeeCents = _cursor.getLong(_cursorIndexOfSharedFeeCents);
            final long _tmpOtherFixedFeeCents;
            _tmpOtherFixedFeeCents = _cursor.getLong(_cursorIndexOfOtherFixedFeeCents);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new RoomEntity(_tmpId,_tmpBuildingId,_tmpRoomNumber,_tmpFloor,_tmpStandardMonthlyRentCents,_tmpDefaultDepositCents,_tmpWaterUnitPriceCents,_tmpElectricityUnitPriceCents,_tmpInternetFeeCents,_tmpTrashFeeCents,_tmpPropertyFeeCents,_tmpSharedFeeCents,_tmpOtherFixedFeeCents,_tmpNotes,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object countByBuildingId(final long buildingId,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM rooms WHERE buildingId = ?";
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
