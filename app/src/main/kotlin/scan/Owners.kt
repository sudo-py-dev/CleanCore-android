package com.cleancore.app.scan

private const val APP_FOLDERS = "android/media"

/** Every phone has far more apps than this. Fewer means that Android did not tell all of them. */
internal const val FEWEST_APPS = 20

sealed interface Owner {
    data object Installed : Owner

    data object Gone : Owner

    /** Nobody knows whose folder it is, so nothing is said about it. */
    data object Unknown : Owner
}

/** Whose folder is it? It says "gone" only when it is sure. */
class Owners(
    private val installed: Set<String>,
    /** Folders with a name of their own, with all apps that share one. */
    private val known: Map<String, List<String>>,
) {
    private val knowsAll = installed.size >= FEWEST_APPS

    /** [place] is the folder of the app itself, not one in it. */
    fun of(place: Place): Owner {
        val apps =
            when {
                place.folder.equals(APP_FOLDERS, ignoreCase = true) -> listOf(place.name)
                place.folder.isNotEmpty() -> return Owner.Unknown
                place.name in known -> known.getValue(place.name)
                APP_ID.matches(place.name) -> listOf(place.name)
                else -> return Owner.Unknown
            }
        return when {
            apps.any { it in installed } -> Owner.Installed
            knowsAll -> Owner.Gone
            else -> Owner.Unknown
        }
    }

    /** The folder of an app that this place is in, or is. */
    fun homeOf(place: Place): Place? {
        val names = place.inside.split('/')
        val depth = if (place.key.startsWith("$APP_FOLDERS/")) 3 else 1
        return if (names.size < depth) null else Place(place.root, names.take(depth).joinToString("/"))
    }

    fun isInstalled(place: Place) = homeOf(place)?.let(::of) == Owner.Installed

    private companion object {
        /** A name like com.example.app. A folder with one dot, such as "Trip.2024", is not one. */
        val APP_ID = Regex("(com|org|net|io|de|me|app|dev)(\\.[A-Za-z][A-Za-z0-9_]*){2,}")
    }
}
