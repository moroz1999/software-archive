package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.error.ConflictException;

public class CompoEntryDuplicateException extends ConflictException {

    private static final long serialVersionUID = 1L;

    public CompoEntryDuplicateException() {
        super("compo.entry-duplicate", "The work is entered in the compo already.", "software");
    }
}
