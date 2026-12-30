package com.cleancore.app.cache

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources

/** The page of Android itself for the size of an app is called like this in its code, for years. */
private val STORAGE = setOf("storage_settings_for_app", "storage_label", "storage_settings")
private const val MIUI = "com.miui.securitycenter"

/** Longer ones are questions and explanations, not buttons. */
private const val LONGEST = 40

/** An app has several kinds of values, and thousands of texts. It ends at the first number without a name. */
private const val MOST_KINDS = 40
private const val MOST_TEXTS = 30_000

/** Asks the settings app of this phone for its own words, so it works in every language. */
fun readWords(context: Context): Words {
    val cache = HashSet(KNOWN_CACHE)
    val storage = HashSet(KNOWN_STORAGE)
    val menu = HashSet<String>()
    SETTINGS_APPS.forEach { id ->
        val texts = textsOf(context, id) ?: return@forEach
        texts.forEach { (name, text) ->
            when {
                isCacheName(name) -> cache += text
                name in STORAGE -> storage += text
                id == MIUI && isMenuName(name) -> menu += text
            }
        }
    }
    val yes = setOf(Resources.getSystem().getString(android.R.string.ok), "OK")
    return Words(cache - menu, storage - menu, menu - storage, yes)
}

/** `clear_cache_btn_text`, and what brands call it. A name that is about more than the cache is not one. */
internal fun isCacheName(name: String) = "clear" in name && "cache" in name && OTHER_THINGS.none { it in name }

internal fun isMenuName(name: String) = "clear" in name && "data" in name && OTHER_THINGS.none { it in name - "data" }

private operator fun String.minus(part: String) = replace(part, "")

private val OTHER_THINGS = setOf("data", "all", "user", "dalvik", "defaults", "title", "message", "summary", "failed")

/** For a phone that hides its texts. */
private val KNOWN_STORAGE =
    setOf("Storage & cache", "Storage and cache", "Storage", "נפח אחסון ומטמון", "אחסון ומטמון", "אחסון")
private val KNOWN_CACHE = setOf("Clear cache", "ניקוי המטמון", "ניקוי מטמון", "נקה מטמון", "נקה את המטמון")

/** The names and texts of another app, in the language of the phone and not in the one chosen for CleanCore. */
@SuppressLint("DiscouragedApi")
private fun textsOf(
    context: Context,
    id: String,
): List<Pair<String, String>>? =
    try {
        val phone = Configuration(Resources.getSystem().configuration)
        val texts = context.createPackageContext(id, 0).createConfigurationContext(phone).resources
        val kind =
            (1..MOST_KINDS).firstOrNull {
                nameOf(texts, idOf(it, 0)) { r, n -> r.getResourceTypeName(n) } ==
                    "string"
            }
        kind
            ?.let { (0 until MOST_TEXTS).asSequence().map { entry -> idOf(kind, entry) } }
            ?.map { it to nameOf(texts, it, Resources::getResourceEntryName) }
            ?.takeWhile { it.second != null }
            ?.filter { (_, name) -> name != null && (name in STORAGE || "clear" in name) }
            ?.map { (number, name) -> name.orEmpty() to texts.getText(number).toString().trim() }
            ?.filter { (_, text) -> text.length in 1..LONGEST }
            ?.toList()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: SecurityException) {
        null
    }

private fun idOf(
    kind: Int,
    entry: Int,
) = (0x7f shl 24) or (kind shl 16) or entry

private fun nameOf(
    texts: Resources,
    number: Int,
    ask: (Resources, Int) -> String,
): String? =
    try {
        ask(texts, number)
    } catch (_: Resources.NotFoundException) {
        null
    }
