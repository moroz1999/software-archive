package com.archive.backend.software.app;

import com.archive.backend.software.domain.ReleaseArchiveNotFoundException;
import com.archive.backend.software.domain.ReleaseFileNotFoundException;
import com.archive.backend.software.read.ReleaseArchiveFile;
import com.archive.backend.software.read.ReleaseArchiveFileSource;
import com.archive.backend.software.read.ReleaseFileContents;
import com.archive.backend.software.read.ReleaseFileReadRepository;
import com.archive.backend.software.read.ReleaseFileStep;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetReleaseFileContentHandler {

    private final ReleaseArchiveFileSource archives;
    private final ReleaseFileReadRepository files;
    private final ReleaseFileContents contents;

    @Transactional(readOnly = true)
    public byte[] handle(GetReleaseFileContentQuery q) {
        ReleaseArchiveFile archive = archives.find(
                        q.softwareId().value(), q.releaseId().value())
                .orElseThrow(ReleaseArchiveNotFoundException::new);
        List<ReleaseFileStep> way =
                files.findWay(q.releaseId().value(), q.fileId().value());
        if (way.isEmpty() || way.getLast().directory()) {
            throw new ReleaseFileNotFoundException();
        }
        return contents.read(archive.path(), way);
    }
}
