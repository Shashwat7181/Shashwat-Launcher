package com.example.util

import java.text.DecimalFormat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Lightweight, safe recursive-descent mathematical expression evaluator used by
 * Universal Instant Search and the Glance Feed Quick Calculator card.
 *
 * Supports +, -, *, /, %, ^, parentheses, pi, e, and scientific functions
 * (sin, cos, tan in degrees, sqrt, log, ln). Never executes dynamic code.
 */
object MathEvaluator {

  private val formatter = DecimalFormat("#.######")

  fun evaluateFormatted(rawExpression: String): String? {
    val sanitized =
      rawExpression
        .trim()
        .replace('×', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace("π", "pi")
        .replace("√", "sqrt")
        .replace(" ", "")

    if (sanitized.isEmpty()) return null
    val hasOperatorOrFunc =
      sanitized.any { it in "+-*/%^()" } ||
        listOf("sin", "cos", "tan", "sqrt", "log", "ln", "pi").any { sanitized.contains(it, true) }
    if (!hasOperatorOrFunc) return null

    val result = evaluate(sanitized) ?: return null
    if (result.isNaN() || result.isInfinite()) return null
    return if (result % 1.0 == 0.0 && kotlin.math.abs(result) < 1e12) {
      result.toLong().toString()
    } else {
      formatter.format(result)
    }
  }

  fun evaluate(input: String): Double? {
    return try {
      val parser = Parser(input.lowercase())
      val value = parser.parseExpression()
      if (parser.pos < parser.str.length) null else value
    } catch (_: Exception) {
      null
    }
  }

  private class Parser(val str: String) {
    var pos: Int = -1
    var ch: Int = -1

    init {
      nextChar()
    }

    fun nextChar() {
      ch = if (++pos < str.length) str[pos].code else -1
    }

    fun eat(charToEat: Int): Boolean {
      while (ch == ' '.code) nextChar()
      if (ch == charToEat) {
        nextChar()
        return true
      }
      return false
    }

    fun parseExpression(): Double {
      var x = parseTerm()
      while (true) {
        x =
          when {
            eat('+'.code) -> x + parseTerm()
            eat('-'.code) -> x - parseTerm()
            else -> return x
          }
      }
    }

    fun parseTerm(): Double {
      var x = parseFactor()
      while (true) {
        x =
          when {
            eat('*'.code) -> x * parseFactor()
            eat('/'.code) -> {
              val divisor = parseFactor()
              if (divisor == 0.0) return Double.NaN
              x / divisor
            }
            eat('%'.code) -> x % parseFactor()
            else -> return x
          }
      }
    }

    fun parseFactor(): Double {
      if (eat('+'.code)) return parseFactor()
      if (eat('-'.code)) return -parseFactor()

      var x: Double
      val startPos = pos
      when {
        eat('('.code) -> {
          x = parseExpression()
          if (!eat(')'.code)) throw IllegalArgumentException("Unclosed parenthesis")
        }
        ch in '0'.code..'9'.code || ch == '.'.code -> {
          while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
          x = str.substring(startPos, pos).toDouble()
        }
        ch in 'a'.code..'z'.code -> {
          while (ch in 'a'.code..'z'.code) nextChar()
          val name = str.substring(startPos, pos)
          x =
            when (name) {
              "pi" -> PI
              "e" -> kotlin.math.E
              "sqrt" -> sqrt(parseFactor())
              "sin" -> sin(Math.toRadians(parseFactor()))
              "cos" -> cos(Math.toRadians(parseFactor()))
              "tan" -> tan(Math.toRadians(parseFactor()))
              "log" -> log10(parseFactor())
              "ln" -> ln(parseFactor())
              else -> throw IllegalArgumentException("Unknown identifier: $name")
            }
        }
        else -> throw IllegalArgumentException("Unexpected character")
      }

      if (eat('^'.code)) x = x.pow(parseFactor())
      return x
    }
  }
}
