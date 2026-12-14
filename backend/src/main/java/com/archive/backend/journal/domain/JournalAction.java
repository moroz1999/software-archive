package com.archive.backend.journal.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;

/** What a user did to an entry, as the journal names it (docs/domain/journal.md). */
@ValueObject
public enum JournalAction {
    SOFTWARE_CREATE("software.create"),
    SOFTWARE_UPDATE("software.update"),
    SOFTWARE_DELETE("software.delete"),
    SOFTWARE_SUPPLEMENT("software.supplement"),
    SOFTWARE_ADD_LINKS("software.add-links"),
    SOFTWARE_ADD_COMPILATION_ITEMS("software.add-compilation-items"),
    PICTURES_ADD("pictures.add"),
    PICTURES_REORDER("pictures.reorder"),
    PICTURES_DELETE("pictures.delete"),
    MANUALS_ADD("manuals.add"),
    MANUALS_REORDER("manuals.reorder"),
    MANUALS_DELETE("manuals.delete"),
    RELEASE_CREATE("release.create"),
    RELEASE_UPDATE("release.update"),
    RELEASE_DELETE("release.delete"),
    RELEASE_REPARSE_FILES("release.reparse-files"),
    PERSON_CREATE("person.create"),
    PERSON_UPDATE("person.update"),
    PERSON_DELETE("person.delete"),
    PERSON_SUPPLEMENT("person.supplement"),
    GROUP_CREATE("group.create"),
    GROUP_UPDATE("group.update"),
    GROUP_DELETE("group.delete"),
    GROUP_SUPPLEMENT("group.supplement"),
    LABEL_CREATE("label.create"),
    LABEL_UPDATE("label.update"),
    LABEL_DELETE("label.delete"),
    LABEL_ATTACH_TO_PERSON("label.attach-to-person"),
    LABEL_ATTACH_TO_GROUP("label.attach-to-group"),
    LABEL_GIVE_TO_GROUP("label.give-to-group"),
    LABEL_MAKE_PERSON("label.make-person"),
    LABEL_MAKE_GROUP("label.make-group"),
    LABEL_MERGE_INTO_PERSON("label.merge-into-person"),
    LABEL_MERGE_INTO_GROUP("label.merge-into-group"),
    LABEL_MERGE_INTO_LABEL("label.merge-into-label"),
    CATEGORY_CREATE("category.create"),
    CATEGORY_UPDATE("category.update"),
    CATEGORY_DELETE("category.delete"),
    EVENT_CREATE("event.create"),
    EVENT_UPDATE("event.update"),
    EVENT_DELETE("event.delete"),
    COMPO_CREATE("compo.create"),
    COMPO_UPDATE("compo.update"),
    COMPO_DELETE("compo.delete"),
    COMPO_ENTRY_ENTER("compo-entry.enter"),
    COMPO_ENTRY_CORRECT("compo-entry.correct"),
    COMPO_ENTRY_REMOVE("compo-entry.remove");

    private final String code;

    JournalAction(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
