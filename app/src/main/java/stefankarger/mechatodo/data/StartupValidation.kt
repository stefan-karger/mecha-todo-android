package stefankarger.mechatodo.data

import androidx.sqlite.db.SupportSQLiteDatabase
import stefankarger.mechatodo.domain.MAX_SUPPORTED_INTEGER
import stefankarger.mechatodo.domain.RewardRulesV1
import stefankarger.mechatodo.domain.TodoText
import stefankarger.mechatodo.domain.isSupportedInteger
import stefankarger.mechatodo.domain.normalizeTodoText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** The stored data was written by a newer app version: newer schema or reward rules. */
class NewerDataException : IllegalStateException("Data needs a newer app version")

/** Stored data that cannot be trusted. Only a category is recorded, never record contents. */
class UntrustedDataException(category: String) : IllegalStateException(category)

private val DAY_KEY = DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)

/**
 * Checks every authoritative record before the app trusts it (IDEA section 7): raw SQLite storage
 * classes first, so typed getters and aggregates cannot hide malformed values, then the domain
 * rules, uniqueness and cross-record relationships. It streams rows through cursors instead of
 * holding all records. Counters that fall behind the stored orders are raised; nothing else is
 * ever repaired, skipped or recreated.
 */
internal fun validateAuthoritativeData(db: SupportSQLiteDatabase) {
    db.query("PRAGMA quick_check").use { cursor ->
        check(cursor.moveToFirst() && cursor.getString(0) == "ok" && !cursor.moveToNext()) { "quick_check" }
    }

    val meta = validateMetadata(db)
    val (maxCreation, maxCompletion) = validateTodos(db)
    validateAwards(db)
    requireNone(db, "SELECT creationOrder FROM todos GROUP BY creationOrder HAVING COUNT(*) > 1", "duplicate creation order")
    requireNone(
        db,
        "SELECT completionOrder FROM todos WHERE completionOrder IS NOT NULL GROUP BY completionOrder HAVING COUNT(*) > 1",
        "duplicate completion order",
    )
    requireNone(db, "SELECT todoId FROM completion_awards GROUP BY todoId HAVING COUNT(*) > 1", "duplicate award")
    requireNone(
        db,
        "SELECT dayKey FROM completion_awards GROUP BY dayKey, dailyOrdinal HAVING COUNT(*) > 1",
        "duplicate daily ordinal",
    )
    requireNone(
        db,
        "SELECT t.id FROM todos t LEFT JOIN completion_awards a ON a.todoId = t.id WHERE t.status = 'completed' AND a.todoId IS NULL",
        "completed todo without award",
    )

    // Safe counter rebuild: raise a counter that is not past every stored order. Orders never change.
    val nextCreation = maxCreation?.let { it + 1 } ?: 0
    val nextCompletion = maxCompletion?.let { it + 1 } ?: 0
    if (!isSupportedInteger(nextCreation) || !isSupportedInteger(nextCompletion)) throw UntrustedDataException("counter range")
    if (meta.nextCreationOrder < nextCreation) {
        db.execSQL("UPDATE app_meta SET nextCreationOrder = ? WHERE id = 0", arrayOf<Any>(nextCreation))
    }
    if (meta.nextCompletionOrder < nextCompletion) {
        db.execSQL("UPDATE app_meta SET nextCompletionOrder = ? WHERE id = 0", arrayOf<Any>(nextCompletion))
    }
}

private fun validateMetadata(db: SupportSQLiteDatabase): AppMeta =
    db.query(
        "SELECT typeof(id), typeof(createdAt), typeof(rulesVersion), typeof(nextCreationOrder), " +
            "typeof(nextCompletionOrder), id, createdAt, rulesVersion, nextCreationOrder, nextCompletionOrder FROM app_meta",
    ).use { c ->
        if (c.count != 1) throw UntrustedDataException("metadata count")
        c.moveToFirst()
        for (column in 0..4) if (c.getString(column) != "integer") throw UntrustedDataException("metadata type")
        if (c.getLong(7) > RewardRulesV1.VERSION) throw NewerDataException()
        val meta = AppMeta(c.getInt(5), c.getLong(6), c.getInt(7), c.getLong(8), c.getLong(9))
        val valid = meta.id == 0 && isSupportedInteger(meta.createdAt) && meta.rulesVersion == RewardRulesV1.VERSION &&
            isSupportedInteger(meta.nextCreationOrder) && isSupportedInteger(meta.nextCompletionOrder)
        if (!valid) throw UntrustedDataException("metadata value")
        meta
    }

/** Returns the highest creation and completion orders, or null when there are none. */
private fun validateTodos(db: SupportSQLiteDatabase): Pair<Long?, Long?> {
    var maxCreation: Long? = null
    var maxCompletion: Long? = null
    db.query(
        "SELECT typeof(id), typeof(text), typeof(status), typeof(creationOrder), typeof(completionOrder), " +
            "typeof(createdAt), typeof(updatedAt), typeof(completedAt), " +
            "id, text, status, creationOrder, completionOrder, createdAt, updatedAt, completedAt FROM todos",
    ).use { c ->
        while (c.moveToNext()) {
            val types = (0..7).map { c.getString(it) }
            val typesValid = types[0] == "text" && types[1] == "text" && types[2] == "text" &&
                types[3] == "integer" && types[4] in setOf("integer", "null") && types[5] == "integer" &&
                types[6] == "integer" && types[7] in setOf("integer", "null")
            if (!typesValid) throw UntrustedDataException("todo type")
            val text = c.getString(9)
            val status = c.getString(10)
            val creationOrder = c.getLong(11)
            val completionOrder = if (c.isNull(12)) null else c.getLong(12)
            val createdAt = c.getLong(13)
            val updatedAt = c.getLong(14)
            val completedAt = if (c.isNull(15)) null else c.getLong(15)
            val normalized = normalizeTodoText(text)
            val completed = status == "completed"
            val valid = c.getString(8).isNotEmpty() &&
                normalized is TodoText.Valid && normalized.value == text &&
                status in setOf("active", "standby", "completed") &&
                isSupportedInteger(creationOrder) &&
                (completionOrder == null || isSupportedInteger(completionOrder)) &&
                isSupportedInteger(createdAt) && isSupportedInteger(updatedAt) && updatedAt >= createdAt &&
                (completedAt == null || isSupportedInteger(completedAt)) &&
                (completed == (completionOrder != null)) && (completed == (completedAt != null))
            if (!valid) throw UntrustedDataException("todo value")
            maxCreation = maxOf(maxCreation ?: creationOrder, creationOrder)
            if (completionOrder != null) maxCompletion = maxOf(maxCompletion ?: completionOrder, completionOrder)
        }
    }
    return maxCreation to maxCompletion
}

private fun validateAwards(db: SupportSQLiteDatabase) {
    var lifetimeXp = 0L
    // Many awards share a day; each distinct day key is parsed once.
    val validDays = HashSet<String>()
    db.query(
        "SELECT typeof(todoId), typeof(awardedAt), typeof(dayKey), typeof(dailyOrdinal), typeof(baseXp), " +
            "typeof(linkBonus), typeof(comboBonus), typeof(totalXp), typeof(rulesVersion), " +
            "todoId, awardedAt, dayKey, dailyOrdinal, baseXp, linkBonus, comboBonus, totalXp, rulesVersion " +
            "FROM completion_awards",
    ).use { c ->
        while (c.moveToNext()) {
            val types = (0..8).map { c.getString(it) }
            val typesValid = types[0] == "text" && types[2] == "text" && (listOf(1) + (3..8)).all { types[it] == "integer" }
            if (!typesValid) throw UntrustedDataException("award type")
            val rulesVersion = c.getLong(17)
            if (rulesVersion > RewardRulesV1.VERSION) throw NewerDataException()
            val ordinal = c.getLong(12)
            val base = c.getLong(13)
            val link = c.getLong(14)
            val combo = c.getLong(15)
            val total = c.getLong(16)
            val valid = c.getString(9).isNotEmpty() && isSupportedInteger(c.getLong(10)) &&
                c.getString(11).let { it in validDays || (isDayKey(it) && validDays.add(it)) } &&
                ordinal >= 1 && isSupportedInteger(ordinal) && base == RewardRulesV1.BASE_XP.toLong() &&
                (link == 0L || (link == RewardRulesV1.LINK_BONUS.toLong() && ordinal == 1L)) &&
                combo == (RewardRulesV1.COMBO_BONUS[ordinal] ?: 0).toLong() &&
                total == base + link + combo && rulesVersion == RewardRulesV1.VERSION.toLong()
            if (!valid) throw UntrustedDataException("award value")
            if (lifetimeXp > MAX_SUPPORTED_INTEGER - total) throw UntrustedDataException("lifetime XP range")
            lifetimeXp += total
        }
    }
}

/** Compiled once: startup checks every award, which can be hundreds of thousands. */
private val DAY_KEY_SHAPE = Regex("""\d{4}-\d{2}-\d{2}""")

private fun isDayKey(value: String): Boolean =
    DAY_KEY_SHAPE.matches(value) && runCatching { LocalDate.parse(value, DAY_KEY) }.isSuccess

private fun requireNone(db: SupportSQLiteDatabase, sql: String, category: String) {
    db.query(sql).use { if (it.moveToFirst()) throw UntrustedDataException(category) }
}
