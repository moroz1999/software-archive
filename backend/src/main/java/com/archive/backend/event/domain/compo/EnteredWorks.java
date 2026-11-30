package com.archive.backend.event.domain.compo;

import com.archive.backend.software.domain.SoftwareId;

/** Checks a work entered in a compo against the archive. */
public class EnteredWorks {

    private final ArchivedWorks works;

    public EnteredWorks(ArchivedWorks works) {
        this.works = works;
    }

    public EnteredWork of(SoftwareId software) {
        if (!works.holds(software)) {
            throw new CompoSoftwareUnknownException();
        }
        return new EnteredWork(software);
    }
}
