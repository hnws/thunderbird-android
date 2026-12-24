package net.thunderbird.feature.search.legacy

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class SearchQueryTest {

    @Test
    fun `withoutSearchSyntax() should remove syntax around words`() {
        val queries = listOf("\"newsletter", "-newsletter", "(newsletter)", "newsletter*", "\"newsletter\"")

        val results = queries.map { it.withoutSearchSyntax() }

        assertThat(results.distinct()).isEqualTo(listOf("newsletter"))
    }

    @Test
    fun `withoutSearchSyntax() should keep other characters`() {
        val query = "100% AT-2000 o'neil john@example.com"

        assertThat(query.withoutSearchSyntax()).isEqualTo(query)
    }

    @Test
    fun `withoutSearchSyntax() should keep words without other characters`() {
        assertThat("\" -".withoutSearchSyntax()).isEqualTo("\" -")
    }
}
