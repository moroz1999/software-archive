package com.archive.backend.software.domain;

/** Whether a work has recorded competition results, which keep it in the archive. */
public interface SoftwareResults {

    boolean recordedFor(SoftwareId software);
}
