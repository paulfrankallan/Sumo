package feature.common.events

import org.jetbrains.compose.resources.StringResource

class DialogEvent(
    override val id: String,
    val title: StringResource? = null,
    val body: StringResource? = null,
    val positiveButton: DialogButton? = null,
    val negativeButton: DialogButton? = null,
    val isCancelable: Boolean = true,
) : Event(id)

data class DialogButton(
    val ctaLabel: StringResource? = null,
    val action: (() -> Unit)? = null,
)
