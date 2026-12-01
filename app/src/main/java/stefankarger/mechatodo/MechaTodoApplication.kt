package stefankarger.mechatodo

import android.app.Application
import stefankarger.mechatodo.data.DATABASE_FILE_NAME
import stefankarger.mechatodo.data.TodoRepository
import java.io.File
import java.time.Clock
import java.time.ZoneId

/** Owns the process-wide repository and its single database. */
class MechaTodoApplication : Application() {
    val repository: TodoRepository by lazy {
        TodoRepository(
            context = this,
            databaseFile = File(noBackupFilesDir, DATABASE_FILE_NAME),
            clock = Clock.systemUTC(),
            zone = ZoneId::systemDefault,
        )
    }
}
