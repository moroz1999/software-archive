package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.Title;
import com.archive.backend.shared.domain.ddd.ValueObject;

/** The official title of a compo, as printed by its event. */
@ValueObject
public final class CompoTitle extends Title {

    public CompoTitle(String value) {
        super(value);
    }
}
