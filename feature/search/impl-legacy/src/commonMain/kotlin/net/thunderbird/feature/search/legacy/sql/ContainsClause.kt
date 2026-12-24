package net.thunderbird.feature.search.legacy.sql

/**
 * Builds the condition that a column contains a text, ignoring the case of letters.
 */
internal class ContainsClause private constructor(
    val selection: String,
    val selectionArgs: List<String>,
) {
    companion object {
        private const val ESCAPE_CHARACTER = '\\'
        private const val LAST_ASCII_CHAR = '\u007F'

        fun create(columnName: String, text: String): ContainsClause {
            val needsEscaping = text.any { it.isSpecialCharacter() }
            val condition = if (needsEscaping) {
                "$columnName LIKE ? ESCAPE '$ESCAPE_CHARACTER'"
            } else {
                "$columnName LIKE ?"
            }
            val variants = text.caseVariants()

            return ContainsClause(
                selection = variants.joinToString(" OR ") { condition }.let { if (variants.size > 1) "($it)" else it },
                selectionArgs = variants.map { "%${it.escape()}%" },
            )
        }

        /**
         * SQLite's LIKE only ignores the case of ASCII letters, so look for the usual spellings of other letters.
         */
        private fun String.caseVariants(): List<String> {
            if (all { it <= LAST_ASCII_CHAR }) return listOf(this)

            val lowercase = lowercase()
            val titleCase = lowercase.split(' ').joinToString(" ") { word ->
                word.replaceFirstChar { it.titlecase() }
            }
            return listOf(this, lowercase, uppercase(), titleCase).distinct()
        }

        private fun String.escape(): String = buildString {
            for (character in this@escape) {
                if (character.isSpecialCharacter()) append(ESCAPE_CHARACTER)
                append(character)
            }
        }

        private fun Char.isSpecialCharacter(): Boolean = this == '%' || this == '_' || this == ESCAPE_CHARACTER
    }
}
