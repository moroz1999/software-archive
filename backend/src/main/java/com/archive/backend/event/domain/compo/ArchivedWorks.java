package com.archive.backend.event.domain.compo;

import com.archive.backend.software.domain.SoftwareId;

/** Whether a work is in the archive; it stays there while its new entry is being stored. */
public interface ArchivedWorks {

    boolean holds(SoftwareId software);
}
