package ir.roozaneh.app.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.EntityUpsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Boolean;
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
public final class AiDao_Impl implements AiDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<AiLogEntity> __insertionAdapterOfAiLogEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteProvider;

  private final SharedSQLiteStatement __preparedStmtOfMarkTested;

  private final SharedSQLiteStatement __preparedStmtOfDeleteModel;

  private final SharedSQLiteStatement __preparedStmtOfDeleteModelsOf;

  private final SharedSQLiteStatement __preparedStmtOfClearLogs;

  private final EntityUpsertionAdapter<AiProviderEntity> __upsertionAdapterOfAiProviderEntity;

  private final EntityUpsertionAdapter<AiModelEntity> __upsertionAdapterOfAiModelEntity;

  public AiDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfAiLogEntity = new EntityInsertionAdapter<AiLogEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `ai_logs` (`id`,`providerName`,`modelId`,`purpose`,`promptPreview`,`responsePreview`,`status`,`error`,`latencyMs`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AiLogEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getProviderName());
        statement.bindString(3, entity.getModelId());
        statement.bindString(4, entity.getPurpose());
        statement.bindString(5, entity.getPromptPreview());
        statement.bindString(6, entity.getResponsePreview());
        statement.bindString(7, entity.getStatus());
        if (entity.getError() == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.getError());
        }
        statement.bindLong(9, entity.getLatencyMs());
        statement.bindLong(10, entity.getCreatedAt());
      }
    };
    this.__preparedStmtOfDeleteProvider = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ai_providers WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkTested = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE ai_providers SET lastTestAt = ?, lastTestOk = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteModel = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ai_models WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteModelsOf = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ai_models WHERE providerId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfClearLogs = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ai_logs";
        return _query;
      }
    };
    this.__upsertionAdapterOfAiProviderEntity = new EntityUpsertionAdapter<AiProviderEntity>(new EntityInsertionAdapter<AiProviderEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `ai_providers` (`id`,`kind`,`name`,`baseUrl`,`keyAlias`,`models`,`enabled`,`createdAt`,`lastTestAt`,`lastTestOk`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AiProviderEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getKind());
        statement.bindString(3, entity.getName());
        statement.bindString(4, entity.getBaseUrl());
        statement.bindString(5, entity.getKeyAlias());
        statement.bindString(6, entity.getModels());
        final int _tmp = entity.getEnabled() ? 1 : 0;
        statement.bindLong(7, _tmp);
        statement.bindLong(8, entity.getCreatedAt());
        if (entity.getLastTestAt() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getLastTestAt());
        }
        final Integer _tmp_1 = entity.getLastTestOk() == null ? null : (entity.getLastTestOk() ? 1 : 0);
        if (_tmp_1 == null) {
          statement.bindNull(10);
        } else {
          statement.bindLong(10, _tmp_1);
        }
      }
    }, new EntityDeletionOrUpdateAdapter<AiProviderEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `ai_providers` SET `id` = ?,`kind` = ?,`name` = ?,`baseUrl` = ?,`keyAlias` = ?,`models` = ?,`enabled` = ?,`createdAt` = ?,`lastTestAt` = ?,`lastTestOk` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AiProviderEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getKind());
        statement.bindString(3, entity.getName());
        statement.bindString(4, entity.getBaseUrl());
        statement.bindString(5, entity.getKeyAlias());
        statement.bindString(6, entity.getModels());
        final int _tmp = entity.getEnabled() ? 1 : 0;
        statement.bindLong(7, _tmp);
        statement.bindLong(8, entity.getCreatedAt());
        if (entity.getLastTestAt() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getLastTestAt());
        }
        final Integer _tmp_1 = entity.getLastTestOk() == null ? null : (entity.getLastTestOk() ? 1 : 0);
        if (_tmp_1 == null) {
          statement.bindNull(10);
        } else {
          statement.bindLong(10, _tmp_1);
        }
        statement.bindLong(11, entity.getId());
      }
    });
    this.__upsertionAdapterOfAiModelEntity = new EntityUpsertionAdapter<AiModelEntity>(new EntityInsertionAdapter<AiModelEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `ai_models` (`id`,`providerId`,`modelId`,`label`,`purpose`) VALUES (nullif(?, 0),?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AiModelEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getProviderId());
        statement.bindString(3, entity.getModelId());
        statement.bindString(4, entity.getLabel());
        statement.bindString(5, entity.getPurpose());
      }
    }, new EntityDeletionOrUpdateAdapter<AiModelEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `ai_models` SET `id` = ?,`providerId` = ?,`modelId` = ?,`label` = ?,`purpose` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AiModelEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getProviderId());
        statement.bindString(3, entity.getModelId());
        statement.bindString(4, entity.getLabel());
        statement.bindString(5, entity.getPurpose());
        statement.bindLong(6, entity.getId());
      }
    });
  }

  @Override
  public Object insertLog(final AiLogEntity log, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfAiLogEntity.insertAndReturnId(log);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteProvider(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteProvider.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfDeleteProvider.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markTested(final long id, final long at, final boolean ok,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkTested.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, at);
        _argIndex = 2;
        final int _tmp = ok ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfMarkTested.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteModel(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteModel.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfDeleteModel.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteModelsOf(final long providerId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteModelsOf.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, providerId);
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
          __preparedStmtOfDeleteModelsOf.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object clearLogs(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearLogs.acquire();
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
          __preparedStmtOfClearLogs.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsertProvider(final AiProviderEntity provider,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __upsertionAdapterOfAiProviderEntity.upsertAndReturnId(provider);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object upsertModel(final AiModelEntity model,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __upsertionAdapterOfAiModelEntity.upsertAndReturnId(model);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<AiProviderEntity>> observeProviders() {
    final String _sql = "SELECT * FROM ai_providers ORDER BY createdAt ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ai_providers"}, new Callable<List<AiProviderEntity>>() {
      @Override
      @NonNull
      public List<AiProviderEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfKind = CursorUtil.getColumnIndexOrThrow(_cursor, "kind");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBaseUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "baseUrl");
          final int _cursorIndexOfKeyAlias = CursorUtil.getColumnIndexOrThrow(_cursor, "keyAlias");
          final int _cursorIndexOfModels = CursorUtil.getColumnIndexOrThrow(_cursor, "models");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastTestAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestAt");
          final int _cursorIndexOfLastTestOk = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestOk");
          final List<AiProviderEntity> _result = new ArrayList<AiProviderEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AiProviderEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpKind;
            _tmpKind = _cursor.getString(_cursorIndexOfKind);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBaseUrl;
            _tmpBaseUrl = _cursor.getString(_cursorIndexOfBaseUrl);
            final String _tmpKeyAlias;
            _tmpKeyAlias = _cursor.getString(_cursorIndexOfKeyAlias);
            final String _tmpModels;
            _tmpModels = _cursor.getString(_cursorIndexOfModels);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final Long _tmpLastTestAt;
            if (_cursor.isNull(_cursorIndexOfLastTestAt)) {
              _tmpLastTestAt = null;
            } else {
              _tmpLastTestAt = _cursor.getLong(_cursorIndexOfLastTestAt);
            }
            final Boolean _tmpLastTestOk;
            final Integer _tmp_1;
            if (_cursor.isNull(_cursorIndexOfLastTestOk)) {
              _tmp_1 = null;
            } else {
              _tmp_1 = _cursor.getInt(_cursorIndexOfLastTestOk);
            }
            _tmpLastTestOk = _tmp_1 == null ? null : _tmp_1 != 0;
            _item = new AiProviderEntity(_tmpId,_tmpKind,_tmpName,_tmpBaseUrl,_tmpKeyAlias,_tmpModels,_tmpEnabled,_tmpCreatedAt,_tmpLastTestAt,_tmpLastTestOk);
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
  public Object enabledProviders(final Continuation<? super List<AiProviderEntity>> $completion) {
    final String _sql = "SELECT * FROM ai_providers WHERE enabled = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<AiProviderEntity>>() {
      @Override
      @NonNull
      public List<AiProviderEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfKind = CursorUtil.getColumnIndexOrThrow(_cursor, "kind");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBaseUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "baseUrl");
          final int _cursorIndexOfKeyAlias = CursorUtil.getColumnIndexOrThrow(_cursor, "keyAlias");
          final int _cursorIndexOfModels = CursorUtil.getColumnIndexOrThrow(_cursor, "models");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastTestAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestAt");
          final int _cursorIndexOfLastTestOk = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestOk");
          final List<AiProviderEntity> _result = new ArrayList<AiProviderEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AiProviderEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpKind;
            _tmpKind = _cursor.getString(_cursorIndexOfKind);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBaseUrl;
            _tmpBaseUrl = _cursor.getString(_cursorIndexOfBaseUrl);
            final String _tmpKeyAlias;
            _tmpKeyAlias = _cursor.getString(_cursorIndexOfKeyAlias);
            final String _tmpModels;
            _tmpModels = _cursor.getString(_cursorIndexOfModels);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final Long _tmpLastTestAt;
            if (_cursor.isNull(_cursorIndexOfLastTestAt)) {
              _tmpLastTestAt = null;
            } else {
              _tmpLastTestAt = _cursor.getLong(_cursorIndexOfLastTestAt);
            }
            final Boolean _tmpLastTestOk;
            final Integer _tmp_1;
            if (_cursor.isNull(_cursorIndexOfLastTestOk)) {
              _tmp_1 = null;
            } else {
              _tmp_1 = _cursor.getInt(_cursorIndexOfLastTestOk);
            }
            _tmpLastTestOk = _tmp_1 == null ? null : _tmp_1 != 0;
            _item = new AiProviderEntity(_tmpId,_tmpKind,_tmpName,_tmpBaseUrl,_tmpKeyAlias,_tmpModels,_tmpEnabled,_tmpCreatedAt,_tmpLastTestAt,_tmpLastTestOk);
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
  public Object provider(final long id, final Continuation<? super AiProviderEntity> $completion) {
    final String _sql = "SELECT * FROM ai_providers WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<AiProviderEntity>() {
      @Override
      @Nullable
      public AiProviderEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfKind = CursorUtil.getColumnIndexOrThrow(_cursor, "kind");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfBaseUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "baseUrl");
          final int _cursorIndexOfKeyAlias = CursorUtil.getColumnIndexOrThrow(_cursor, "keyAlias");
          final int _cursorIndexOfModels = CursorUtil.getColumnIndexOrThrow(_cursor, "models");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastTestAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestAt");
          final int _cursorIndexOfLastTestOk = CursorUtil.getColumnIndexOrThrow(_cursor, "lastTestOk");
          final AiProviderEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpKind;
            _tmpKind = _cursor.getString(_cursorIndexOfKind);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpBaseUrl;
            _tmpBaseUrl = _cursor.getString(_cursorIndexOfBaseUrl);
            final String _tmpKeyAlias;
            _tmpKeyAlias = _cursor.getString(_cursorIndexOfKeyAlias);
            final String _tmpModels;
            _tmpModels = _cursor.getString(_cursorIndexOfModels);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final Long _tmpLastTestAt;
            if (_cursor.isNull(_cursorIndexOfLastTestAt)) {
              _tmpLastTestAt = null;
            } else {
              _tmpLastTestAt = _cursor.getLong(_cursorIndexOfLastTestAt);
            }
            final Boolean _tmpLastTestOk;
            final Integer _tmp_1;
            if (_cursor.isNull(_cursorIndexOfLastTestOk)) {
              _tmp_1 = null;
            } else {
              _tmp_1 = _cursor.getInt(_cursorIndexOfLastTestOk);
            }
            _tmpLastTestOk = _tmp_1 == null ? null : _tmp_1 != 0;
            _result = new AiProviderEntity(_tmpId,_tmpKind,_tmpName,_tmpBaseUrl,_tmpKeyAlias,_tmpModels,_tmpEnabled,_tmpCreatedAt,_tmpLastTestAt,_tmpLastTestOk);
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
  public Flow<List<AiModelEntity>> observeModels(final long providerId) {
    final String _sql = "SELECT * FROM ai_models WHERE providerId = ? ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, providerId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ai_models"}, new Callable<List<AiModelEntity>>() {
      @Override
      @NonNull
      public List<AiModelEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfProviderId = CursorUtil.getColumnIndexOrThrow(_cursor, "providerId");
          final int _cursorIndexOfModelId = CursorUtil.getColumnIndexOrThrow(_cursor, "modelId");
          final int _cursorIndexOfLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "label");
          final int _cursorIndexOfPurpose = CursorUtil.getColumnIndexOrThrow(_cursor, "purpose");
          final List<AiModelEntity> _result = new ArrayList<AiModelEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AiModelEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpProviderId;
            _tmpProviderId = _cursor.getLong(_cursorIndexOfProviderId);
            final String _tmpModelId;
            _tmpModelId = _cursor.getString(_cursorIndexOfModelId);
            final String _tmpLabel;
            _tmpLabel = _cursor.getString(_cursorIndexOfLabel);
            final String _tmpPurpose;
            _tmpPurpose = _cursor.getString(_cursorIndexOfPurpose);
            _item = new AiModelEntity(_tmpId,_tmpProviderId,_tmpModelId,_tmpLabel,_tmpPurpose);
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
  public Object allModels(final Continuation<? super List<AiModelEntity>> $completion) {
    final String _sql = "SELECT * FROM ai_models ORDER BY providerId, id";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<AiModelEntity>>() {
      @Override
      @NonNull
      public List<AiModelEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfProviderId = CursorUtil.getColumnIndexOrThrow(_cursor, "providerId");
          final int _cursorIndexOfModelId = CursorUtil.getColumnIndexOrThrow(_cursor, "modelId");
          final int _cursorIndexOfLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "label");
          final int _cursorIndexOfPurpose = CursorUtil.getColumnIndexOrThrow(_cursor, "purpose");
          final List<AiModelEntity> _result = new ArrayList<AiModelEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AiModelEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpProviderId;
            _tmpProviderId = _cursor.getLong(_cursorIndexOfProviderId);
            final String _tmpModelId;
            _tmpModelId = _cursor.getString(_cursorIndexOfModelId);
            final String _tmpLabel;
            _tmpLabel = _cursor.getString(_cursorIndexOfLabel);
            final String _tmpPurpose;
            _tmpPurpose = _cursor.getString(_cursorIndexOfPurpose);
            _item = new AiModelEntity(_tmpId,_tmpProviderId,_tmpModelId,_tmpLabel,_tmpPurpose);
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
  public Object model(final long id, final Continuation<? super AiModelEntity> $completion) {
    final String _sql = "SELECT * FROM ai_models WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<AiModelEntity>() {
      @Override
      @Nullable
      public AiModelEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfProviderId = CursorUtil.getColumnIndexOrThrow(_cursor, "providerId");
          final int _cursorIndexOfModelId = CursorUtil.getColumnIndexOrThrow(_cursor, "modelId");
          final int _cursorIndexOfLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "label");
          final int _cursorIndexOfPurpose = CursorUtil.getColumnIndexOrThrow(_cursor, "purpose");
          final AiModelEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpProviderId;
            _tmpProviderId = _cursor.getLong(_cursorIndexOfProviderId);
            final String _tmpModelId;
            _tmpModelId = _cursor.getString(_cursorIndexOfModelId);
            final String _tmpLabel;
            _tmpLabel = _cursor.getString(_cursorIndexOfLabel);
            final String _tmpPurpose;
            _tmpPurpose = _cursor.getString(_cursorIndexOfPurpose);
            _result = new AiModelEntity(_tmpId,_tmpProviderId,_tmpModelId,_tmpLabel,_tmpPurpose);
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
  public Flow<List<AiLogEntity>> observeLogs() {
    final String _sql = "SELECT * FROM ai_logs ORDER BY createdAt DESC LIMIT 200";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ai_logs"}, new Callable<List<AiLogEntity>>() {
      @Override
      @NonNull
      public List<AiLogEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfProviderName = CursorUtil.getColumnIndexOrThrow(_cursor, "providerName");
          final int _cursorIndexOfModelId = CursorUtil.getColumnIndexOrThrow(_cursor, "modelId");
          final int _cursorIndexOfPurpose = CursorUtil.getColumnIndexOrThrow(_cursor, "purpose");
          final int _cursorIndexOfPromptPreview = CursorUtil.getColumnIndexOrThrow(_cursor, "promptPreview");
          final int _cursorIndexOfResponsePreview = CursorUtil.getColumnIndexOrThrow(_cursor, "responsePreview");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfError = CursorUtil.getColumnIndexOrThrow(_cursor, "error");
          final int _cursorIndexOfLatencyMs = CursorUtil.getColumnIndexOrThrow(_cursor, "latencyMs");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final List<AiLogEntity> _result = new ArrayList<AiLogEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AiLogEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpProviderName;
            _tmpProviderName = _cursor.getString(_cursorIndexOfProviderName);
            final String _tmpModelId;
            _tmpModelId = _cursor.getString(_cursorIndexOfModelId);
            final String _tmpPurpose;
            _tmpPurpose = _cursor.getString(_cursorIndexOfPurpose);
            final String _tmpPromptPreview;
            _tmpPromptPreview = _cursor.getString(_cursorIndexOfPromptPreview);
            final String _tmpResponsePreview;
            _tmpResponsePreview = _cursor.getString(_cursorIndexOfResponsePreview);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final String _tmpError;
            if (_cursor.isNull(_cursorIndexOfError)) {
              _tmpError = null;
            } else {
              _tmpError = _cursor.getString(_cursorIndexOfError);
            }
            final long _tmpLatencyMs;
            _tmpLatencyMs = _cursor.getLong(_cursorIndexOfLatencyMs);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new AiLogEntity(_tmpId,_tmpProviderName,_tmpModelId,_tmpPurpose,_tmpPromptPreview,_tmpResponsePreview,_tmpStatus,_tmpError,_tmpLatencyMs,_tmpCreatedAt);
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
  public Flow<List<AiUsageRow>> observeUsage() {
    final String _sql = "SELECT providerName, COUNT(*) AS calls, SUM(CASE WHEN status = 'ERROR' THEN 1 ELSE 0 END) AS failed, MAX(createdAt) AS lastUsedAt FROM ai_logs GROUP BY providerName ORDER BY calls DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ai_logs"}, new Callable<List<AiUsageRow>>() {
      @Override
      @NonNull
      public List<AiUsageRow> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfProviderName = 0;
          final int _cursorIndexOfCalls = 1;
          final int _cursorIndexOfFailed = 2;
          final int _cursorIndexOfLastUsedAt = 3;
          final List<AiUsageRow> _result = new ArrayList<AiUsageRow>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AiUsageRow _item;
            final String _tmpProviderName;
            _tmpProviderName = _cursor.getString(_cursorIndexOfProviderName);
            final int _tmpCalls;
            _tmpCalls = _cursor.getInt(_cursorIndexOfCalls);
            final int _tmpFailed;
            _tmpFailed = _cursor.getInt(_cursorIndexOfFailed);
            final Long _tmpLastUsedAt;
            if (_cursor.isNull(_cursorIndexOfLastUsedAt)) {
              _tmpLastUsedAt = null;
            } else {
              _tmpLastUsedAt = _cursor.getLong(_cursorIndexOfLastUsedAt);
            }
            _item = new AiUsageRow(_tmpProviderName,_tmpCalls,_tmpFailed,_tmpLastUsedAt);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
