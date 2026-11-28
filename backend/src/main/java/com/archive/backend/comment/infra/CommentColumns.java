package com.archive.backend.comment.infra;

/** The column of the comment table naming each kind of entry, and the table holding those entries. */
enum CommentColumns {
    SOFTWARE("software", "software_id", "software"),
    RELEASE("release", "release_id", "software_release"),
    AUTHOR("author", "person_id", "person"),
    GROUP("group", "group_id", "\"group\""),
    LABEL("label", "label_id", "label");

    private final String code;
    private final String column;
    private final String table;

    CommentColumns(String code, String column, String table) {
        this.code = code;
        this.column = column;
        this.table = table;
    }

    /** The columns of the kind of entry with that code of its type. */
    static CommentColumns of(String code) {
        for (CommentColumns columns : values()) {
            if (columns.code.equals(code)) {
                return columns;
            }
        }
        throw new IllegalArgumentException("No entry of the type " + code);
    }

    String code() {
        return code;
    }

    String column() {
        return column;
    }

    String table() {
        return table;
    }
}
