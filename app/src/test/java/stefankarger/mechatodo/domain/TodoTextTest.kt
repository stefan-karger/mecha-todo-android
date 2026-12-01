package stefankarger.mechatodo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.text.Normalizer

/** Parity with Web V1 tests/domain/todo-text.spec.ts plus the exact ECMAScript whitespace set. */
class TodoTextTest {
    private fun c(code: Int) = String(Character.toChars(code))

    private val robot = c(0x1F916)

    @Test
    fun `collapses multiline paste and unusual JavaScript whitespace`() {
        val input = "${c(0xFEFF)}  Repair\n\r\tleft${c(0xA0)}${c(0x2003)}arm  ${c(0xFEFF)}"
        assertEquals(TodoText.Valid("Repair left arm", 15), normalizeTodoText(input))
    }

    @Test
    fun `preserves casing and Unicode composition`() {
        val decomposed = "Cafe${c(0x301)}"
        val composed = "CAF${c(0xC9)}"
        val result = normalizeTodoText("  $decomposed vs $composed  ")

        assertEquals(TodoText.Valid("$decomposed vs $composed", 13), result)
        assertNotEquals(result.value, Normalizer.normalize(result.value, Normalizer.Form.NFC))
    }

    @Test
    fun `whitespace only is empty`() {
        assertEquals(TodoText.Invalid(TodoText.Reason.Empty, "", 0), normalizeTodoText(" \n\t${c(0xA0)} "))
    }

    @Test
    fun `one emoji is one code point`() {
        assertEquals(TodoText.Valid(robot, 1), normalizeTodoText(robot))
    }

    @Test
    fun `accepts exactly 280 code points`() {
        val value = robot.repeat(TODO_TEXT_MAX_CODE_POINTS)
        assertEquals(TodoText.Valid(value, 280), normalizeTodoText(value))
    }

    @Test
    fun `rejects 281 code points without truncating`() {
        val value = robot.repeat(TODO_TEXT_MAX_CODE_POINTS + 1)
        assertEquals(TodoText.Invalid(TodoText.Reason.TooLong, value, 281), normalizeTodoText(value))
    }

    @Test
    fun `accepts 280 ASCII characters and rejects 281`() {
        assertEquals(280, (normalizeTodoText("a".repeat(280)) as TodoText.Valid).codePointLength)
        assertEquals(TodoText.Reason.TooLong, (normalizeTodoText("a".repeat(281)) as TodoText.Invalid).reason)
    }

    @Test
    fun `duplicate normalized text is valid`() {
        assertEquals(normalizeTodoText("Calibrate sensors"), normalizeTodoText("  Calibrate\t sensors  "))
    }

    @Test
    fun `a family emoji counts every code point`() {
        val family = c(0x1F468) + c(0x200D) + c(0x1F469) + c(0x200D) + c(0x1F467)
        assertEquals(TodoText.Valid(family, 5), normalizeTodoText(family))
    }

    @Test
    fun `every ECMAScript whitespace character becomes a space`() {
        val whitespace = (0x09..0x0D) + listOf(0x20, 0xA0, 0x1680) + (0x2000..0x200A) +
            listOf(0x2028, 0x2029, 0x202F, 0x205F, 0x3000, 0xFEFF)
        for (code in whitespace) {
            assertEquals("U+%04X".format(code), TodoText.Valid("a b", 3), normalizeTodoText("a${c(code)}b"))
        }
    }

    @Test
    fun `U+0085 and U+200B are not whitespace`() {
        for (code in listOf(0x85, 0x200B)) {
            val text = "a${c(code)}b"
            assertEquals("U+%04X".format(code), TodoText.Valid(text, 3), normalizeTodoText(text))
        }
    }
}
