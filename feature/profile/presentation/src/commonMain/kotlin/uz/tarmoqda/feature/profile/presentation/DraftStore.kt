package uz.tarmoqda.feature.profile.presentation

import androidx.lifecycle.SavedStateHandle

/**
 * String-typed draft persistence on top of [SavedStateHandle] for editor screens,
 * so in-progress form input survives Android process death.
 *
 * Everything is stored as strings to stay inside the platform-portable subset of
 * SavedState value types; callers stringify/parse numbers and booleans themselves.
 * A draft only "exists" after the first [write], letting editors distinguish
 * process-death restoration from a fresh open; [clear] marks the draft consumed
 * (after a successful save or an explicit discard) without touching stale fields.
 */
internal class DraftStore(private val handle: SavedStateHandle, private val prefix: String) {
    val exists: Boolean get() = handle.get<String>(key(EXISTS)) == "1"

    fun read(field: String): String = handle.get<String>(key(field)).orEmpty()

    fun write(vararg fields: Pair<String, String>) {
        handle[key(EXISTS)] = "1"
        for ((name, value) in fields) handle[key(name)] = value
    }

    fun clear() {
        handle[key(EXISTS)] = "0"
    }

    private fun key(field: String) = "$prefix.$field"

    private companion object {
        const val EXISTS = "exists"
    }
}

/** Joins/splits chip-style value lists for [DraftStore]. The unit separator (U+001F) cannot be typed from a keyboard. */
internal fun List<String>.joinDraft(): String = joinToString(LIST_SEPARATOR)
internal fun String.splitDraft(): List<String> = split(LIST_SEPARATOR).filter(String::isNotEmpty)
private const val LIST_SEPARATOR = "\u001F"
