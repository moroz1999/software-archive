package com.archive.backend.software.app;

import com.archive.backend.software.domain.ManualFileRepository;
import com.archive.backend.software.domain.ManualsDiscarded;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/** Deletes the files of manuals gone from the archive, once the change that discarded them commits. */
@Service
@RequiredArgsConstructor
public class DiscardManualFilesHandler {

    private final ManualFileRepository files;

    @EventListener
    public void on(ManualsDiscarded discarded) {
        files.discard(discarded.manuals());
    }
}
