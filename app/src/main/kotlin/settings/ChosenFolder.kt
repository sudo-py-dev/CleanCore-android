package com.cleancore.app.settings

private const val MAIN = "primary:"
private const val RAW = "raw:"

/**
 * Android's folder picker gives an id, not a way: `primary:Download/Taxes`, or `1A2B-3C4D:Photos` on a memory card.
 * Null for a folder that is not in [roots], and for a whole storage, because then nothing would be left to look at.
 */
fun pathOf(
    id: String,
    roots: List<String>,
): String? {
    val path =
        when {
            id.startsWith(RAW) -> id.removePrefix(RAW)
            id.startsWith(MAIN) -> roots.firstOrNull()?.let { "$it/${id.removePrefix(MAIN)}" }
            ':' in id ->
                roots
                    .find {
                        it.endsWith(
                            "/${id.substringBefore(':')}",
                        )
                    }?.let { "$it/${id.substringAfter(':')}" }
            else -> null
        }
    return path?.trimEnd('/')?.takeIf { way -> roots.any { way.startsWith("$it/") } }
}
