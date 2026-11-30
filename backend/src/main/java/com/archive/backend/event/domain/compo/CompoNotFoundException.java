package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.error.NotFoundException;

public class CompoNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public CompoNotFoundException() {
        super("compo.not-found", "Compo not found.");
    }
}
