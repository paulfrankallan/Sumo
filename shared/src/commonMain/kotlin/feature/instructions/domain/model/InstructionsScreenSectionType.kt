package feature.instructions.domain.model

import org.jetbrains.compose.resources.StringResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.instructions_getting_started_title
import sumo.shared.generated.resources.instructions_movement_title
import sumo.shared.generated.resources.instructions_power_moves_title
import sumo.shared.generated.resources.instructions_winning_title

enum class InstructionsScreenSectionType(val label: StringResource) {
    GettingStarted(Res.string.instructions_getting_started_title),
    Movement(Res.string.instructions_movement_title),
    PowerMoves(Res.string.instructions_power_moves_title),
    Winning(Res.string.instructions_winning_title),
}