package stefankarger.mechatodo

import androidx.test.core.app.ApplicationProvider
import java.io.File

/** Closes the app's repository and deletes its database files, so a UI test starts like a fresh install. */
fun resetAppData() {
    val app = ApplicationProvider.getApplicationContext<MechaTodoApplication>()
    app.repository.close()
    val file = app.repository.databaseFile
    listOf("", "-wal", "-shm", "-journal").forEach { File(file.path + it).delete() }
}
