package com.fsck.k9.mail.store.imap;


import java.util.Set;

import net.thunderbird.core.common.mail.Flag;


class UidSearchCommandBuilder {
    private String queryString;
    private boolean performFullTextSearch;
    private boolean usesUtf8;
    private Set<Flag> requiredFlags;
    private Set<Flag> forbiddenFlags;


    public UidSearchCommandBuilder queryString(String queryString) {
        this.queryString = queryString;
        return this;
    }

    public UidSearchCommandBuilder performFullTextSearch(boolean performFullTextSearch) {
        this.performFullTextSearch = performFullTextSearch;
        return this;
    }

    /**
     * Set to {@code true} if the connection already uses UTF-8. The charset must not be specified in this case.
     */
    public UidSearchCommandBuilder usesUtf8(boolean usesUtf8) {
        this.usesUtf8 = usesUtf8;
        return this;
    }

    public UidSearchCommandBuilder requiredFlags(Set<Flag> requiredFlags) {
        this.requiredFlags = requiredFlags;
        return this;
    }

    public UidSearchCommandBuilder forbiddenFlags(Set<Flag> forbiddenFlags) {
        this.forbiddenFlags = forbiddenFlags;
        return this;
    }

    public String build() {
        StringBuilder builder = new StringBuilder(Commands.UID_SEARCH);
        addCharset(builder);
        addQueryString(builder);
        addFlags(builder, requiredFlags, false);
        addFlags(builder, forbiddenFlags, true);
        return builder.toString();
    }

    private void addCharset(StringBuilder builder) {
        if (usesUtf8 || queryString == null) {
            return;
        }

        boolean isAscii = queryString.chars().allMatch(character -> character < 128);
        if (!isAscii) {
            builder.append(" CHARSET UTF-8");
        }
    }

    private void addQueryString(StringBuilder builder) {
        if (queryString == null) {
            return;
        }

        String encodedQuery = ImapUtility.encodeString(queryString);
        if (performFullTextSearch) {
            builder.append(" TEXT ").append(encodedQuery);
        } else {
            builder.append(" OR OR OR OR SUBJECT ").append(encodedQuery)
                    .append(" FROM ").append(encodedQuery)
                    .append(" TO ").append(encodedQuery)
                    .append(" CC ").append(encodedQuery)
                    .append(" BCC ").append(encodedQuery);
        }
    }

    private void addFlags(StringBuilder builder, Set<Flag> flagSet, boolean addNot) {
        if (flagSet == null || flagSet.isEmpty()) {
            return;
        }

        for (Flag flag : flagSet) {
            if (addNot) {
                builder.append(" NOT");
            }

            //noinspection EnumSwitchStatementWhichMissesCases
            switch (flag) {
                case DELETED: {
                    builder.append(" DELETED");
                    break;
                }
                case SEEN: {
                    builder.append(" SEEN");
                    break;
                }
                case ANSWERED: {
                    builder.append(" ANSWERED");
                    break;
                }
                case FLAGGED: {
                    builder.append(" FLAGGED");
                    break;
                }
                case DRAFT: {
                    builder.append(" DRAFT");
                    break;
                }
                case RECENT: {
                    builder.append(" RECENT");
                    break;
                }
                default: {
                    throw new IllegalStateException("Unsupported flag: " + flag);
                }
            }
        }
    }
}
