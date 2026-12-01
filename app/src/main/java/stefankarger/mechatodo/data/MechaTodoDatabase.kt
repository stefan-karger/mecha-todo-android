package stefankarger.mechatodo.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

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

@Dao
interface TodoDao {
    @Query("SELECT * FROM app_meta WHERE id = 0")
    suspend fun meta(): AppMeta

    @Query("UPDATE app_meta SET nextCreationOrder = :value WHERE id = 0")
    suspend fun setNextCreationOrder(value: Long)

    @Insert
    suspend fun insert(todo: Todo)

    @Query("SELECT COUNT(*) FROM todos WHERE status = :status")
    suspend fun count(status: TodoStatus): Int

    @Query("SELECT * FROM todos WHERE status = :status ORDER BY creationOrder, id")
    suspend fun openTodos(status: TodoStatus): List<Todo>

    @Query("SELECT * FROM todos WHERE status = 'completed' ORDER BY completionOrder DESC, id")
    suspend fun completedTodos(): List<Todo>
}

@Database(entities = [AppMeta::class, Todo::class], version = 1, exportSchema = true)
@TypeConverters(StatusConverter::class)
abstract class MechaTodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}

const val DATABASE_FILE_NAME = "mecha-todo.db"
const val REWARD_RULES_VERSION = 1
