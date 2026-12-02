package stefankarger.mechatodo.data

import android.database.sqlite.SQLiteDatabase
import stefankarger.mechatodo.domain.RewardRulesV1
import stefankarger.mechatodo.domain.dayKey
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Writes a deep-history dataset that passes startup validation into an existing, freshly created
 * database file: 16 Active tasks (the capacity at high levels), a tenth of the tasks in Standby, the
 * rest Completed with one award each, and the remaining awards for tasks that were deleted.
 * Awards fill whole days with ordinals 1 to 20 (COMBO at 5, 10, 15, 20; LINK at ordinal 1 when the
 * previous day has awards) and end yesterday.
 */
object LargeFixture {
    private const val AWARDS_PER_DAY = 20
    private const val ACTIVE = 16

    fun write(file: File, todos: Int, awards: Int, today: LocalDate) {
        val standby = todos / 10
        val completed = todos - ACTIVE - standby
        require(completed in 0..awards) { "Every completed task needs an award" }
        val days = (awards + AWARDS_PER_DAY - 1) / AWARDS_PER_DAY
        val firstDay = today.minusDays(days.toLong())
        val start = firstDay.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.beginTransaction()
            try {
                val todo = db.compileStatement(
                    "INSERT INTO todos (id, text, status, creationOrder, completionOrder, createdAt, updatedAt, completedAt) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                )
                val award = db.compileStatement(
                    "INSERT INTO completion_awards (todoId, awardedAt, dayKey, dailyOrdinal, baseXp, linkBonus, comboBonus, totalXp, rulesVersion) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                )
                for (i in 0 until awards) {
                    val day = i / AWARDS_PER_DAY
                    val ordinal = (i % AWARDS_PER_DAY + 1).toLong()
                    val link = if (ordinal == 1L && day > 0) RewardRulesV1.LINK_BONUS else 0
                    val combo = RewardRulesV1.COMBO_BONUS[ordinal] ?: 0
                    val awardedAt = start + day * 86_400_000L + ordinal * 60_000L
                    // The first awards belong to the completed tasks; the rest to deleted ones.
                    val todoId = if (i < completed) "done-$i" else "deleted-$i"
                    award.bindString(1, todoId)
                    award.bindLong(2, awardedAt)
                    award.bindString(3, dayKey(firstDay.plusDays(day.toLong())))
                    award.bindLong(4, ordinal)
                    award.bindLong(5, RewardRulesV1.BASE_XP.toLong())
                    award.bindLong(6, link.toLong())
                    award.bindLong(7, combo.toLong())
                    award.bindLong(8, (RewardRulesV1.BASE_XP + link + combo).toLong())
                    award.bindLong(9, RewardRulesV1.VERSION.toLong())
                    award.executeInsert()
                    if (i < completed) {
                        insertTodo(todo, "done-$i", "completed", creationOrder = i.toLong(), completionOrder = i.toLong(), time = awardedAt)
                    }
                }
                for (i in 0 until standby) {
                    insertTodo(todo, "standby-$i", "standby", creationOrder = (completed + i).toLong(), completionOrder = null, time = start)
                }
                for (i in 0 until ACTIVE) {
                    insertTodo(todo, "active-$i", "active", creationOrder = (completed + standby + i).toLong(), completionOrder = null, time = start)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun insertTodo(
        statement: android.database.sqlite.SQLiteStatement,
        id: String,
        status: String,
        creationOrder: Long,
        completionOrder: Long?,
        time: Long,
    ) {
        statement.bindString(1, id)
        statement.bindString(2, "Fixture task $creationOrder")
        statement.bindString(3, status)
        statement.bindLong(4, creationOrder)
        if (completionOrder == null) statement.bindNull(5) else statement.bindLong(5, completionOrder)
        statement.bindLong(6, time)
        statement.bindLong(7, time)
        if (completionOrder == null) statement.bindNull(8) else statement.bindLong(8, time)
        statement.executeInsert()
    }
}
