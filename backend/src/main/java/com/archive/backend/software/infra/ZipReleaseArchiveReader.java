package com.archive.backend.software.infra;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.springframework.stereotype.Component;

@Component
final class ZipReleaseArchiveReader implements ReleaseArchiveReader {

    @Override
    public boolean matches(byte[] signature) {
        return signature.length >= 4
                && signature[0] == 'P'
                && signature[1] == 'K'
                && ((signature[2] == 3 && signature[3] == 4)
                        || (signature[2] == 5 && signature[3] == 6)
                        || (signature[2] == 7 && signature[3] == 8));
    }

    @Override
    public void withEntries(byte[] archive, EntriesConsumer consumer) throws IOException {
        try (ZipFile zip = ZipFile.builder()
                .setSeekableByteChannel(new SeekableInMemoryByteChannel(archive))
                .setUseUnicodeExtraFields(false)
                .get()) {
            List<Entry> entries = new ArrayList<>();
            Enumeration<ZipArchiveEntry> headers = zip.getEntriesInPhysicalOrder();
            while (headers.hasMoreElements()) {
                ZipArchiveEntry header = headers.nextElement();
                String name = StandardCharsets.UTF_8
                        .newDecoder()
                        .decode(ByteBuffer.wrap(header.getRawName()))
                        .toString();
                entries.add(new Entry(
                        name, name.endsWith("/"), () -> open(zip, header), header.getSize(), header.getCrc()));
            }
            consumer.accept(entries);
        }
    }

    private static InputStream open(ZipFile zip, ZipArchiveEntry entry) throws IOException {
        if (entry.getMethod() != ZipEntry.STORED && entry.getMethod() != ZipEntry.DEFLATED) {
            throw new ZipException("Unsupported ZIP compression method");
        }
        return zip.getInputStream(entry);
    }
}
