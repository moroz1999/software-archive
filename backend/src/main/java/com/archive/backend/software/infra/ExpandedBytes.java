package com.archive.backend.software.infra;

import java.io.IOException;

/** How much may still be unpacked from one release file, over every archive in it. */
final class ExpandedBytes {

    private long remaining;

    ExpandedBytes(long maximum) {
        remaining = maximum;
    }

    int readLength(int requested) {
        // Read one byte past the limit to distinguish EOF from an entry exceeding the budget.
        return remaining < requested ? (int) remaining + 1 : requested;
    }

    void use(int read) throws IOException {
        if (read > remaining) {
            throw new IOException("Release file exceeds the expanded size limit");
        }
        remaining -= read;
    }
}
