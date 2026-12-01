package stefankarger.mechatodo.data

import android.database.sqlite.SQLiteException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory

/**
 * Opens the database through the framework SQLite helper without any path that deletes or
 * recreates the file (IDEA section 7).
 *
 * The default corruption callback deletes the database file, and the helper can delete it after a
 * failed open when data-loss recovery is allowed or when an open callback fails with an
 * SQLiteException. This factory disables recovery, ignores corruption instead of deleting, refuses
 * to create a schema inside a file that already existed, and rewraps open-callback SQL failures so
 * the helper rethrows them instead of deleting.
 */
class PreservingOpenHelperFactory(private val fileExisted: Boolean) : SupportSQLiteOpenHelper.Factory {
    private val delegate = FrameworkSQLiteOpenHelperFactory()

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper =
        delegate.create(
            SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
                .name(configuration.name)
                .callback(PreservingCallback(configuration.callback, fileExisted))
                .allowDataLossOnRecovery(false)
                .build(),
        )
}

/** Thrown when an existing file would otherwise be initialized as a new database. */
class ExistingFileNotInitializedException : IllegalStateException("Existing file has no database schema")

/** Wraps an SQL failure raised while opening, so the open helper never treats it as recoverable. */
class OpenFailedException(cause: Throwable) : IllegalStateException("Database open callback failed", cause)

private class PreservingCallback(
    private val delegate: SupportSQLiteOpenHelper.Callback,
    private val fileExisted: Boolean,
) : SupportSQLiteOpenHelper.Callback(delegate.version) {

    override fun onConfigure(db: SupportSQLiteDatabase) = delegate.onConfigure(db)

    override fun onCreate(db: SupportSQLiteDatabase) {
        if (fileExisted) throw ExistingFileNotInitializedException()
        delegate.onCreate(db)
    }

    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
        delegate.onUpgrade(db, oldVersion, newVersion)

    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
        delegate.onDowngrade(db, oldVersion, newVersion)

    override fun onOpen(db: SupportSQLiteDatabase) {
        try {
            delegate.onOpen(db)
        } catch (e: SQLiteException) {
            throw OpenFailedException(e)
        }
    }

    /** Never call the default, which deletes the file. The failing operation reports the problem. */
    override fun onCorruption(db: SupportSQLiteDatabase) = Unit
}
