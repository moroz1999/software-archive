package com.archive.backend.software.infra;

import com.archive.backend.software.infra.ReleaseArchiveReader.Entry;
import com.archive.backend.software.read.ReleaseFileContents;
import com.archive.backend.software.read.ReleaseFileStep;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Files unpacked from release archives on demand, the way their tree was parsed ({@link ReleaseFileTreeParser}). */
@Component
class UnpackedReleaseFiles implements ReleaseFileContents {

    private final ReleaseFileParserProperties properties;
    private final List<ReleaseArchiveReader> readers;

    UnpackedReleaseFiles(ReleaseFileParserProperties properties, List<ReleaseArchiveReader> readers) {
        this.properties = properties;
        this.readers = List.copyOf(readers);
    }

    @Override
    public byte[] read(Path releaseFile, List<ReleaseFileStep> way) {
        try {
            byte[] bytes = Files.readAllBytes(releaseFile);
            ExpandedBytes expanded = new ExpandedBytes(properties.maxExpandedBytes());
            List<String> path = new ArrayList<>();
            for (ReleaseFileStep step : way.subList(1, way.size())) {
                path.add(step.name());
                if (!step.directory()) {
                    bytes = unpack(bytes, path, expanded);
                    path.clear();
                }
            }
            return bytes;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not unpack " + way + " of release file " + releaseFile, e);
        }
    }

    private byte[] unpack(byte[] archive, List<String> path, ExpandedBytes expanded) throws IOException {
        ReleaseArchiveReader reader = ReleaseArchiveReader.of(readers, new ByteArrayInputStream(archive));
        if (reader == null) {
            throw new IOException("Not an archive");
        }
        List<byte[]> found = new ArrayList<>(1);
        reader.withEntries(archive, entries -> {
            for (Entry entry : entries) {
                if (entry.content() == null) {
                    continue;
                }
                // The entries before the file are read too: a solid archive unpacks in its order only.
                try (InputStream input = new EntryInputStream(entry.content().open(), entry, expanded)) {
                    if (!entry.directory() && entry.path().equals(path)) {
                        found.add(input.readAllBytes());
                        return;
                    }
                    input.transferTo(OutputStream.nullOutputStream());
                }
            }
        });
        if (found.isEmpty()) {
            throw new IOException("No such file in the archive: " + path);
        }
        return found.getFirst();
    }
}
