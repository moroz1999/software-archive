package com.archive.backend.software.app;

import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;
import java.util.List;

/** Every manual of the software, in its new order. */
public record ReorderManualsCommand(Actor actor, SoftwareId softwareId, List<ManualId> order) {

    public ReorderManualsCommand {
        order = List.copyOf(order);
    }
}
