package net.thunderbird.feature.search.legacy

private val LEADING_CHARACTERS = charArrayOf('"', '(', '*', '-', '+')
private val TRAILING_CHARACTERS = charArrayOf('"', ')', '*')

/**
 * Removes characters around the words of a search query that people type out of habit from other search engines, or by
 * accident, e.g. a single quotation mark. Searching for them would only hide results.
 *
 * Words that only consist of these characters are kept.
 */
fun String.withoutSearchSyntax(): String {
    return split(' ')
        .filter { it.isNotEmpty() }
        .joinToString(" ") { word ->
            word.trimStart(*LEADING_CHARACTERS).trimEnd(*TRAILING_CHARACTERS).ifEmpty { word }
        }
}
