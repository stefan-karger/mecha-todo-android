package stefankarger.mechatodo.domain

const val TODO_TEXT_MAX_CODE_POINTS = 280

sealed interface TodoText {
    val value: String
    val codePointLength: Int

    data class Valid(override val value: String, override val codePointLength: Int) : TodoText

    data class Invalid(
        val reason: Reason,
        override val value: String,
        override val codePointLength: Int,
    ) : TodoText

    enum class Reason { Empty, TooLong }
}

/**
 * Normalizes text the way Web V1 does: every run of ECMAScript whitespace becomes one ASCII space,
 * the ends are trimmed, and the length counts Unicode code points (IDEA section 3.1).
 *
 * Kotlin's own whitespace definitions differ from ECMAScript's, so the set is spelled out: for
 * example U+0085 and U+200B are not whitespace here.
 */
fun normalizeTodoText(input: String): TodoText {
    val collapsed = StringBuilder(input.length)
    var inWhitespace = false
    for (char in input) {
        if (isEcmaScriptWhitespace(char)) {
            if (!inWhitespace) collapsed.append(' ')
            inWhitespace = true
        } else {
            collapsed.append(char)
            inWhitespace = false
        }
    }
    val value = collapsed.toString().trim(' ')
    val length = value.codePointCount(0, value.length)
    return when {
        length == 0 -> TodoText.Invalid(TodoText.Reason.Empty, value, length)
        length > TODO_TEXT_MAX_CODE_POINTS -> TodoText.Invalid(TodoText.Reason.TooLong, value, length)
        else -> TodoText.Valid(value, length)
    }
}

/** ECMAScript WhiteSpace and LineTerminator code points. All of them lie in the Basic Multilingual Plane. */
private fun isEcmaScriptWhitespace(char: Char): Boolean = when (char.code) {
    in 0x0009..0x000D, 0x0020, 0x00A0, 0x1680, in 0x2000..0x200A,
    0x2028, 0x2029, 0x202F, 0x205F, 0x3000, 0xFEFF -> true
    else -> false
}
