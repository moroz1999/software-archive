package com.archive.backend.software.infra;

import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.software.domain.ExecutableFiles;
import com.archive.backend.software.domain.ReleaseArchiveContent;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseFile;
import com.archive.backend.software.domain.ReleaseFileHash;
import com.archive.backend.software.domain.ReleaseFileId;
import com.archive.backend.software.domain.ReleaseFileName;
import com.archive.backend.software.domain.ReleaseFileStructureParser;
import com.archive.backend.software.infra.ReleaseArchiveReader.Entry;
import java.io.BufferedInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.zip.CRC32;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class ReleaseFileTreeParser implements ReleaseFileStructureParser {

    private static final int BUFFER_SIZE = 8192;

    private final ReleaseFileParserProperties properties;
    private final List<ReleaseArchiveReader> readers;

    ReleaseFileTreeParser(ReleaseFileParserProperties properties, List<ReleaseArchiveReader> readers) {
        this.properties = properties;
        this.readers = List.copyOf(readers);
    }

    @Override
    public ReleaseFile parse(PlatformCode platform, ReleaseArchiveUpload upload) {
        ReleaseFileName name = new ReleaseFileName(upload.fileName());
        try (InputStream input = new BufferedInputStream(upload.content().open())) {
            return parseFile(platform, name, input, 0, new ExpandedBytes(properties.maxExpandedBytes()));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read release file " + upload.fileName(), e);
        }
    }

    private ReleaseFile parseFile(
            PlatformCode platform, ReleaseFileName name, InputStream input, int depth, ExpandedBytes expanded)
            throws IOException {
        boolean executable = ExecutableFiles.isExecutable(platform, name);
        ReleaseArchiveReader reader = executable ? null : findReader(input);
        if (reader == null) {
            return new ReleaseFile(newId(), name, md5(input), false, executable, false, List.of());
        }
        if (depth >= properties.maxContainerDepth()) {
            throw new IOException("Release file exceeds the archive nesting limit");
        }
        byte[] bytes = input.readAllBytes();
        ReleaseFileHash digest = hash(md5().digest(bytes));
        try {
            List<ReleaseFile> children = parseChildren(platform, bytes, reader, depth + 1, expanded);
            return new ReleaseFile(newId(), name, digest, false, false, false, children);
        } catch (IOException | RuntimeException e) {
            if (depth > 0) {
                throw e;
            }
            return new ReleaseFile(newId(), name, digest, false, false, true, List.of());
        }
    }

    private @Nullable ReleaseArchiveReader findReader(InputStream input) throws IOException {
        input.mark(ReleaseArchiveReader.SIGNATURE_BYTES);
        byte[] signature = input.readNBytes(ReleaseArchiveReader.SIGNATURE_BYTES);
        input.reset();
        for (ReleaseArchiveReader reader : readers) {
            if (reader.matches(signature)) {
                return reader;
            }
        }
        return null;
    }

    private List<ReleaseFile> parseChildren(
            PlatformCode platform, byte[] bytes, ReleaseArchiveReader reader, int depth, ExpandedBytes expanded)
            throws IOException {
        Map<String, ParsedNode> roots = new LinkedHashMap<>();
        reader.withEntries(bytes, entries -> {
            List<PendingEntry> pending = new ArrayList<>();
            for (Entry entry : entries) {
                ParsedNode node = add(roots, pathParts(entry.name()), entry.directory());
                ReleaseArchiveContent content = entry.content();
                if (content != null) {
                    pending.add(new PendingEntry(entry, content, node));
                }
            }
            // Consume all payloads in archive order so solid decoders never skip or replay an uncounted entry.
            for (PendingEntry item : pending) {
                try (InputStream input = new BufferedInputStream(
                        new EntryInputStream(item.content().open(), item.entry(), expanded))) {
                    ParsedNode node = item.node();
                    if (node == null || node.directory) {
                        input.transferTo(OutputStream.nullOutputStream());
                    } else {
                        node.file = parseFile(platform, node.name, input, depth, expanded);
                    }
                }
            }
        });
        return toFiles(roots);
    }

    private static List<ReleaseFile> toFiles(Map<String, ParsedNode> nodes) {
        List<ReleaseFile> files = new ArrayList<>(nodes.size());
        for (ParsedNode node : nodes.values()) {
            files.add(
                    node.directory
                            ? new ReleaseFile(newId(), node.name, null, true, false, false, toFiles(node.children))
                            : Objects.requireNonNull(node.file));
        }
        return files;
    }

    private static @Nullable ParsedNode add(Map<String, ParsedNode> roots, List<String> parts, boolean directory) {
        Map<String, ParsedNode> level = roots;
        for (int index = 0; index < parts.size(); index++) {
            String part = parts.get(index);
            boolean last = index == parts.size() - 1;
            ParsedNode node = level.get(part);
            if (node == null) {
                node = new ParsedNode(new ReleaseFileName(part), !last || directory);
                level.put(part, node);
                if (last) {
                    return node;
                }
            }
            if (!node.directory) {
                return null;
            }
            level = node.children;
        }
        return null;
    }

    private static List<String> pathParts(String path) {
        return Arrays.stream(path.replace('\\', '/').split("/"))
                .filter(part -> !part.isEmpty() && !part.equals(".") && !part.equals(".."))
                .toList();
    }

    private static ReleaseFileHash md5(InputStream input) throws IOException {
        MessageDigest digest = md5();
        byte[] buffer = new byte[BUFFER_SIZE];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            digest.update(buffer, 0, read);
        }
        return hash(digest.digest());
    }

    private static MessageDigest md5() {
        try {
            return MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("The Java runtime has no MD5 digest", e);
        }
    }

    private static ReleaseFileHash hash(byte[] digest) {
        return new ReleaseFileHash(HexFormat.of().formatHex(digest));
    }

    private static ReleaseFileId newId() {
        return new ReleaseFileId(UUID.randomUUID());
    }

    private static final class ParsedNode {

        private final ReleaseFileName name;
        private final boolean directory;
        private final Map<String, ParsedNode> children = new LinkedHashMap<>();
        private @Nullable ReleaseFile file;

        private ParsedNode(ReleaseFileName name, boolean directory) {
            this.name = name;
            this.directory = directory;
        }
    }

    private record PendingEntry(
            Entry entry,
            ReleaseArchiveContent content,
            @Nullable ParsedNode node) {}

    private static final class ExpandedBytes {

        private long remaining;

        private ExpandedBytes(long maximum) {
            remaining = maximum;
        }

        private int readLength(int requested) {
            // Read one byte past the limit to distinguish EOF from an entry exceeding the budget.
            return remaining < requested ? (int) remaining + 1 : requested;
        }

        private void use(int read) throws IOException {
            if (read > remaining) {
                throw new IOException("Release file exceeds the expanded size limit");
            }
            remaining -= read;
        }
    }

    private static final class EntryInputStream extends FilterInputStream {

        private final Entry entry;
        private final ExpandedBytes expanded;
        private final @Nullable CRC32 crc;
        private long size;

        private EntryInputStream(InputStream input, Entry entry, ExpandedBytes expanded) {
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
}
