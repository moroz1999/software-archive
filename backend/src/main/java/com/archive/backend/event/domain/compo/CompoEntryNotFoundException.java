package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.error.NotFoundException;

public class CompoEntryNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public CompoEntryNotFoundException() {
        super("compo.entry-not-found", "Entry not found.");
    }
}
