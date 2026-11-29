package com.archive.backend.software.infra;

import com.archive.backend.software.domain.ReleaseArchiveContent;
import java.io.IOException;
import java.util.List;
import org.jspecify.annotations.Nullable;

interface ReleaseArchiveReader {

    int SIGNATURE_BYTES = 8;
    int MAX_DECODER_MEMORY_KIB = 128 * 1024;
    long UNKNOWN = -1;

    boolean matches(byte[] signature);

    /** Supplies metadata in archive order. Each content stream must be opened and closed inside the callback. */
    void withEntries(byte[] archive, EntriesConsumer consumer) throws IOException;

    @FunctionalInterface
    interface EntriesConsumer {
        void accept(List<Entry> entries) throws IOException;
    }

    record Entry(String name, boolean directory, @Nullable ReleaseArchiveContent content, long size, long crc) {}
}
