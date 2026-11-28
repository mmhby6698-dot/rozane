package ir.roozaneh.app.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.LongSparseArray;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.EntityUpsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.RelationUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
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
public final class TaskDao_Impl implements TaskDao {
  private final RoomDatabase __db;

  private final EntityDeletionOrUpdateAdapter<TaskEntity> __updateAdapterOfTaskEntity;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  private final SharedSQLiteStatement __preparedStmtOfSetRemindAt;

  private final EntityUpsertionAdapter<TaskEntity> __upsertionAdapterOfTaskEntity;

  public TaskDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__updateAdapterOfTaskEntity = new EntityDeletionOrUpdateAdapter<TaskEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `tasks` SET `id` = ?,`title` = ?,`notes` = ?,`projectId` = ?,`parentId` = ?,`status` = ?,`priority` = ?,`dueDate` = ?,`dueMinutes` = ?,`remindAt` = ?,`recurrence` = ?,`estimateMinutes` = ?,`completedAt` = ?,`archived` = ?,`createdAt` = ?,`updatedAt` = ?,`sortOrder` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TaskEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getNotes());
        if (entity.getProjectId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getProjectId());
        }
        if (entity.getParentId() == null) {
          statement.bindNull(5);
        } else {
          statement.bindLong(5, entity.getParentId());
        }
        statement.bindLong(6, entity.getStatus());
        statement.bindLong(7, entity.getPriority());
        if (entity.getDueDate() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getDueDate());
        }
        if (entity.getDueMinutes() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getDueMinutes());
        }
        if (entity.getRemindAt() == null) {
          statement.bindNull(10);
        } else {
          statement.bindLong(10, entity.getRemindAt());
        }
        statement.bindLong(11, entity.getRecurrence());
        if (entity.getEstimateMinutes() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getEstimateMinutes());
        }
        if (entity.getCompletedAt() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getCompletedAt());
        }
        final int _tmp = entity.getArchived() ? 1 : 0;
        statement.bindLong(14, _tmp);
        statement.bindLong(15, entity.getCreatedAt());
        statement.bindLong(16, entity.getUpdatedAt());
        statement.bindLong(17, entity.getSortOrder());
        statement.bindLong(18, entity.getId());
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tasks WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfSetRemindAt = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE tasks SET remindAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__upsertionAdapterOfTaskEntity = new EntityUpsertionAdapter<TaskEntity>(new EntityInsertionAdapter<TaskEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `tasks` (`id`,`title`,`notes`,`projectId`,`parentId`,`status`,`priority`,`dueDate`,`dueMinutes`,`remindAt`,`recurrence`,`estimateMinutes`,`completedAt`,`archived`,`createdAt`,`updatedAt`,`sortOrder`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TaskEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getNotes());
        if (entity.getProjectId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getProjectId());
        }
        if (entity.getParentId() == null) {
          statement.bindNull(5);
        } else {
          statement.bindLong(5, entity.getParentId());
        }
        statement.bindLong(6, entity.getStatus());
        statement.bindLong(7, entity.getPriority());
        if (entity.getDueDate() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getDueDate());
        }
        if (entity.getDueMinutes() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getDueMinutes());
        }
        if (entity.getRemindAt() == null) {
          statement.bindNull(10);
        } else {
          statement.bindLong(10, entity.getRemindAt());
        }
        statement.bindLong(11, entity.getRecurrence());
        if (entity.getEstimateMinutes() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getEstimateMinutes());
        }
        if (entity.getCompletedAt() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getCompletedAt());
        }
        final int _tmp = entity.getArchived() ? 1 : 0;
        statement.bindLong(14, _tmp);
        statement.bindLong(15, entity.getCreatedAt());
        statement.bindLong(16, entity.getUpdatedAt());
        statement.bindLong(17, entity.getSortOrder());
      }
    }, new EntityDeletionOrUpdateAdapter<TaskEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `tasks` SET `id` = ?,`title` = ?,`notes` = ?,`projectId` = ?,`parentId` = ?,`status` = ?,`priority` = ?,`dueDate` = ?,`dueMinutes` = ?,`remindAt` = ?,`recurrence` = ?,`estimateMinutes` = ?,`completedAt` = ?,`archived` = ?,`createdAt` = ?,`updatedAt` = ?,`sortOrder` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TaskEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getNotes());
        if (entity.getProjectId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getProjectId());
        }
        if (entity.getParentId() == null) {
          statement.bindNull(5);
        } else {
          statement.bindLong(5, entity.getParentId());
        }
        statement.bindLong(6, entity.getStatus());
        statement.bindLong(7, entity.getPriority());
        if (entity.getDueDate() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getDueDate());
        }
        if (entity.getDueMinutes() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getDueMinutes());
        }
        if (entity.getRemindAt() == null) {
          statement.bindNull(10);
        } else {
          statement.bindLong(10, entity.getRemindAt());
        }
        statement.bindLong(11, entity.getRecurrence());
        if (entity.getEstimateMinutes() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getEstimateMinutes());
        }
        if (entity.getCompletedAt() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getCompletedAt());
        }
        final int _tmp = entity.getArchived() ? 1 : 0;
        statement.bindLong(14, _tmp);
        statement.bindLong(15, entity.getCreatedAt());
        statement.bindLong(16, entity.getUpdatedAt());
        statement.bindLong(17, entity.getSortOrder());
        statement.bindLong(18, entity.getId());
      }
    });
  }

  @Override
  public Object update(final TaskEntity task, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfTaskEntity.handle(task);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDelete.acquire();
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
          __preparedStmtOfDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object setRemindAt(final long id, final Long remindAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetRemindAt.acquire();
        int _argIndex = 1;
        if (remindAt == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindLong(_argIndex, remindAt);
        }
        _argIndex = 2;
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
          __preparedStmtOfSetRemindAt.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final TaskEntity task, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __upsertionAdapterOfTaskEntity.upsertAndReturnId(task);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TaskWithTags>> observeAll() {
    final String _sql = "SELECT * FROM tasks WHERE archived = 0 ORDER BY status ASC, priority DESC, dueDate IS NULL, dueDate ASC, sortOrder ASC, createdAt ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TaskWithTags>> observeArchived() {
    final String _sql = "SELECT * FROM tasks WHERE archived = 1 ORDER BY updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TaskWithTags>> observeByProject(final long projectId) {
    final String _sql = "SELECT * FROM tasks WHERE projectId = ? AND archived = 0 ORDER BY status ASC, dueDate IS NULL, dueDate ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, projectId);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TaskWithTags>> observeSubtasks(final long parentId) {
    final String _sql = "SELECT * FROM tasks WHERE parentId = ? ORDER BY status ASC, sortOrder ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, parentId);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TaskWithTags>> observeBetween(final long fromDay, final long toDay) {
    final String _sql = "SELECT * FROM tasks WHERE dueDate BETWEEN ? AND ? AND archived = 0 ORDER BY dueMinutes IS NULL, dueMinutes ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, fromDay);
    _argIndex = 2;
    _statement.bindLong(_argIndex, toDay);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TaskWithTags>> observeForDay(final long day) {
    final String _sql = "SELECT * FROM tasks WHERE dueDate = ? AND parentId IS NULL AND archived = 0 ORDER BY status ASC, priority DESC, dueMinutes ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, day);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TaskWithTags>> search(final String query) {
    final String _sql = "SELECT * FROM tasks WHERE title LIKE '%' || ? || '%' OR notes LIKE '%' || ? || '%' ORDER BY archived ASC, createdAt DESC LIMIT 100";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, query);
    _argIndex = 2;
    _statement.bindString(_argIndex, query);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"task_tags", "tags",
        "tasks"}, new Callable<List<TaskWithTags>>() {
      @Override
      @NonNull
      public List<TaskWithTags> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final List<TaskWithTags> _result = new ArrayList<TaskWithTags>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithTags _item;
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _item = new TaskWithTags(_tmpTask,_tmpTagsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getById(final long id, final Continuation<? super TaskWithTags> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<TaskWithTags>() {
      @Override
      @Nullable
      public TaskWithTags call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
            final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
            final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
            final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
            final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(_collectionTags);
            final TaskWithTags _result;
            if (_cursor.moveToFirst()) {
              final TaskEntity _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              final Long _tmpProjectId;
              if (_cursor.isNull(_cursorIndexOfProjectId)) {
                _tmpProjectId = null;
              } else {
                _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
              }
              final Long _tmpParentId;
              if (_cursor.isNull(_cursorIndexOfParentId)) {
                _tmpParentId = null;
              } else {
                _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
              }
              final int _tmpStatus;
              _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final Long _tmpDueDate;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmpDueDate = null;
              } else {
                _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
              }
              final Integer _tmpDueMinutes;
              if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
                _tmpDueMinutes = null;
              } else {
                _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
              }
              final Long _tmpRemindAt;
              if (_cursor.isNull(_cursorIndexOfRemindAt)) {
                _tmpRemindAt = null;
              } else {
                _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
              }
              final int _tmpRecurrence;
              _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
              final Integer _tmpEstimateMinutes;
              if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
                _tmpEstimateMinutes = null;
              } else {
                _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
              }
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final boolean _tmpArchived;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfArchived);
              _tmpArchived = _tmp != 0;
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              _tmpTask = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _result = new TaskWithTags(_tmpTask,_tmpTagsCollection);
            } else {
              _result = null;
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
            _statement.release();
          }
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getPlain(final long id, final Continuation<? super TaskEntity> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<TaskEntity>() {
      @Override
      @Nullable
      public TaskEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
          final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
          final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
          final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final TaskEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final Long _tmpProjectId;
            if (_cursor.isNull(_cursorIndexOfProjectId)) {
              _tmpProjectId = null;
            } else {
              _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
            }
            final Long _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
            }
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final Long _tmpDueDate;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmpDueDate = null;
            } else {
              _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
            }
            final Integer _tmpDueMinutes;
            if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
              _tmpDueMinutes = null;
            } else {
              _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
            }
            final Long _tmpRemindAt;
            if (_cursor.isNull(_cursorIndexOfRemindAt)) {
              _tmpRemindAt = null;
            } else {
              _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
            }
            final int _tmpRecurrence;
            _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
            final Integer _tmpEstimateMinutes;
            if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
              _tmpEstimateMinutes = null;
            } else {
              _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
            }
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            _result = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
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
  public Object getAll(final Continuation<? super List<TaskEntity>> $completion) {
    final String _sql = "SELECT * FROM tasks ORDER BY createdAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TaskEntity>>() {
      @Override
      @NonNull
      public List<TaskEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
          final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
          final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
          final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final List<TaskEntity> _result = new ArrayList<TaskEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TaskEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final Long _tmpProjectId;
            if (_cursor.isNull(_cursorIndexOfProjectId)) {
              _tmpProjectId = null;
            } else {
              _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
            }
            final Long _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
            }
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final Long _tmpDueDate;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmpDueDate = null;
            } else {
              _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
            }
            final Integer _tmpDueMinutes;
            if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
              _tmpDueMinutes = null;
            } else {
              _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
            }
            final Long _tmpRemindAt;
            if (_cursor.isNull(_cursorIndexOfRemindAt)) {
              _tmpRemindAt = null;
            } else {
              _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
            }
            final int _tmpRecurrence;
            _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
            final Integer _tmpEstimateMinutes;
            if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
              _tmpEstimateMinutes = null;
            } else {
              _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
            }
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            _item = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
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
  public Flow<Integer> observeOpenDueCount(final long day) {
    final String _sql = "SELECT COUNT(*) FROM tasks WHERE status = 0 AND archived = 0 AND (dueDate IS NULL OR dueDate <= ?)";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, day);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tasks"}, new Callable<Integer>() {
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
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<Integer> observeDoneCount(final long day) {
    final String _sql = "SELECT COUNT(*) FROM tasks WHERE status = 1 AND dueDate = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, day);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tasks"}, new Callable<Integer>() {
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
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<DailyCount>> observeDailyCounts(final long fromDay, final long toDay) {
    final String _sql = "SELECT dueDate AS day, COUNT(*) AS total, SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS done FROM tasks WHERE dueDate IS NOT NULL AND dueDate BETWEEN ? AND ? AND archived = 0 GROUP BY dueDate ORDER BY dueDate ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, fromDay);
    _argIndex = 2;
    _statement.bindLong(_argIndex, toDay);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tasks"}, new Callable<List<DailyCount>>() {
      @Override
      @NonNull
      public List<DailyCount> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDay = 0;
          final int _cursorIndexOfTotal = 1;
          final int _cursorIndexOfDone = 2;
          final List<DailyCount> _result = new ArrayList<DailyCount>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final DailyCount _item;
            final long _tmpDay;
            _tmpDay = _cursor.getLong(_cursorIndexOfDay);
            final int _tmpTotal;
            _tmpTotal = _cursor.getInt(_cursorIndexOfTotal);
            final int _tmpDone;
            _tmpDone = _cursor.getInt(_cursorIndexOfDone);
            _item = new DailyCount(_tmpDay,_tmpTotal,_tmpDone);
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
  public Flow<List<ProjectStats>> observeProjectStats(final long today) {
    final String _sql = "SELECT projectId, COUNT(*) AS total, SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS done, SUM(CASE WHEN status = 0 AND dueDate IS NOT NULL AND dueDate < ? THEN 1 ELSE 0 END) AS overdue FROM tasks WHERE projectId IS NOT NULL AND archived = 0 GROUP BY projectId";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, today);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tasks"}, new Callable<List<ProjectStats>>() {
      @Override
      @NonNull
      public List<ProjectStats> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfProjectId = 0;
          final int _cursorIndexOfTotal = 1;
          final int _cursorIndexOfDone = 2;
          final int _cursorIndexOfOverdue = 3;
          final List<ProjectStats> _result = new ArrayList<ProjectStats>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ProjectStats _item;
            final long _tmpProjectId;
            _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
            final int _tmpTotal;
            _tmpTotal = _cursor.getInt(_cursorIndexOfTotal);
            final int _tmpDone;
            _tmpDone = _cursor.getInt(_cursorIndexOfDone);
            final int _tmpOverdue;
            _tmpOverdue = _cursor.getInt(_cursorIndexOfOverdue);
            _item = new ProjectStats(_tmpProjectId,_tmpTotal,_tmpDone,_tmpOverdue);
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
  public Object subtasksOf(final long taskId,
      final Continuation<? super List<TaskEntity>> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE parentId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, taskId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TaskEntity>>() {
      @Override
      @NonNull
      public List<TaskEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
          final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
          final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
          final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final List<TaskEntity> _result = new ArrayList<TaskEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TaskEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final Long _tmpProjectId;
            if (_cursor.isNull(_cursorIndexOfProjectId)) {
              _tmpProjectId = null;
            } else {
              _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
            }
            final Long _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
            }
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final Long _tmpDueDate;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmpDueDate = null;
            } else {
              _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
            }
            final Integer _tmpDueMinutes;
            if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
              _tmpDueMinutes = null;
            } else {
              _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
            }
            final Long _tmpRemindAt;
            if (_cursor.isNull(_cursorIndexOfRemindAt)) {
              _tmpRemindAt = null;
            } else {
              _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
            }
            final int _tmpRecurrence;
            _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
            final Integer _tmpEstimateMinutes;
            if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
              _tmpEstimateMinutes = null;
            } else {
              _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
            }
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            _item = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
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
  public Object tasksWithReminders(final Continuation<? super List<TaskEntity>> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE remindAt IS NOT NULL AND status = 0 AND archived = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TaskEntity>>() {
      @Override
      @NonNull
      public List<TaskEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfProjectId = CursorUtil.getColumnIndexOrThrow(_cursor, "projectId");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfDueMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "dueMinutes");
          final int _cursorIndexOfRemindAt = CursorUtil.getColumnIndexOrThrow(_cursor, "remindAt");
          final int _cursorIndexOfRecurrence = CursorUtil.getColumnIndexOrThrow(_cursor, "recurrence");
          final int _cursorIndexOfEstimateMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "estimateMinutes");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final List<TaskEntity> _result = new ArrayList<TaskEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TaskEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            final Long _tmpProjectId;
            if (_cursor.isNull(_cursorIndexOfProjectId)) {
              _tmpProjectId = null;
            } else {
              _tmpProjectId = _cursor.getLong(_cursorIndexOfProjectId);
            }
            final Long _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getLong(_cursorIndexOfParentId);
            }
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final Long _tmpDueDate;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmpDueDate = null;
            } else {
              _tmpDueDate = _cursor.getLong(_cursorIndexOfDueDate);
            }
            final Integer _tmpDueMinutes;
            if (_cursor.isNull(_cursorIndexOfDueMinutes)) {
              _tmpDueMinutes = null;
            } else {
              _tmpDueMinutes = _cursor.getInt(_cursorIndexOfDueMinutes);
            }
            final Long _tmpRemindAt;
            if (_cursor.isNull(_cursorIndexOfRemindAt)) {
              _tmpRemindAt = null;
            } else {
              _tmpRemindAt = _cursor.getLong(_cursorIndexOfRemindAt);
            }
            final int _tmpRecurrence;
            _tmpRecurrence = _cursor.getInt(_cursorIndexOfRecurrence);
            final Integer _tmpEstimateMinutes;
            if (_cursor.isNull(_cursorIndexOfEstimateMinutes)) {
              _tmpEstimateMinutes = null;
            } else {
              _tmpEstimateMinutes = _cursor.getInt(_cursorIndexOfEstimateMinutes);
            }
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            _item = new TaskEntity(_tmpId,_tmpTitle,_tmpNotes,_tmpProjectId,_tmpParentId,_tmpStatus,_tmpPriority,_tmpDueDate,_tmpDueMinutes,_tmpRemindAt,_tmpRecurrence,_tmpEstimateMinutes,_tmpCompletedAt,_tmpArchived,_tmpCreatedAt,_tmpUpdatedAt,_tmpSortOrder);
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
  public Object deleteMany(final List<Long> ids, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("DELETE FROM tasks WHERE id IN (");
        final int _inputSize = ids.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(")");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        for (long _item : ids) {
          _stmt.bindLong(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object setStatus(final List<Long> ids, final int status, final Long completedAt,
      final long now, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("UPDATE tasks SET status = ");
        _stringBuilder.append("?");
        _stringBuilder.append(", completedAt = ");
        _stringBuilder.append("?");
        _stringBuilder.append(", updatedAt = ");
        _stringBuilder.append("?");
        _stringBuilder.append(" WHERE id IN (");
        final int _inputSize = ids.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(")");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, status);
        _argIndex = 2;
        if (completedAt == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindLong(_argIndex, completedAt);
        }
        _argIndex = 3;
        _stmt.bindLong(_argIndex, now);
        _argIndex = 4;
        for (long _item : ids) {
          _stmt.bindLong(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object setArchived(final List<Long> ids, final boolean archived, final long now,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("UPDATE tasks SET archived = ");
        _stringBuilder.append("?");
        _stringBuilder.append(", updatedAt = ");
        _stringBuilder.append("?");
        _stringBuilder.append(" WHERE id IN (");
        final int _inputSize = ids.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(")");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        final int _tmp = archived ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, now);
        _argIndex = 3;
        for (long _item : ids) {
          _stmt.bindLong(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object moveToProject(final List<Long> ids, final Long projectId, final long now,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("UPDATE tasks SET projectId = ");
        _stringBuilder.append("?");
        _stringBuilder.append(", updatedAt = ");
        _stringBuilder.append("?");
        _stringBuilder.append(" WHERE id IN (");
        final int _inputSize = ids.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(")");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        if (projectId == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindLong(_argIndex, projectId);
        }
        _argIndex = 2;
        _stmt.bindLong(_argIndex, now);
        _argIndex = 3;
        for (long _item : ids) {
          _stmt.bindLong(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(
      @NonNull final LongSparseArray<ArrayList<TagEntity>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshiptagsAsirRoozanehAppDataLocalTagEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `tags`.`id` AS `id`,`tags`.`name` AS `name`,`tags`.`color` AS `color`,_junction.`taskId` FROM `task_tags` AS _junction INNER JOIN `tags` ON (_junction.`tagId` = `tags`.`id`) WHERE _junction.`taskId` IN (");
    final int _inputSize = _map.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(")");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _stmt = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (int i = 0; i < _map.size(); i++) {
      final long _item = _map.keyAt(i);
      _stmt.bindLong(_argIndex, _item);
      _argIndex++;
    }
    final Cursor _cursor = DBUtil.query(__db, _stmt, false, null);
    try {
      // _junction.taskId;
      final int _itemKeyIndex = 3;
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfName = 1;
      final int _cursorIndexOfColor = 2;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<TagEntity> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final TagEntity _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final String _tmpName;
          _tmpName = _cursor.getString(_cursorIndexOfName);
          final long _tmpColor;
          _tmpColor = _cursor.getLong(_cursorIndexOfColor);
          _item_1 = new TagEntity(_tmpId,_tmpName,_tmpColor);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }
}
