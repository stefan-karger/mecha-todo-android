package stefankarger.mechatodo.data

import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase

/** The single core metadata row. Its id is always 0. */
@Entity(tableName = "app_meta")
data class AppMeta(
    @PrimaryKey val id: Int,
    val createdAt: Long,
    val rulesVersion: Int,
    val nextCreationOrder: Long,
    val nextCompletionOrder: Long,
)

@Database(entities = [AppMeta::class], version = 1, exportSchema = true)
abstract class MechaTodoDatabase : RoomDatabase()

const val DATABASE_FILE_NAME = "mecha-todo.db"
const val REWARD_RULES_VERSION = 1
