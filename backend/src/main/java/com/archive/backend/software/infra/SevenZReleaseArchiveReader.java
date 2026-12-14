package com.archive.backend.software.infra;

import com.archive.backend.shared.domain.file.FileSignature;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.springframework.stereotype.Component;

@Component
final class SevenZReleaseArchiveReader implements ReleaseArchiveReader {

    @Override
    public FileSignature signature() {
        return FileSignature.SEVEN_ZIP;
    }

    @Override
    public void withEntries(byte[] archive, EntriesConsumer consumer) throws IOException {
        try (SevenZFile sevenZ = SevenZFile.builder()
                .setSeekableByteChannel(new SeekableInMemoryByteChannel(archive))
                .setMaxMemoryLimitKiB(MAX_DECODER_MEMORY_KIB)
                .get()) {
            List<Entry> entries = new ArrayList<>();
            for (SevenZArchiveEntry header : sevenZ.getEntries()) {
                if (header.isAntiItem()) {
                    continue;
                }
                String name = header.getName();
                if (name == null) {
                    throw new IOException("Missing 7z entry name");
                }
                if (header.isDirectory()) {
                    entries.add(new Entry(name, true, null, UNKNOWN, UNKNOWN));
                } else {
                    entries.add(new Entry(
                            name,
                            false,
                            header.hasStream() ? () -> sevenZ.getInputStream(header) : InputStream::nullInputStream,
                            header.getSize(),
                            UNKNOWN));
                }
            }
            consumer.accept(entries);
        }
    }
}
