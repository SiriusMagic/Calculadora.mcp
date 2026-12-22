package com.zirakusa.calculadora.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The calculator's own line icons (drawn here, 24 × 24, round strokes), for the top bar: a paper roll for the history,
 * two coins for currencies, a ruler for units, a hard hat for the trades, a small window over a big one for the floating
 * calculator, and a gear of six teeth for Ajustes. They take the tint of [androidx.compose.material3.Icon].
 */
object Glyphs {
    private fun glyph(name: String, draw: PathBuilder.() -> Unit): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round, pathBuilder = draw)
    }.build()

    /** A till roll: the paper hangs from a roll and ends in a torn edge, with three lines of sums on it. */
    val History = glyph("history") {
        moveTo(6f, 4f); lineTo(18f, 4f)
        moveTo(7f, 4f); lineTo(7f, 19f); lineTo(9f, 17.5f); lineTo(11f, 19f); lineTo(13f, 17.5f); lineTo(15f, 19f); lineTo(17f, 17.5f); lineTo(17f, 4f)
        moveTo(9.5f, 8f); lineTo(14.5f, 8f)
        moveTo(9.5f, 11f); lineTo(14.5f, 11f)
        moveTo(11.5f, 14f); lineTo(14.5f, 14f)
    }

    /** Two coins, one in front of the other. */
    val Currency = glyph("currency") {
        // Back coin: an arc peeking out on the upper left.
        moveTo(4f, 13f); arcTo(6f, 6f, 0f, true, true, 13f, 4.5f)
        // Front coin.
        moveTo(21f, 15f); arcTo(6f, 6f, 0f, true, true, 9f, 15f); arcTo(6f, 6f, 0f, true, true, 21f, 15f)
        moveTo(15f, 12.5f); lineTo(15f, 17.5f)
    }

    /** A ruler lying across, with long and short ticks. */
    val Ruler = glyph("ruler") {
        moveTo(3f, 8f); lineTo(21f, 8f); lineTo(21f, 16f); lineTo(3f, 16f); close()
        moveTo(6f, 8f); lineTo(6f, 12f)
        moveTo(9f, 8f); lineTo(9f, 10.5f)
        moveTo(12f, 8f); lineTo(12f, 12f)
        moveTo(15f, 8f); lineTo(15f, 10.5f)
        moveTo(18f, 8f); lineTo(18f, 12f)
    }

    /** A hard hat with its brim and a ridge on top. */
    val HardHat = glyph("hard_hat") {
        moveTo(5f, 16f); arcTo(7f, 7f, 0f, false, true, 19f, 16f)
        moveTo(3f, 16f); lineTo(21f, 16f); lineTo(21f, 18f); lineTo(3f, 18f); close()
        moveTo(12f, 9f); lineTo(12f, 13f)
    }

    /** A small window floating over a bigger one. */
    val Floating = glyph("floating") {
        moveTo(3f, 5f); lineTo(17f, 5f); lineTo(17f, 9f)
        moveTo(3f, 5f); lineTo(3f, 17f); lineTo(9f, 17f)
        moveTo(11f, 11f); lineTo(21f, 11f); lineTo(21f, 19f); lineTo(11f, 19f); close()
        moveTo(13f, 13.5f); lineTo(19f, 13.5f)
    }

    /** A gear: a ring and six short teeth. */
    val Gear = glyph("gear") {
        moveTo(16f, 12f); arcTo(4f, 4f, 0f, true, true, 8f, 12f); arcTo(4f, 4f, 0f, true, true, 16f, 12f)
        val teeth = listOf(0f to -1f, .866f to -.5f, .866f to .5f, 0f to 1f, -.866f to .5f, -.866f to -.5f)
        teeth.forEach { (x, y) -> moveTo(12f + x * 6f, 12f + y * 6f); lineTo(12f + x * 8.5f, 12f + y * 8.5f) }
        moveTo(14f, 12f); arcTo(2f, 2f, 0f, true, true, 10f, 12f); arcTo(2f, 2f, 0f, true, true, 14f, 12f)
    }
}
