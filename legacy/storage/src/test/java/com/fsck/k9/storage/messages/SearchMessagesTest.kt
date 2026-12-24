package com.fsck.k9.storage.messages

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import com.fsck.k9.storage.RobolectricTest
import net.thunderbird.feature.account.AccountIdFactory
import net.thunderbird.feature.search.legacy.SearchConditionTreeNode
import net.thunderbird.feature.search.legacy.api.MessageSearchField
import net.thunderbird.feature.search.legacy.api.SearchAttribute
import net.thunderbird.feature.search.legacy.api.SearchCondition
import net.thunderbird.feature.search.legacy.sql.SqlWhereClause
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Runs the conditions a search creates against a real database.
 */
class SearchMessagesTest : RobolectricTest() {
    private lateinit var sqliteDatabase: SQLiteDatabase
    private lateinit var testSubject: RetrieveMessageListOperations

    @Before
    fun setUp() {
        sqliteDatabase = createDatabase()
        testSubject = RetrieveMessageListOperations(
            createLockableDatabaseMock(sqliteDatabase),
            AccountIdFactory.create(),
        )
    }

    @After
    fun tearDown() {
        sqliteDatabase.close()
    }

    @Test
    fun `characters of the full-text syntax should not break the search`() {
        createMessage(subject = "The \"newsletter -draft (new", text = "nothing")

        val queries = listOf("\"newsletter", "-draft", "(new", "\"", "-", "*", "'")

        for (query in queries.take(3)) {
            assertThat(search(query), name = query).containsExactlyInAnyOrder("The \"newsletter -draft (new")
        }
        for (query in queries) {
            search(query)
        }
    }

    @Test
    fun `text should be found by the start of a word`() {
        createMessage(subject = "1", text = "Please pay the Invoices")

        assertThat(search("invoic")).containsExactlyInAnyOrder("1")
        assertThat(search("invoic pay")).containsExactlyInAnyOrder("1")
        assertThat(search("invoic missing")).isEmpty()
    }

    @Test
    fun `stray syntax characters should be ignored in the text`() {
        createMessage(subject = "1", text = "Your newsletter")

        assertThat(search("\"newsletter")).containsExactlyInAnyOrder("1")
        assertThat(search("-newsletter")).containsExactlyInAnyOrder("1")
        assertThat(search("your (newsletter)")).containsExactlyInAnyOrder("1")
    }

    @Test
    fun `text in quotes should be found as phrase`() {
        createMessage(subject = "1", text = "Please pay the invoice")
        createMessage(subject = "2", text = "The invoice says: please pay")

        assertThat(search("\"pay the invoice\"")).containsExactlyInAnyOrder("1")
    }

    @Test
    fun `text should be found by words with symbols`() {
        createMessage(subject = "1", text = "Contact john@example.com or o'neil")
        createMessage(subject = "2", text = "john example.com")

        assertThat(search("john@example.com")).containsExactlyInAnyOrder("1")
        assertThat(search("O'Neil")).containsExactlyInAnyOrder("1")
    }

    @Test
    fun `text should be found by part of a Chinese sentence`() {
        createMessage(subject = "1", text = "明天下午三点开会讨论项目预算")

        assertThat(search("项目")).containsExactlyInAnyOrder("1")
        assertThat(search("会议")).isEmpty()
    }

    @Test
    fun `case of letters outside of ASCII should be ignored`() {
        createMessage(subject = "Über uns", text = "nothing")
        createMessage(subject = "2", text = "Der Weg über den Fluss")

        assertThat(search("über")).containsExactlyInAnyOrder("Über uns", "2")
        assertThat(search("ÜBER")).containsExactlyInAnyOrder("Über uns", "2")
    }

    @Test
    fun `percent sign and underscore should not be wildcards`() {
        createMessage(subject = "100% free", text = "nothing")
        createMessage(subject = "1000 things", text = "100 of them")
        createMessage(subject = "file_name", text = "nothing")
        createMessage(subject = "filename", text = "file name")

        assertThat(search("100%")).containsExactlyInAnyOrder("100% free")
        assertThat(search("file_name")).containsExactlyInAnyOrder("file_name")
    }

    private fun search(query: String): List<String?> {
        val conditions = SearchConditionTreeNode
            .Builder(SearchCondition(MessageSearchField.SUBJECT, SearchAttribute.CONTAINS, query))
            .or(SearchCondition(MessageSearchField.MESSAGE_CONTENTS, SearchAttribute.CONTAINS, query))
            .build()
        val whereClause = SqlWhereClause.Builder().withConditions(conditions).build()

        return testSubject.getMessages(
            selection = whereClause.selection,
            selectionArgs = whereClause.selectionArgs.toTypedArray(),
            sortOrder = "date DESC",
        ) { it.subject }
    }

    private fun createMessage(subject: String, text: String) {
        val folderId = sqliteDatabase.createFolder()
        val messageId = sqliteDatabase.createMessage(folderId, uid = subject, subject = subject)
        sqliteDatabase.createThread(messageId)
        val values = ContentValues().apply {
            put("docid", messageId)
            put("fulltext", text)
        }
        sqliteDatabase.insert("messages_fulltext", null, values)
    }
}
