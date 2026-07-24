package dev.tyler.chess.ui

import dev.tyler.chess.bot.Bot

/** New-game color choice that resolves to a random side at creation time. */
const val COLOR_RANDOM = 2

data class NewGameSpec(val colorChoice: Int, val level: Int)

// Working names per the charter; final naming happens at M4. Never ELO.
fun levelName(level: Int): String = when (level) {
    Bot.LEVEL_FAIR -> "Fair"
    Bot.LEVEL_STRONG -> "Strong"
    else -> "Gentle"
}
