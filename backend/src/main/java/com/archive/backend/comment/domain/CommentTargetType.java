package com.archive.backend.comment.domain;

import com.archive.backend.author.domain.AuthorNotFoundException;
import com.archive.backend.group.domain.GroupNotFoundException;
import com.archive.backend.label.domain.LabelNotFoundException;
import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.NotFoundException;
import com.archive.backend.software.domain.ReleaseNotFoundException;
import com.archive.backend.software.domain.SoftwareNotFoundException;

/** What a comment can be left on (docs/domain/comments.md). */
@ValueObject
public enum CommentTargetType {
    SOFTWARE("software"),
    RELEASE("release"),
    AUTHOR("author"),
    GROUP("group"),
    LABEL("label");

    private final String code;

    CommentTargetType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** What is answered when an entry of this kind is not in the archive. */
    public NotFoundException notFound() {
        return switch (this) {
            case SOFTWARE -> new SoftwareNotFoundException();
            case RELEASE -> new ReleaseNotFoundException();
            case AUTHOR -> new AuthorNotFoundException();
            case GROUP -> new GroupNotFoundException();
            case LABEL -> new LabelNotFoundException();
        };
    }
}
