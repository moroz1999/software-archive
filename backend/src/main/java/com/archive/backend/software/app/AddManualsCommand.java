package com.archive.backend.software.app;

import com.archive.backend.software.domain.ManualUpload;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;
import java.util.List;

/** Manuals for the software, after those it has. */
public record AddManualsCommand(Actor actor, SoftwareId softwareId, List<ManualUpload> uploads) {

    public AddManualsCommand {
        uploads = List.copyOf(uploads);
    }
}
