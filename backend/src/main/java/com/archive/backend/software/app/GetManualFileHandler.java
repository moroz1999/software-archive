package com.archive.backend.software.app;

import com.archive.backend.software.domain.ManualNotFoundException;
import com.archive.backend.software.read.ManualFile;
import com.archive.backend.software.read.ManualFileSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetManualFileHandler {

    private final ManualFileSource files;

    @Transactional(readOnly = true)
    public ManualFile handle(GetManualFileQuery q) {
        return files.find(q.id().value()).orElseThrow(ManualNotFoundException::new);
    }
}
