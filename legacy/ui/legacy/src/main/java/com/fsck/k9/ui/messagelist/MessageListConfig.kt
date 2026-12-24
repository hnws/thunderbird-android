package com.fsck.k9.ui.messagelist

import app.k9mail.legacy.message.controller.MessageReference
import net.thunderbird.core.android.account.SortType
import net.thunderbird.feature.search.legacy.LocalMessageSearch

/**
 * @property remoteSearchResults The server IDs of the messages a search on the server has found. They are part of the
 *   list even if [search] doesn't find them, e.g. because the text of a message hasn't been downloaded yet.
 */
data class MessageListConfig(
    val search: LocalMessageSearch,
    val showingThreadedList: Boolean,
    val sortType: SortType,
    val sortAscending: Boolean,
    val sortDateAscending: Boolean,
    val activeMessage: MessageReference?,
    val sortOverrides: Map<MessageReference, MessageSortOverride>,
    val remoteSearchResults: Set<String> = emptySet(),
)

data class MessageSortOverride(
    val isRead: Boolean,
    val isStarred: Boolean,
)
