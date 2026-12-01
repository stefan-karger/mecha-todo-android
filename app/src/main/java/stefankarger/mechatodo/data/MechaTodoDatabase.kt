package stefankarger.mechatodo.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update

/** The single core metadata row. Its id is always 0. */
@Entity(tableName = "app_meta")
data class AppMeta(
    @PrimaryKey val id: Int,
    val createdAt: Long,
    val rulesVersion: Int,
    val nextCreationOrder: Long,
    val nextCompletionOrder: Long,
)

/** Stored as stable strings, never as enum names or ordinals (IDEA section 3.2). */
enum class TodoStatus(val stored: String) {
    Active("active"),
    Standby("standby"),
    Completed("completed"),
}

class StatusConverter {
    @TypeConverter
    fun toStored(status: TodoStatus): String = status.stored

    @TypeConverter
    fun fromStored(stored: String): TodoStatus = TodoStatus.entries.first { it.stored == stored }
}

@Entity(
    tableName = "todos",
    indices = [
        Index(value = ["creationOrder"], unique = true),
        Index(value = ["completionOrder"], unique = true),
        Index(value = ["status", "creationOrder", "id"]),
        Index(value = ["status", "completionOrder", "id"]),
    ],
)
data class Todo(
    @PrimaryKey val id: String,
    val text: String,
    val status: TodoStatus,
    val creationOrder: Long,
    val completionOrder: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
)

/** The single immutable award of a todo first completion. No foreign key: XP outlives deleted todos. */
@Entity(
    tableName = "completion_awards",
    indices = [Index(value = ["dayKey", "dailyOrdinal"], unique = true)],
)
data class CompletionAward(
    @PrimaryKey val todoId: String,
    val awardedAt: Long,
    val dayKey: String,
    val dailyOrdinal: Long,
    val baseXp: Int,
    val linkBonus: Int,
    val comboBonus: Int,
    val totalXp: Int,
    val rulesVersion: Int,
)

/** Optional, nonauthoritative unfinished composer text. Absent means no draft. */
@Entity(tableName = "composer_draft")
data class ComposerDraft(@PrimaryKey val id: Int, val rawText: String)

/** Optional, nonauthoritative unfinished inline edit. Absent means no draft. */
@Entity(tableName = "edit_draft")
data class EditDraft(@PrimaryKey val id: Int, val todoId: String, val rawText: String)

@Dao
interface TodoDao {
    @Query("SELECT * FROM app_meta WHERE id = 0")
    suspend fun meta(): AppMeta

    @Query("UPDATE app_meta SET nextCreationOrder = :value WHERE id = 0")
    suspend fun setNextCreationOrder(value: Long)

    @Query("UPDATE app_meta SET nextCompletionOrder = :value WHERE id = 0")
    suspend fun setNextCompletionOrder(value: Long)

    @Insert
    suspend fun insert(todo: Todo)

    @Update
    suspend fun update(todo: Todo)

    @Delete
    suspend fun delete(todo: Todo)

    @Query("SELECT EXISTS(SELECT 1 FROM todos WHERE creationOrder = :order)")
    suspend fun creationOrderUsed(order: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM todos WHERE completionOrder = :order)")
    suspend fun completionOrderUsed(order: Long): Boolean

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun todo(id: String): Todo?

    /** Abort-on-conflict: an award is never replaced or upserted. */
    @Insert
    suspend fun insertAward(award: CompletionAward)

    @Query("SELECT * FROM completion_awards WHERE todoId = :todoId")
    suspend fun award(todoId: String): CompletionAward?

    @Query("SELECT MAX(dailyOrdinal) FROM completion_awards WHERE dayKey = :dayKey")
    suspend fun maxOrdinal(dayKey: String): Long?

    @Query("SELECT EXISTS(SELECT 1 FROM completion_awards WHERE dayKey = :dayKey)")
    suspend fun hasAwardOn(dayKey: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM completion_awards WHERE dayKey = :dayKey AND linkBonus > 0)")
    suspend fun hasLinkAwardOn(dayKey: String): Boolean

    @Query("SELECT COALESCE(SUM(totalXp), 0) FROM completion_awards")
    suspend fun lifetimeXp(): Long

    @Query("SELECT * FROM todos WHERE status = 'standby' ORDER BY creationOrder, id LIMIT :limit")
    suspend fun oldestStandby(limit: Int): List<Todo>

    @Query("SELECT COUNT(*) FROM todos WHERE status = :status")
    suspend fun count(status: TodoStatus): Int

    @Query("SELECT * FROM todos WHERE status = :status ORDER BY creationOrder, id")
    suspend fun openTodos(status: TodoStatus): List<Todo>

    /** How many Standby tasks come before this one in display order. */
    @Query("SELECT COUNT(*) FROM todos WHERE status = 'standby' AND (creationOrder < :order OR (creationOrder = :order AND id < :id))")
    suspend fun standbyBefore(order: Long, id: String): Int

    /** How many Completed tasks come before this one in display order (newest first). */
    @Query("SELECT COUNT(*) FROM todos WHERE status = 'completed' AND (completionOrder > :order OR (completionOrder = :order AND id < :id))")
    suspend fun completedBefore(order: Long, id: String): Int

    @Query("DELETE FROM todos")
    suspend fun deleteAllTodos()

    /** Only confirmed full erasure removes awards. */
    @Query("DELETE FROM completion_awards")
    suspend fun deleteAllAwards()

    @Query("DELETE FROM app_meta")
    suspend fun deleteMeta()

    @Insert
    suspend fun insertMeta(meta: AppMeta)

    @Query("DELETE FROM composer_draft")
    suspend fun clearComposerDraft()

    @Insert
    suspend fun insertComposerDraft(draft: ComposerDraft)

    @Query("DELETE FROM edit_draft")
    suspend fun clearEditDraft()

    @Query("DELETE FROM edit_draft WHERE todoId = :todoId")
    suspend fun clearEditDraftFor(todoId: String)

    @Insert
    suspend fun insertEditDraft(draft: EditDraft)

    /** The oldest [limit] tasks with an open [status]. */
    @Query("SELECT * FROM todos WHERE status = :status ORDER BY creationOrder, id LIMIT :limit")
    suspend fun openTodos(status: TodoStatus, limit: Int): List<Todo>

    /** The newest [limit] completed tasks. */
    @Query("SELECT * FROM todos WHERE status = 'completed' ORDER BY completionOrder DESC, id LIMIT :limit")
    suspend fun completedTodos(limit: Int): List<Todo>
}

@Database(entities = [AppMeta::class, Todo::class, CompletionAward::class, ComposerDraft::class, EditDraft::class], version = MECHA_TODO_SCHEMA_VERSION, exportSchema = true)
@TypeConverters(StatusConverter::class)
abstract class MechaTodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}

const val DATABASE_FILE_NAME = "mecha-todo.db"
const val MECHA_TODO_SCHEMA_VERSION = 1
const val REWARD_RULES_VERSION = 1
