package stefankarger.mechatodo.data

import android.database.sqlite.SQLiteDatabase
import stefankarger.mechatodo.domain.RewardRulesV1
import stefankarger.mechatodo.domain.dayKey
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Deterministic, valid store-screenshot data (ticket 18): two weeks of history with four
 * completions a day. Task texts come from [texts] so the same story can be captured in every
 * language. Scenarios:
 * - [Scenario.Day]: four completions today, LINK active and the next COMBO one completion away.
 * - [Scenario.Full]: like Day, with Active at its capacity of 12 and three tasks in Standby.
 * - [Scenario.Morning]: the streak ends yesterday, nothing is completed today yet (LINK READY).
 */
object StoreFixture {
    enum class Scenario { Day, Full, Morning }

    data class Texts(
        val active: List<String>,
        val moreActive: List<String>,
        val standby: List<String>,
        val completedToday: List<String>,
        val completedYesterday: List<String>,
    )

    val English = Texts(
        active = listOf(
            "Plan the week ahead",
            "Reply to Anna about the project kickoff",
            "Book a dentist appointment",
            "Finish the quarterly report draft",
            "30-minute run before dinner",
            "Buy a birthday gift for Max",
            "Call the landlord about the heating",
        ),
        moreActive = listOf("Renew the passport", "Prepare slides for Monday", "Fix the bike light", "Sort the receipts", "Plan the weekend trip"),
        standby = listOf("Learn the basics of Kotlin", "Clean out the garage", "Try the new pasta recipe"),
        completedToday = listOf("Morning stretch", "Pay the electricity bill", "Water the plants", "Read 20 pages"),
        completedYesterday = listOf("Grocery shopping", "Clean the kitchen", "Back up the laptop", "Answer support emails"),
    )

    val German = Texts(
        active = listOf(
            "Die Woche planen",
            "Anna wegen des Projektstarts antworten",
            "Zahnarzttermin vereinbaren",
            "Entwurf des Quartalsberichts fertigstellen",
            "30 Minuten laufen vor dem Abendessen",
            "Geburtstagsgeschenk für Max kaufen",
            "Vermieter wegen der Heizung anrufen",
        ),
        moreActive = listOf("Reisepass verlängern", "Folien für Montag vorbereiten", "Fahrradlicht reparieren", "Belege sortieren", "Wochenendausflug planen"),
        standby = listOf("Kotlin-Grundlagen lernen", "Garage ausmisten", "Das neue Pastarezept ausprobieren"),
        completedToday = listOf("Morgendliches Dehnen", "Stromrechnung bezahlen", "Pflanzen gießen", "20 Seiten lesen"),
        completedYesterday = listOf("Wocheneinkauf", "Küche putzen", "Laptop sichern", "Support-Mails beantworten"),
    )

    private const val HISTORY_DAYS = 14
    private const val AWARDS_PER_DAY = 4

    /** Writes into a freshly created database file whose schema and metadata already exist. */
    fun write(file: File, texts: Texts, scenario: Scenario, today: LocalDate, zone: ZoneId, nowMillis: Long) {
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
                var creationOrder = 0L
                var completionOrder = 0L
                // Oldest day first; every day after the first earns LINK on its first completion.
                val lastDay = if (scenario == Scenario.Morning) 1 else 0
                for (daysAgo in HISTORY_DAYS downTo lastDay) {
                    val day = today.minusDays(daysAgo.toLong())
                    val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
                    for (index in 0 until AWARDS_PER_DAY) {
                        val ordinal = (index + 1).toLong()
                        // Today's completions sit in the hours before now; earlier days during the day.
                        val awardedAt = if (daysAgo == 0) nowMillis - (AWARDS_PER_DAY - index) * 1_800_000L else dayStart + (9 + 2 * index) * 3_600_000L
                        val link = if (ordinal == 1L && daysAgo < HISTORY_DAYS) RewardRulesV1.LINK_BONUS else 0
                        val combo = RewardRulesV1.COMBO_BONUS[ordinal] ?: 0
                        val text = when (daysAgo) {
                            0 -> texts.completedToday[index]
                            1 -> texts.completedYesterday[index]
                            else -> null
                        }
                        // Older completions belong to tasks that were deleted later; their XP stays.
                        val todoId = if (text != null) "done-$daysAgo-$index" else "deleted-$daysAgo-$index"
                        award.bindString(1, todoId)
                        award.bindLong(2, awardedAt)
                        award.bindString(3, dayKey(day))
                        award.bindLong(4, ordinal)
                        award.bindLong(5, RewardRulesV1.BASE_XP.toLong())
                        award.bindLong(6, link.toLong())
                        award.bindLong(7, combo.toLong())
                        award.bindLong(8, (RewardRulesV1.BASE_XP + link + combo).toLong())
                        award.bindLong(9, RewardRulesV1.VERSION.toLong())
                        award.executeInsert()
                        if (text != null) {
                            insert(todo, todoId, text, "completed", creationOrder++, completionOrder++, awardedAt - 86_400_000L, awardedAt)
                        }
                    }
                }
                val active = if (scenario == Scenario.Full) texts.active + texts.moreActive else texts.active
                active.forEachIndexed { index, text ->
                    insert(todo, "active-$index", text, "active", creationOrder++, null, nowMillis - (active.size - index) * 600_000L, null)
                }
                if (scenario == Scenario.Full) {
                    texts.standby.forEachIndexed { index, text ->
                        insert(todo, "standby-$index", text, "standby", creationOrder++, null, nowMillis - (texts.standby.size - index) * 300_000L, null)
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun insert(
        statement: android.database.sqlite.SQLiteStatement,
        id: String,
        text: String,
        status: String,
        creationOrder: Long,
        completionOrder: Long?,
        createdAt: Long,
        completedAt: Long?,
    ) {
        statement.bindString(1, id)
        statement.bindString(2, text)
        statement.bindString(3, status)
        statement.bindLong(4, creationOrder)
        if (completionOrder == null) statement.bindNull(5) else statement.bindLong(5, completionOrder)
        statement.bindLong(6, createdAt)
        statement.bindLong(7, completedAt ?: createdAt)
        if (completedAt == null) statement.bindNull(8) else statement.bindLong(8, completedAt)
        statement.executeInsert()
    }
}
