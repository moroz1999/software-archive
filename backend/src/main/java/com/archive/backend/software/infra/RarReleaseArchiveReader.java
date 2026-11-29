package com.archive.backend.software.infra;

import com.github.junrar.Archive;
import com.github.junrar.ArchiveOptions;
import com.github.junrar.exception.RarException;
import com.github.junrar.rarfile.FileHeader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
final class RarReleaseArchiveReader implements ReleaseArchiveReader {

    private static final byte[] RAR = {'R', 'a', 'r', '!', 0x1a, 0x07};
    private static final byte[] RAR_14 = {'R', 'E', '~', '^'};
    private static final ArchiveOptions OPTIONS = ArchiveOptions.builder()
            .maxDictionarySize(MAX_DECODER_MEMORY_KIB * 1024L)
            .build();

    @Override
    public boolean matches(byte[] signature) {
        return startsWith(signature, RAR) || startsWith(signature, RAR_14);
    }

    @Override
    public void withEntries(byte[] content, EntriesConsumer consumer) throws IOException {
        try (Archive rar = new Archive(new ByteArrayInputStream(content), OPTIONS)) {
            if (rar.hasBrokenHeaders() || rar.isEncrypted()) {
                throw new IOException("RAR headers are damaged or encrypted");
            }
            List<FileHeader> headers = rar.getFileHeaders();
            List<Entry> entries = new ArrayList<>(headers.size());
            for (FileHeader header : headers) {
                if (header.isEncrypted() || header.isSplitBefore() || header.isSplitAfter()) {
                    throw new IOException("Cannot read an encrypted or split RAR entry");
                }
                boolean directory = header.isDirectory();
                entries.add(new Entry(
                        header.getFileName(),
                        directory,
                        directory ? null : () -> rar.getInputStream(header),
                        UNKNOWN,
                        UNKNOWN));
            }
            consumer.accept(entries);
        } catch (RarException e) {
            throw new IOException("Could not read RAR archive", e);
        }
    }

    private static boolean startsWith(byte[] bytes, byte[] prefix) {
        return bytes.length >= prefix.length && Arrays.equals(bytes, 0, prefix.length, prefix, 0, prefix.length);
    }
}
