package dev.yuyuyuyuyu.leafarium.ui.tree

private const val LONGEST_NAME = 50
private val handlePattern = Regex("^[A-Za-z0-9_]{1,30}$")

data class ChosenTree(
    val name: String,
    val handle: String,
) {
    val nameFailure: String?
        get() =
            when {
                name.isEmpty() -> "Enter your name."
                name.length > LONGEST_NAME -> "Use $LONGEST_NAME characters or fewer."
                else -> null
            }

    val handleFailure: String?
        get() = if (handlePattern.matches(handle)) null else "Use up to 30 letters, numbers, or underscores."
}

fun chosenTreeFrom(
    typedName: CharSequence,
    typedHandle: CharSequence,
): ChosenTree =
    ChosenTree(
        name = typedName.toString().trim(),
        handle = typedHandle.toString().trim().removePrefix("@"),
    )
