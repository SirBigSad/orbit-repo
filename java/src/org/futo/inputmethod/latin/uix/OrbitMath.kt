package org.futo.inputmethod.latin.uix

// Orbit Keyboard: math answers in the suggestion bar. Added by the Orbit Keyboard fork.
// Type a sum such as "12*8" and a chip with the answer appears; tapping it types the answer.

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.futo.inputmethod.latin.uix.theme.Typography
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** What the chip shows, and what tapping it types. */
data class OrbitMathSuggestion(val label: String, val insert: String)

object OrbitMath {
    private const val ALLOWED = "0123456789.+-*/x×÷() "
    private const val OPERATORS = "+-*/x×÷"

    /**
     * Looks at the text just before the cursor. Returns an answer when that text ends in a sum,
     * or null when it does not (a plain number, a phone number, a date, ordinary words).
     */
    @JvmStatic
    fun suggest(textBeforeCursor: CharSequence?): OrbitMathSuggestion? {
        val text = textBeforeCursor?.toString() ?: return null
        val endsWithEquals = text.trimEnd().endsWith("=")
        val body = if(endsWithEquals) text.trimEnd().dropLast(1) else text

        // The sum is the longest run of digits, operators, brackets and spaces at the end
        var start = body.length
        while(start > 0 && ALLOWED.indexOf(body[start - 1]) >= 0) start--
        // "x" only counts as "times" between numbers: skip an x that is the end of a word ("box 12*8")
        if(start > 0 && body[start - 1].isLetter()) {
            while(start < body.length && !body[start].isDigit() && body[start] != '(' && body[start] != '.') start++
        }
        val expr = body.substring(start).trim()
        if(expr.length < 3 || expr.length > 40) return null
        if(!expr.last().isDigit() && expr.last() != ')') return null
        if(!expr.first().isDigit() && expr.first() != '(' && expr.first() != '-' && expr.first() != '.') return null

        val ops = expr.drop(1).filter { OPERATORS.indexOf(it) >= 0 }
        if(ops.isEmpty()) return null
        // "555-1234" and "12/25" are far more often phone numbers and dates than sums.
        // Minus and divide only count with spaces around them, or when the text ends in "=".
        val onlyAmbiguous = ops.all { it == '-' || it == '/' }
        if(onlyAmbiguous && !endsWithEquals && !Regex("\\d\\s+[-/]\\s+[\\d(.]").containsMatchIn(expr)) return null

        val value = try {
            Parser(expr).parseAll()
        } catch(e: Exception) {
            return null
        }

        val shown = format(value) ?: return null
        return OrbitMathSuggestion(
            label = "= $shown",
            insert = if(endsWithEquals) {
                if(text.endsWith(" ")) shown else " $shown"
            } else {
                if(text.endsWith(" ")) "= $shown" else " = $shown"
            }
        )
    }

    private fun format(value: BigDecimal): String? {
        val rounded = value.round(MathContext(12, RoundingMode.HALF_UP))
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        if(rounded.precision() - rounded.scale() > 15) return null
        val plain = (if(rounded.scale() < 0) rounded.setScale(0) else rounded).toPlainString()
        return if(plain == "-0") "0" else plain
    }

    // A small calculator: + - * / with brackets and a leading minus
    private class Parser(val s: String) {
        var i = 0

        fun parseAll(): BigDecimal {
            val v = sum()
            skipSpaces()
            if(i != s.length) throw IllegalArgumentException("leftover")
            return v
        }

        private fun skipSpaces() { while(i < s.length && s[i] == ' ') i++ }

        private fun sum(): BigDecimal {
            var v = product()
            while(true) {
                skipSpaces()
                if(i >= s.length) return v
                when(s[i]) {
                    '+' -> { i++; v = v.add(product()) }
                    '-' -> { i++; v = v.subtract(product()) }
                    else -> return v
                }
            }
        }

        private fun product(): BigDecimal {
            var v = unary()
            while(true) {
                skipSpaces()
                if(i >= s.length) return v
                when(s[i]) {
                    '*', 'x', '×' -> { i++; v = v.multiply(unary()) }
                    '/', '÷' -> {
                        i++
                        val d = unary()
                        if(d.signum() == 0) throw ArithmeticException("divide by zero")
                        v = v.divide(d, MathContext.DECIMAL64)
                    }
                    else -> return v
                }
            }
        }

        private fun unary(): BigDecimal {
            skipSpaces()
            if(i < s.length && s[i] == '-') { i++; return unary().negate() }
            return atom()
        }

        private fun atom(): BigDecimal {
            skipSpaces()
            if(i < s.length && s[i] == '(') {
                i++
                val v = sum()
                skipSpaces()
                if(i >= s.length || s[i] != ')') throw IllegalArgumentException("bracket")
                i++
                return v
            }
            val from = i
            while(i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if(from == i) throw IllegalArgumentException("number")
            return BigDecimal(s.substring(from, i))
        }
    }
}

/** The answer chip, drawn in the accent color at the start of the suggestion bar. */
@Composable
fun OrbitMathChip(label: String, onClick: () -> Unit) {
    val scheme = LocalKeyboardScheme.current
    Surface(
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(label, style = Typography.Body.Medium, maxLines = 1)
        }
    }
}
