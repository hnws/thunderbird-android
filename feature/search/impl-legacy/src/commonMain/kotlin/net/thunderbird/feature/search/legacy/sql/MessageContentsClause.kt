package net.thunderbird.feature.search.legacy.sql

import net.thunderbird.feature.search.legacy.withoutSearchSyntax

/**
 * Builds the condition that finds messages by the text of their body.
 *
 * The query is what the user typed, so nothing in it is treated as search syntax, except that words in double quotes
 * have to appear next to each other. All words have to appear in the text.
 *
 * - Words are looked up in the full-text index and match the start of a word in the text.
 * - Words with other characters than ASCII letters and digits are compared with the text itself, because the index only
 *   splits text into words at ASCII characters and only ignores the case of ASCII letters. For example it treats a
 *   whole Chinese sentence as one word.
 */
internal class MessageContentsClause private constructor(
    val selection: String,
    val selectionArgs: List<String>,
) {
    companion object {
        private val TERM_REGEX = "\"([^\"]+)\"|[^\\s\"]+".toRegex()
        private const val FIRST_NON_ASCII_CHAR = '\u0080'

        fun create(query: String): MessageContentsClause {
            val indexTerms = mutableListOf<String>()
            val textTerms = mutableListOf<String>()
            val symbolTerms = mutableListOf<String>()

            for (match in TERM_REGEX.findAll(query)) {
                val phrase = match.groupValues[1]
                val isPhrase = phrase.isNotEmpty()
                val term = if (isPhrase) phrase.trim() else match.value.withoutSearchSyntax()
                val words = term.splitToWords()

                when {
                    term.any { it >= FIRST_NON_ASCII_CHAR } -> textTerms += term

                    words.isEmpty() -> symbolTerms += term

                    isPhrase -> indexTerms += "\"${words.joinToString(" ")}\""

                    else -> {
                        indexTerms += "\"${words.joinToString(" ")}*\""
                        // The index doesn't contain symbols
                        if (words.singleOrNull() != term) textTerms += term
                    }
                }
            }

            if (indexTerms.isEmpty() && textTerms.isEmpty()) {
                textTerms += symbolTerms.filter { it.isNotEmpty() }.ifEmpty { listOf(query) }
            }

            return create(indexTerms, textTerms)
        }

        private fun create(indexTerms: List<String>, textTerms: List<String>): MessageContentsClause {
            val textClauses = textTerms.map { ContainsClause.create("fulltext", it) }
            val conditions = buildList {
                if (indexTerms.isNotEmpty()) add("fulltext MATCH ?")
                addAll(textClauses.map { it.selection })
            }

            return MessageContentsClause(
                selection = "messages.id IN (SELECT docid FROM messages_fulltext WHERE " +
                    "${conditions.joinToString(" AND ")})",
                selectionArgs = buildList {
                    if (indexTerms.isNotEmpty()) add(indexTerms.joinToString(" "))
                    addAll(textClauses.flatMap { it.selectionArgs })
                },
            )
        }

        private fun String.splitToWords(): List<String> {
            return map { if (it.isAsciiLetterOrDigit()) it else ' ' }
                .joinToString("")
                .split(' ')
                .filter { it.isNotEmpty() }
        }

        private fun Char.isAsciiLetterOrDigit(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'
    }
}
