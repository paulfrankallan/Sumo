package feature.game.domain.model

import androidx.compose.ui.geometry.Offset

/**
 * The circular arena (Dohyo) in which Rikishi compete.
 * A Rikishi is out-of-bounds when the edge of its circle touches or crosses [radius].
 */
data class ArenaWorld(
    val centre: Offset,
    val radius: Float,
    val maxBoundaryOvershoot: Float = 0f,
    val horizontalBoundaryAdjustment: Float = 0f,
) {
    fun boundaryRadiusAt(position: Offset): Float {
        val offset = position - centre
        val distanceSquared = offset.x * offset.x + offset.y * offset.y
        return if (distanceSquared > 0f) {
            radius + horizontalBoundaryAdjustment * offset.x * offset.x / distanceSquared
        } else {
            radius
        }
    }
}
