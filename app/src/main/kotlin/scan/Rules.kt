package com.cleancore.app.scan

import org.json.JSONException
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** The number in `rules.json`. Another one is for another version of the app. */
private const val FORMAT = 1
private const val FEWEST_DAYS = 30
private const val MOST_DAYS = 3_650
private const val LONGEST_NAME = 80

/** A folder where only junk gathers. */
data class JunkFolder(
    /** From the top of the storage, in small letters. */
    val folder: String,
    val days: Int,
)

/**
 * What `rules.json` knows. A rule can only say whose a folder is, or that one gathers junk: both are never ticked, go
 * to the bin, and pass the guard. A rule about a folder that every phone has is not taken at all.
 */
data class Rules(
    /** The name of a folder at the top, and all apps that share it. */
    val folders: Map<String, List<String>> = emptyMap(),
    val junk: List<JunkFolder> = emptyList(),
) {
    /** [other] adds to these, and cannot take one away. */
    operator fun plus(other: Rules) =
        Rules(
            (folders.keys + other.folders.keys).associateWith { name ->
                (folders[name].orEmpty() + other.folders[name].orEmpty()).distinct()
            },
            (junk + other.junk).distinctBy { it.folder },
        )
}

/** Null when it is not a list of rules. One strange rule is left out, and the others count. */
fun rulesIn(text: String): Rules? =
    try {
        val json = JSONObject(text)
        if (json.getInt("format") == FORMAT) Rules(foldersIn(json), junkIn(json)) else null
    } catch (_: JSONException) {
        null
    }

private fun foldersIn(json: JSONObject): Map<String, List<String>> {
    val folders = json.getJSONObject("folders")
    return folders
        .keys()
        .asSequence()
        .filter { '/' !in it && mayName(it) }
        .associateWith { name ->
            val apps = folders.getJSONArray(name)
            (0 until apps.length()).map(apps::getString)
        }.filterValues { it.isNotEmpty() }
}

private fun junkIn(json: JSONObject): List<JunkFolder> {
    val all = json.getJSONArray("junk")
    return (0 until all.length())
        .map(all::getJSONObject)
        .map { JunkFolder(it.getString("folder").lowercase(), it.getInt("days")) }
        .filter { mayName(it.folder) && it.days in FEWEST_DAYS..MOST_DAYS }
}

private fun mayName(folder: String): Boolean {
    val parts = folder.split('/')
    return folder.length <= LONGEST_NAME &&
        parts.none { it.isBlank() || it == "." || it == ".." } &&
        parts.first().lowercase() !in Kinds.standard &&
        parts.first() != Scanner.OWN_FOLDER.lowercase()
}

/** Files in the folders of [Rules.junk]. */
class KnownFinder(
    private val rules: Rules,
    private val owners: Owners,
    private val now: Long,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        seen.files.filter(::isJunk).map { it.asFinding(Group.OLD, Why.KNOWN) }

    private fun isJunk(file: FileSeen) =
        rules.junk.any {
            file.place.key.startsWith("${it.folder}/") && file.changed < now - TimeUnit.DAYS.toMillis(it.days.toLong())
        } &&
            !owners.isInstalled(file.place)
}
