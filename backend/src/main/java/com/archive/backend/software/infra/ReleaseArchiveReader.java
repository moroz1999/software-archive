package com.archive.backend.software.infra;

import com.archive.backend.shared.domain.file.FileContent;
import com.archive.backend.shared.domain.file.FileSignature;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

interface ReleaseArchiveReader {

    int MAX_DECODER_MEMORY_KIB = 128 * 1024;
    long UNKNOWN = -1;

    /** The kind of archive the reader reads, told by its first bytes. */
    FileSignature signature();

    /** Supplies metadata in archive order. Each content stream must be opened and closed inside the callback. */
    void withEntries(byte[] archive, EntriesConsumer consumer) throws IOException;

    /** The reader of the archive the input starts with, the input left at its start; null when it is no archive. */
    static @Nullable ReleaseArchiveReader of(List<ReleaseArchiveReader> readers, InputStream input) throws IOException {
        input.mark(FileSignature.HEAD_BYTES);
        byte[] head = input.readNBytes(FileSignature.HEAD_BYTES);
        input.reset();
        FileSignature signature = FileSignature.of(head).orElse(null);
        for (ReleaseArchiveReader reader : readers) {
            if (reader.signature() == signature) {
                return reader;
            }
        }
        return null;
    }

    @FunctionalInterface
    interface EntriesConsumer {
        void accept(List<Entry> entries) throws IOException;
    }

    record Entry(String name, boolean directory, @Nullable FileContent content, long size, long crc) {

        /** The directories down to the entry and its own name. */
        List<String> path() {
            return Arrays.stream(name.replace('\\', '/').split("/"))
                    .filter(part -> !part.isEmpty() && !part.equals(".") && !part.equals(".."))
                    .toList();
        }
    }
}
