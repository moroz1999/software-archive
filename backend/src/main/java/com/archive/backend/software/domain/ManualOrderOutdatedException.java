package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.error.ConflictException;

/** The order does not name exactly the manuals there are: they changed since it was chosen. */
public class ManualOrderOutdatedException extends ConflictException {

    private static final long serialVersionUID = 1L;

    public ManualOrderOutdatedException() {
        super("manual.order-outdated", "The manuals have changed; choose their order again.");
    }
}
