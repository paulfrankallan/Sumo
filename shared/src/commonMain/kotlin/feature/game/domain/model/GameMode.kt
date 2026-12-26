package feature.game.domain.model

enum class GameMode(val stoneCount: Int) {
    SINGLE_FIGHT(1),
    FIRST_TO_THREE(3),
    FIRST_TO_FIVE(5);

    companion object {
        val DEFAULT = SINGLE_FIGHT

        fun fromStoneCount(stoneCount: Int): GameMode =
            entries.firstOrNull { it.stoneCount == stoneCount } ?: DEFAULT
    }
}
