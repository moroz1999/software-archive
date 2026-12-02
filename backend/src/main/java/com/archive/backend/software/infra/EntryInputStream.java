package com.archive.backend.software.infra;

import com.archive.backend.software.infra.ReleaseArchiveReader.Entry;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.CRC32;
import org.jspecify.annotations.Nullable;

/** The content of an archive entry, checked against its size and checksum and counted as unpacked. */
final class EntryInputStream extends FilterInputStream {

    private final Entry entry;
    private final ExpandedBytes expanded;
    private final @Nullable CRC32 crc;
    private long size;

    EntryInputStream(InputStream input, Entry entry, ExpandedBytes expanded) {
        super(input);
        this.entry = entry;
        this.expanded = expanded;
        crc = entry.crc() == ReleaseArchiveReader.UNKNOWN ? null : new CRC32();
    }

    @Override
    public int read() throws IOException {
        int value = in.read();
        if (value >= 0 && crc != null) {
            crc.update(value);
        }
        registerRead(value < 0 ? -1 : 1);
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        int read = in.read(bytes, offset, expanded.readLength(length));
        if (read > 0 && crc != null) {
            crc.update(bytes, offset, read);
        }
        registerRead(read);
        return read;
    }

    private void registerRead(int read) throws IOException {
        if (read >= 0) {
            expanded.use(read);
            size += read;
        } else if ((entry.size() != ReleaseArchiveReader.UNKNOWN && size != entry.size())
                || (crc != null && crc.getValue() != entry.crc())) {
            throw new IOException("Wrong size or checksum for archive entry " + entry.name());
        }
    }
}
